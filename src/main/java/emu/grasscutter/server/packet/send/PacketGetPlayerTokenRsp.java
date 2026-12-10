package emu.grasscutter.server.packet.send;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.utils.Crypto;

public class PacketGetPlayerTokenRsp extends BasePacket {
    // --- Точные номера полей для клиента 4.8 (структура IELLIPNEHJG) ---
    private static final int FIELD_ACCOUNT_UID = 1;       // AHINOGHJOIA
    private static final int FIELD_TOKEN = 2;             // FBKNBLOALLO
    private static final int FIELD_PLATFORM_TYPE = 4;     // platform_type
    private static final int FIELD_IS_PROFICIENT = 5;     // CIBBNGJPDHP
    private static final int FIELD_SECURITY_CMD_BUF = 7;  // ICODCJEHHBA
    private static final int FIELD_SECRET_KEY = 8;        // secret_key
    private static final int FIELD_UID = 10;              // uid
    private static final int FIELD_MSG = 12;              // msg
    private static final int FIELD_SECRET_KEY_SEED = 13;  // secret_key_seed
    private static final int FIELD_RETCODE = 14;          // retcode

    // --- Поля RSA-обмена, key_id и версии в 4.8 ---
    //private static final int FIELD_CLIENT_VER_KEY = 277;  // FPOMFDOPCGA
    private static final int FIELD_KEY_ID = 326;          // FBIIKDCEJGF (кандидат для key_id)
    //private static final int FIELD_COUNTRY_CODE = 661;    // DHNGJBOKLBC
    private static final int FIELD_SERVER_RAND_KEY = 1019;
    private static final int FIELD_SIGN = 1019;           // JKBNPAOCODO
    //private static final int FIELD_CLIENT_IP = 1061;      // APPEKANEILI

    private static void writeVarint(ByteArrayOutputStream out, long value) {
        long current = value;
        while ((current & ~0x7FL) != 0) {
            out.write((int) ((current & 0x7F) | 0x80));
            current >>>= 7;
        }
        out.write((int) current);
    }

    private static void writeTag(ByteArrayOutputStream out, int field, int wireType) {
        writeVarint(out, ((long) field << 3) | wireType);
    }

    private static void writeString(ByteArrayOutputStream out, int field, String value) {
        if (value == null || value.isEmpty()) return;
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        writeTag(out, field, 2);
        writeVarint(out, bytes.length);
        out.writeBytes(bytes);
    }

    private static void writeBytes(ByteArrayOutputStream out, int field, byte[] value) {
        if (value == null || value.length == 0) return;
        writeTag(out, field, 2);
        writeVarint(out, value.length);
        out.writeBytes(value);
    }

    private static void writeUInt32(ByteArrayOutputStream out, int field, long value) {
        if (value == 0) return;
        writeTag(out, field, 0);
        writeVarint(out, value & 0xFFFFFFFFL);
    }

    private static void writeInt32(ByteArrayOutputStream out, int field, int value) {
        if (value == 0) return;
        writeTag(out, field, 0);
        writeVarint(out, value);
    }

    private static void writeUInt64(ByteArrayOutputStream out, int field, long value) {
        if (value == 0) return;
        writeTag(out, field, 0);
        writeVarint(out, value);
    }

    private static void writeBool(ByteArrayOutputStream out, int field, boolean value) {
        if (!value) return;
        writeTag(out, field, 0);
        writeVarint(out, 1);
    }

    private static byte[] buildRawTokenRsp48(
        GameSession session,
        int retcode,
        String msg,
        String encryptedSeed,
        String encryptedSeedSign,
        int keyId,
        boolean includeSecurityBuffer) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(512);

        writeInt32(out, FIELD_RETCODE, retcode);
        writeString(out, FIELD_MSG, msg);

        if (session.getPlayer() != null) {
            writeUInt32(out, FIELD_UID, session.getPlayer().getUid());
            writeBool(out, FIELD_IS_PROFICIENT, session.getPlayer().getAvatars().getAvatarCount() > 0);
        }

        if (session.getAccount() != null) {
            writeString(out, FIELD_ACCOUNT_UID, session.getAccount().getId());
            writeString(out, FIELD_TOKEN, session.getAccount().getToken());
        }

        if (includeSecurityBuffer) {
            writeUInt64(out, FIELD_SECRET_KEY_SEED, session.getEncryptSeed());
            writeBytes(out, FIELD_SECURITY_CMD_BUF, Crypto.ENCRYPT_SEED_BUFFER);
        }

        writeUInt32(out, FIELD_PLATFORM_TYPE, 3);
        writeUInt32(out, 3, 1);  // account_type = 1
        writeUInt32(out, 6, 1);  // channel_id = 1
        writeUInt32(out, 11, 1); // sub_channel_id = 1

        // key_id только в высокономерные поля (без 3, 6, 11)
        for (int kf : new int[]{326, 547, 817, 835, 884, 1236, 1250, 1551}) {
            writeUInt32(out, kf, keyId);
        }

        int serverRandKeyField = 1019; // 1019!!!

        writeString(out, serverRandKeyField, encryptedSeed);

        for (int sf : new int[]{277, 661, 994, 1061, 1135, 1983}) {
            if (sf != serverRandKeyField) {
                writeString(out, sf, encryptedSeedSign);
            }
        }

        return out.toByteArray();
    }



    // Конструктор 1 (из LunaGC 4.7)
    public PacketGetPlayerTokenRsp(GameSession session, int keyId) {
        super(PacketOpcodes.GetPlayerTokenRsp, 11);
        this.setUseDispatchKey(true);
        this.setData(buildRawTokenRsp48(
            session, 0, null,
            null,
            null,
            0, true));
    }
    // Конструктор 2 (из LunaGC 4.7)
    public PacketGetPlayerTokenRsp(GameSession session, int retcode, String msg, int blackEndTime) {
        super(PacketOpcodes.GetPlayerTokenRsp, 11);
        this.setUseDispatchKey(true);
        this.setData(buildRawTokenRsp48(session, retcode, msg, null, null, 0, false));
    }

    // Конструктор 3 (из LunaGC 4.7 — основной RSA-обмен)
    public PacketGetPlayerTokenRsp(
            GameSession session, String encryptedSeed, String encryptedSeedSign, int keyId) {
        super(PacketOpcodes.GetPlayerTokenRsp, 11);
        this.setUseDispatchKey(true);
        this.setData(buildRawTokenRsp48(
            session, 0, null, encryptedSeed, encryptedSeedSign, keyId, true));
    }
}
