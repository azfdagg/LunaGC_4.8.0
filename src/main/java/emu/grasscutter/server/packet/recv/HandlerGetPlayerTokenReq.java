package emu.grasscutter.server.packet.recv;

import static emu.grasscutter.config.Configuration.ACCOUNT;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.WireFormat;
import emu.grasscutter.*;
import emu.grasscutter.database.DatabaseHelper;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.event.game.PlayerCreationEvent;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.game.GameSession.SessionState;
import emu.grasscutter.server.packet.send.PacketGetPlayerTokenRsp;
import emu.grasscutter.utils.*;
import emu.grasscutter.utils.helpers.ByteHelper;
import java.nio.ByteBuffer;
import java.security.Signature;
import java.util.*;
import javax.crypto.Cipher;

@Opcodes(PacketOpcodes.GetPlayerTokenReq)
public class HandlerGetPlayerTokenReq extends PacketHandler {
    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        // Парсим сырые поля протобафа 4.8 без зависимости от сгенерированных классов 4.7
        CodedInputStream input = CodedInputStream.newInstance(payload);
        Map<Integer, String> strFields = new HashMap<>();
        Map<Integer, Integer> intFields = new HashMap<>();

        try {
            while (!input.isAtEnd()) {
                int tag = input.readTag();
                if (tag == 0) break;
                int fieldNum = WireFormat.getTagFieldNumber(tag);
                int wireType = WireFormat.getTagWireType(tag);

                switch (wireType) {
                    case WireFormat.WIRETYPE_VARINT -> intFields.put(fieldNum, (int) input.readInt64());
                    case WireFormat.WIRETYPE_LENGTH_DELIMITED -> {
                        byte[] raw = input.readByteArray();
                        strFields.put(fieldNum, new String(raw));
                    }
                    default -> input.skipField(tag);
                }
            }
        } catch (Exception ignored) {
        }


        Grasscutter.getLogger().info("[4.8 TokenReq] Strings: {}", strFields);
        Grasscutter.getLogger().info("[4.8 TokenReq] Ints: {}", intFields);

        // Автоматически вычисляем ключевые поля из 4.8
        String accountId = "";
        String accountToken = "";
        String clientRandKey = "";
        int keyId = 0;

        for (var entry : strFields.entrySet()) {
            String val = entry.getValue();
            if (val.length() >= 300 && val.endsWith("=")) {
                clientRandKey = val; // Base64 зашифрованный RSA-сид клиента (~344 символа)
            } else if (val.matches("\\d+") && val.length() <= 12) {
                accountId = val; // Числовой ID аккаунта
            } else if (val.length() >= 20 && val.length() <= 100 && !val.contains(".")) {
                accountToken = val; // Сессионный токен аккаунта
            }
        }

        // Ищем keyId среди пришедших чисел (обычно 2, 3, 4 или 5 — проверяем наличие ключа в Crypto)
        for (var entry : intFields.entrySet()) {
            int val = entry.getValue();
            if (val > 0 && Crypto.EncryptionKeys.containsKey(val)) {
                // В 4.8 key_id передается в поле 43 (как подтверждено из query_cur_region key_id=5)
                keyId = intFields.getOrDefault(43, 5);

                break;
            }
        }

        Grasscutter.getLogger().info(
            "[4.8 TokenReq Parsed] uid={}, keyId={}, tokenLen={}, randKeyLen={}",
            accountId, keyId, accountToken.length(), clientRandKey.length());

        var account = DispatchUtils.authenticate(accountId, accountToken);

        if (account == null && !DebugConstants.ACCEPT_CLIENT_TOKEN) {
            session.close();
            return;
        } else if (account == null && DebugConstants.ACCEPT_CLIENT_TOKEN) {
            account = DispatchUtils.getAccountById(accountId);
            if (account == null) {
                session.close();
                return;
            }
        }

        session.setAccount(account);

        boolean kicked = false;
        var exists = Grasscutter.getGameServer().getPlayerByAccountId(accountId);
        if (exists != null) {
            var existsSession = exists.getSession();
            if (existsSession != session) {
                exists.onLogout();
                existsSession.close();
                Grasscutter.getLogger()
                    .warn("Player {} was kicked due to duplicated login", account.getUsername());
                kicked = true;
            }
        }

        if (!kicked) {
            if (ACCOUNT.maxPlayer > -1
                && Grasscutter.getGameServer().getPlayers().size() >= ACCOUNT.maxPlayer) {
                session.close();
                return;
            }
        }

        var event = new PlayerCreationEvent(session, Player.class);
        event.call();

        var player = DatabaseHelper.getPlayerByAccount(account, event.getPlayerClass());

        if (player == null) {
            var nextPlayerUid =
                DatabaseHelper.getNextPlayerId(session.getAccount().getReservedPlayerUid());
            player =
                event.getPlayerClass().getDeclaredConstructor(GameSession.class).newInstance(session);
            DatabaseHelper.generatePlayerUid(player, nextPlayerUid);
        }

        session.setPlayer(player);

        if (session.getAccount().isBanned()) {
            session.setState(SessionState.ACCOUNT_BANNED);
            session.send(
                new PacketGetPlayerTokenRsp(
                    session, 21, "FORBID_CHEATING_PLUGINS", session.getAccount().getBanEndTime()));
            return;
        }

        player.loadFromDatabase();

        if (Grasscutter.getConfig().server.game.useXorEncryption) {
            session.setUseSecretKey(true);
            session.setState(SessionState.WAITING_FOR_LOGIN);

            if (keyId > 0 && !clientRandKey.isEmpty()) {
                var encryptSeed = session.getEncryptSeed();
                try {
                    var cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
                    cipher.init(Cipher.DECRYPT_MODE, Crypto.CUR_SIGNING_KEY);

                    var clientSeedEncrypted = Utils.base64Decode(clientRandKey);
                    var clientSeed = ByteBuffer.wrap(cipher.doFinal(clientSeedEncrypted)).getLong();

                    var seedBytes = ByteBuffer.wrap(new byte[8]).putLong(encryptSeed ^ clientSeed).array();

                    cipher.init(Cipher.ENCRYPT_MODE, Crypto.EncryptionKeys.get(keyId));
                    var seedEncrypted = cipher.doFinal(seedBytes);

                    var privateSignature = Signature.getInstance("SHA256withRSA");
                    privateSignature.initSign(Crypto.CUR_SIGNING_KEY);
                    privateSignature.update(seedBytes);

                    session.send(
                        new PacketGetPlayerTokenRsp(
                            session,
                            Utils.base64Encode(seedEncrypted),
                            Utils.base64Encode(privateSignature.sign()),
                            keyId));
                } catch (Exception e) {
                    Grasscutter.getLogger().error("[4.8 RSA ERROR]", e);
                    session.send(new PacketGetPlayerTokenRsp(session, keyId));
                }
            } else {
                session.send(new PacketGetPlayerTokenRsp(session, keyId));
            }
        } else {
            session.setState(SessionState.WAITING_FOR_LOGIN);
            session.send(new PacketGetPlayerTokenRsp(session, keyId));
        }
    }
}
