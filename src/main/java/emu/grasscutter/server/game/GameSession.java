package emu.grasscutter.server.game;

import static emu.grasscutter.config.Configuration.*;
import static emu.grasscutter.utils.lang.Language.translate;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.Grasscutter.ServerDebugMode;
import emu.grasscutter.game.Account;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.event.game.SendPacketEvent;
import emu.grasscutter.utils.*;
import io.netty.buffer.*;
import java.io.File;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.CRC32;
import lombok.*;

public class GameSession implements GameSessionManager.KcpChannel {
    private final GameServer server;
    private GameSessionManager.KcpTunnel tunnel;

    @Getter @Setter private Account account;
    @Getter private Player player;

    @Getter private long encryptSeed = Crypto.ENCRYPT_SEED;
    private byte[] encryptKey = Crypto.ENCRYPT_KEY;

    @Setter private boolean useSecretKey;
    @Getter @Setter private SessionState state;

    @Getter private int clientTime;
    @Getter private long lastPingTime;
    private int lastClientSeq = 10;
    private int recvDiagCount = 0;

    /**
     * 4.8 framing: {@code [4-byte checksum][XOR'd frame]} where the XOR key starts at frame
     * offset 0 and the frame's length field counts the 4-byte prefix as data.
     */
    private boolean packetPrefixMode = false;

    private boolean checksumCalibrated = false;
    private int checksumKind = PacketChecksum.KIND_CRC32;
    /** 0..3 = over plaintext, 4..7 = over ciphertext, low 2 bits select the byte range. */
    private int checksumVariant = PacketChecksum.COV_FRAME;

    private boolean checksumLittleEndian = false;

    public GameSession(GameServer server) {
        this.server = server;
        this.state = SessionState.WAITING_FOR_TOKEN;
        this.lastPingTime = System.currentTimeMillis();

        if (GAME_INFO.useUniquePacketKey) {
            this.encryptKey = new byte[4096];
            this.encryptSeed = Crypto.generateEncryptKeyAndSeed(this.encryptKey);
        }
    }

    public GameServer getServer() {
        return server;
    }

    public InetSocketAddress getAddress() {
        try {
            return tunnel.getAddress();
        } catch (Throwable ignore) {
            return null;
        }
    }

    public boolean useSecretKey() {
        return useSecretKey;
    }

    private static int readPacketMagic(byte[] bytes) {
        if (bytes == null || bytes.length < 2) return -1;
        return ((bytes[0] & 0xFF) << 8) | (bytes[1] & 0xFF);
    }

    private static byte[] xorCopy(byte[] bytes, byte[] key) {
        var copy = bytes.clone();
        Crypto.xor(copy, key);
        return copy;
    }

    private static String hexPrefix(byte[] bytes, int length) {
        if (bytes == null) return "null";
        int len = Math.min(bytes.length, length);
        byte[] copy = new byte[len];
        System.arraycopy(bytes, 0, copy, 0, len);
        return Utils.bytesToHex(copy);
    }

    private static int readIntBE(byte[] b, int off) {
        return ((b[off] & 0xFF) << 24)
                | ((b[off + 1] & 0xFF) << 16)
                | ((b[off + 2] & 0xFF) << 8)
                | (b[off + 3] & 0xFF);
    }

    private static byte[] intToBytes(int value, boolean littleEndian) {
        if (littleEndian) {
            return new byte[] {
                (byte) value, (byte) (value >>> 8), (byte) (value >>> 16), (byte) (value >>> 24)
            };
        }
        return new byte[] {
            (byte) (value >>> 24), (byte) (value >>> 16), (byte) (value >>> 8), (byte) value
        };
    }

    /**
     * Returns true when the decrypted bytes start with a full, self-consistent game frame.
     *
     * @param plain decrypted candidate frame
     * @param prefixFrame whether the frame length field counts a 4-byte prefix
     * @param available number of bytes actually available for this frame
     */
    private static boolean isPlausibleFrame(byte[] plain, boolean prefixFrame, int available) {
        if (plain == null || plain.length < 12) return false;
        if (readPacketMagic(plain) != 17767) return false;

        int headerLength = ((plain[4] & 0xFF) << 8) | (plain[5] & 0xFF);
        int dataLength = readIntBE(plain, 6);
        int payloadLength = dataLength - (prefixFrame ? 2 : 0);
        if (headerLength < 0 || payloadLength < 0) return false;

        long total = 10L + headerLength + payloadLength;
        return total >= 10 && total <= available;

    }

    private byte[] buildPrefix(byte[] plainFrame, byte[] key, boolean encrypt) {
        byte[] cipherFrame = encrypt ? xorCopy(plainFrame, key) : plainFrame;
        return buildPrefixFromFrames(plainFrame, cipherFrame);
    }

    private byte[] buildPrefixFromFrames(byte[] plainFrame, byte[] cipherFrame) {
        boolean overCipher = this.checksumVariant >= 4;
        int base = this.checksumVariant & 3;
        byte[] data = overCipher ? cipherFrame : plainFrame;

        int offset = 0;
        int length = data.length;
        if (base == PacketChecksum.COV_FRAME_NO_TAIL || base == PacketChecksum.COV_DATA_NO_TAIL) {
            length = Math.max(0, length - 2);
        }
        if (base == PacketChecksum.COV_DATA || base == PacketChecksum.COV_DATA_NO_TAIL) {
            int headerLength =
                    data.length >= 6 ? ((data[4] & 0xFF) << 8) | (data[5] & 0xFF) : 0;
            offset = Math.min(10 + headerLength, data.length);
            length = Math.max(0, data.length - offset - (base == PacketChecksum.COV_DATA_NO_TAIL ? 2 : 0));
        }

        int value = PacketChecksum.compute(this.checksumKind, data, offset, length);
        return intToBytes(value, this.checksumLittleEndian);
    }

    /**
     * Works out which checksum algorithm/byte-order/coverage the client used for its prefix by
     * testing every candidate against the prefix of the first received packet.
     */
    private void calibrateChecksum(byte[] prefix, byte[] plainFrame, byte[] key) {
        if (this.checksumCalibrated || prefix == null || prefix.length < 4) return;

        byte[] cipherFrame = xorCopy(plainFrame, key);
        int headerLength = plainFrame.length >= 6 ? ((plainFrame[4] & 0xFF) << 8) | (plainFrame[5] & 0xFF) : 0;

        int[] candidate = null;
        for (int variant = 0; variant < 8 && candidate == null; variant++) {
            boolean overCipher = variant >= 4;
            int base = variant & 3;
            byte[] data = overCipher ? cipherFrame : plainFrame;

            int offset = 0;
            int length = data.length;
            if (base == PacketChecksum.COV_FRAME_NO_TAIL || base == PacketChecksum.COV_DATA_NO_TAIL) {
                length = Math.max(0, length - 2);
            }
            if (base == PacketChecksum.COV_DATA || base == PacketChecksum.COV_DATA_NO_TAIL) {
                offset = Math.min(10 + headerLength, data.length);
                length = Math.max(0, data.length - offset - (base == PacketChecksum.COV_DATA_NO_TAIL ? 2 : 0));
            }

            for (int kind = 0; kind < PacketChecksum.KIND_COUNT; kind++) {
                int value = PacketChecksum.compute(kind, data, offset, length);
                for (int endian = 0; endian < 2; endian++) {
                    byte[] bytes = intToBytes(value, endian == 1);
                    if (Arrays.equals(bytes, prefix)) {
                        candidate = new int[] {kind, variant, endian};
                        break;
                    }
                }
                if (candidate != null) break;
            }
        }

        if (candidate == null) {
            Grasscutter.getLogger()
                    .warn(
                            "[4.8] Could not identify packet checksum yet (prefix={}). Will retry on next packet.",
                            Utils.bytesToHex(prefix));
            if (recvDiagCount <= 2) {
                var sb = new StringBuilder("[4.8] checksum candidates:");
                for (int kind = 0; kind < PacketChecksum.KIND_COUNT; kind++) {
                    int plain = PacketChecksum.compute(kind, plainFrame, 0, plainFrame.length);
                    int cipher = PacketChecksum.compute(kind, cipherFrame, 0, cipherFrame.length);
                    sb.append(' ')
                            .append(PacketChecksum.kindName(kind))
                            .append("(plain=")
                            .append(Integer.toHexString(plain))
                            .append(",cipher=")
                            .append(Integer.toHexString(cipher))
                            .append(')');
                }
                Grasscutter.getLogger().warn(sb.toString());
            }
            return;
        }

        this.checksumKind = candidate[0];
        this.checksumVariant = candidate[1];
        this.checksumLittleEndian = candidate[2] == 1;
        this.checksumCalibrated = true;
        Grasscutter.getLogger()
                .info(
                        "[4.8] Packet checksum identified: {} {} over {} (offset={}, payload={})",
                        PacketChecksum.kindName(this.checksumKind),
                        this.checksumLittleEndian ? "LE" : "BE",
                        this.checksumVariant >= 4 ? "ciphertext" : "plaintext",
                        "cov" + (this.checksumVariant & 3),
                        plainFrame.length);
    }

    private boolean shouldEncryptWithDispatchKey(BasePacket packet) {
        if (packet.useDispatchKey()) return true;

        // 4.8 keeps sending keepalive pings under the dispatch key after GetPlayerTokenRsp.
        // Replying with the session key here leaves the client waiting forever before PlayerLoginReq.
        return this.state == SessionState.WAITING_FOR_LOGIN
                && packet.getOpcode() == PacketOpcodes.PingRsp;
    }

    public String getAccountId() {
        return this.getAccount().getId();
    }

    public synchronized void setPlayer(Player player) {
        this.player = player;
        this.player.setSession(this);
        this.player.setAccount(this.getAccount());
    }

    public boolean isLoggedIn() {
        return this.getPlayer() != null;
    }

    public void updateLastPingTime(int clientTime) {
        this.clientTime = clientTime;
        this.lastPingTime = System.currentTimeMillis();
    }

    public int getNextClientSequence() {
        return ++lastClientSeq;
    }

    public void replayPacket(int opcode, String name) {
        Path filePath = FileUtils.getPluginPath(name);
        File p = filePath.toFile();

        if (!p.exists()) return;

        byte[] packet = FileUtils.read(p);

        BasePacket basePacket = new BasePacket(opcode);
        basePacket.setData(packet);

        send(basePacket);
    }

    public void logPacket(String sendOrRecv, int opcode, byte[] payload) {
        Grasscutter.getLogger()
                .info(sendOrRecv + ": " + PacketOpcodesUtils.getOpcodeName(opcode) + " (" + opcode + ")");
        if (GAME_INFO.isShowPacketPayload) System.out.println(Utils.bytesToHex(payload));
    }

    public void send(BasePacket packet) {
        // Test
        if (packet.getOpcode() <= 1) {
            Grasscutter.getLogger()
                .warn(
                    "Tried to send unmapped packet (opcode={}) from class {}",
                    packet.getOpcode(),
                    packet.getClass().getSimpleName());
            return;
        }


        // Header
        if (packet.shouldBuildHeader()) {
            packet.buildHeader(this.getNextClientSequence());
        }

        // Log
        switch (GAME_INFO.logPackets) {
            case ALL -> {
                if (!PacketOpcodesUtils.LOOP_PACKETS.contains(packet.getOpcode())
                        || GAME_INFO.isShowLoopPackets) {
                    logPacket("SEND", packet.getOpcode(), packet.getData());
                }
            }
            case WHITELIST -> {
                if (SERVER.debugWhitelist.contains(packet.getOpcode())) {
                    logPacket("SEND", packet.getOpcode(), packet.getData());
                }
            }
            case BLACKLIST -> {
                if (!SERVER.debugBlacklist.contains(packet.getOpcode())) {
                    logPacket("SEND", packet.getOpcode(), packet.getData());
                }
            }
            default -> {}
        }

        // Invoke event.
        SendPacketEvent event = new SendPacketEvent(this, packet);
        event.call();
        if (!event.isCanceled()) { // If event is not cancelled, continue.
            try {
                packet = event.getPacket();
                packet.setLengthAdjust(0);


                var bytes = packet.build();
                boolean encrypt =
                        packet.shouldEncrypt && Grasscutter.getConfig().server.game.useXorEncryption;
                byte[] key =
                        shouldEncryptWithDispatchKey(packet)
                                ? Crypto.DISPATCH_KEY
                                : this.encryptKey;

                byte[] prefix = null;


                if (encrypt) {
                    Crypto.xor(bytes, key);
                }

                if (prefix != null) {
                    var framed = new byte[prefix.length + bytes.length];
                    System.arraycopy(prefix, 0, framed, 0, prefix.length);
                    System.arraycopy(bytes, 0, framed, prefix.length, bytes.length);
                    tunnel.writeData(framed);
                } else {
                    tunnel.writeData(bytes);
                }
            } catch (Exception ignored) {
                Grasscutter.getLogger().debug("Unable to send packet to client.");
            }
        }
    }

    @Override
    public void onConnected(GameSessionManager.KcpTunnel tunnel) {
        this.tunnel = tunnel;
        Grasscutter.getLogger().info(translate("messages.game.connect", this.getAddress().toString()));
    }

    @Override
    public void handleReceive(byte[] bytes) {
        if (recvDiagCount < 5) {
            recvDiagCount++;
            int need0 = bytes.length >= 1 ? (bytes[0] ^ 0x45) & 0xFF : -1;
            int need1 = bytes.length >= 2 ? (bytes[1] ^ 0x67) & 0xFF : -1;
            Grasscutter.getLogger()
                    .info(
                            "[4.8 DIAG] RECV len={} raw={} plain={} dispatch={} secret={} needKeyPrefix={} phase={}"
                                    + " dispatchKeyPrefix={} secretKeyPrefix={}",
                            bytes.length,
                            hexPrefix(bytes, 32),
                            readPacketMagic(bytes),
                            readPacketMagic(xorCopy(bytes, Crypto.DISPATCH_KEY)),
                            readPacketMagic(xorCopy(bytes, this.encryptKey)),
                            String.format("%02X%02X", need0, need1),
                            useSecretKey() ? "secret" : "dispatch",
                            hexPrefix(Crypto.DISPATCH_KEY, 4),
                            hexPrefix(this.encryptKey, 4));

            if (recvDiagCount == 1) {
                Grasscutter.getLogger()
                        .info("[4.8 DIAG] first packet full hex: {}", Utils.bytesToHex(bytes));
            }
        }

        byte[] key = null;
        boolean prefixMode = this.packetPrefixMode;
        boolean xorEnabled = Grasscutter.getConfig().server.game.useXorEncryption;

        if (xorEnabled) {
            var keys = new java.util.ArrayList<byte[]>(2);
            keys.add(useSecretKey() ? this.encryptKey : Crypto.DISPATCH_KEY);
            keys.add(useSecretKey() ? Crypto.DISPATCH_KEY : this.encryptKey);

            search:
            for (byte[] candidateKey : keys) {
                // 4.8 frames: [4-byte checksum][frame XOR'd with the key starting at offset 0].
                if (bytes.length > 4) {
                    byte[] body = Arrays.copyOfRange(bytes, 4, bytes.length);
                    byte[] plain = xorCopy(body, candidateKey);
                    if (isPlausibleFrame(plain, true, body.length)) {
                        prefixMode = true;
                        key = candidateKey;
                        break search;
                    }
                }
                // Legacy 4.7 frame without the prefix.
                byte[] plain = xorCopy(bytes, candidateKey);
                if (isPlausibleFrame(plain, false, bytes.length)) {
                    prefixMode = false;
                    key = candidateKey;
                    break search;
                }
            }

            if (key == null) {
                // Fall back to the configured key so malformed packets are still reported.
                key = useSecretKey() ? this.encryptKey : Crypto.DISPATCH_KEY;
                Grasscutter.getLogger()
                        .warn("[4.8] Unrecognised packet frame (len={}, raw={})", bytes.length, hexPrefix(bytes, 32));
            }
        } else {
            key = Crypto.DISPATCH_KEY;
        }

        this.packetPrefixMode = prefixMode;

        int position = 0;
        boolean frameStartExplicit = false;
        while (position < bytes.length) {
            byte[] prefix = null;
            if (prefixMode && !frameStartExplicit) {
                if (bytes.length - position < 4) return;
                prefix = Arrays.copyOfRange(bytes, position, position + 4);
                position += 4;
            }
            frameStartExplicit = false;

            if (bytes.length - position < 12) return;

            // Decrypt the fixed frame header first so the variable lengths are known.
            int const1 = readConst1(bytes, position, key);
            if (const1 != 17767) {
                // Large 4.8 frames leave a small trailer/prefix behind, so the next frame can
                // start a few bytes after `position`. Try a short resync instead of dropping
                // the rest of the chunk.
                int resync =
                        findFrameStart(
                                bytes,
                                position + 1,
                                Math.min(bytes.length - 12, position + 8),
                                key,
                                prefixMode);
                if (resync < 0) {
                    Grasscutter.getLogger()
                            .debug(
                                    "[4.8] frame desync at {} (len={}, const={}); dropping tail",
                                    position,
                                    bytes.length,
                                    const1);
                    return;
                }
                Grasscutter.getLogger()
                        .debug("[4.8] frame resync {} -> {} (len={})", position, resync, bytes.length);
                position = resync;
                frameStartExplicit = true;
                continue;
            }

            int opcode = (((bytes[position + 2] ^ key[2]) & 0xFF) << 8) | ((bytes[position + 3] ^ key[3]) & 0xFF);
            int headerLength = (((bytes[position + 4] ^ key[4]) & 0xFF) << 8) | ((bytes[position + 5] ^ key[5]) & 0xFF);
            int dataLength =
                    (((bytes[position + 6] ^ key[6]) & 0xFF) << 24)
                            | (((bytes[position + 7] ^ key[7]) & 0xFF) << 16)
                            | (((bytes[position + 8] ^ key[8]) & 0xFF) << 8)
                            | ((bytes[position + 9] ^ key[9]) & 0xFF);

            int payloadLength = dataLength - (prefixMode ? 2 : 0);

            if (headerLength < 0 || payloadLength < 0 || payloadLength > 10_000_000) return;

            int frameLength = 10 + headerLength + payloadLength;
            if (bytes.length - position < frameLength) {
                Grasscutter.getLogger()
                    .warn("[4.8] partial frame (have={}, need={})", bytes.length - position, frameLength);
                return;
            }

            byte[] frame = new byte[frameLength];
            for (int i = 0; i < frameLength; i++) {
                frame[i] = (byte) (bytes[position + i] ^ key[i % key.length]);
            }

            byte[] header = Arrays.copyOfRange(frame, 10, 10 + headerLength);
            byte[] payload = Arrays.copyOfRange(frame, 10 + headerLength, frameLength);


//            int const2 = ((frame[frameLength - 2] & 0xFF) << 8) | (frame[frameLength - 1] & 0xFF);
//            if (const2 != 0x89AB && (frame[frameLength - 1] & 0xFF) != 0xC8) {
//                if (GAME_INFO.logPackets == ServerDebugMode.ALL) {
//                    Grasscutter.getLogger()
//                            .error("Bad Data Package Received: got {} ,expect -30293", const2);
//                }
//                return;
//            }

            if (prefix != null) {
                calibrateChecksum(prefix, frame, key);
            }
            // Log packet
            switch (GAME_INFO.logPackets) {
                case ALL -> {
                    if (!PacketOpcodesUtils.LOOP_PACKETS.contains(opcode) || GAME_INFO.isShowLoopPackets) {
                        logPacket("RECV", opcode, payload);
                    }
                }
                case WHITELIST -> {
                    if (SERVER.debugWhitelist.contains(opcode)) {
                        logPacket("RECV", opcode, payload);
                    }
                }
                case BLACKLIST -> {
                    if (!(SERVER.debugBlacklist.contains(opcode))) {
                        logPacket("RECV", opcode, payload);
                    }
                }
                default -> {}
            }

            try {
                getServer().getPacketHandler().handle(this, opcode, header, payload);
            } catch (Exception e) {
                e.printStackTrace();
            }

            position += frameLength;
        }
    }

    private static int readConst1(byte[] bytes, int offset, byte[] key) {
        return (((bytes[offset] ^ key[0]) & 0xFF) << 8) | ((bytes[offset + 1] ^ key[1]) & 0xFF);
    }

    /**
     * Looks for the next {@code 0x4567} frame marker between {@code from} and {@code to}
     * (inclusive) and returns its offset if a complete, plausible frame starts there.
     */
    private static int findFrameStart(
            byte[] bytes, int from, int to, byte[] key, boolean prefixMode) {
        int last = Math.min(to, bytes.length - 12);
        for (int p = Math.max(0, from); p <= last; p++) {
            if (readConst1(bytes, p, key) != 17767) continue;

            int headerLength =
                    (((bytes[p + 4] ^ key[4]) & 0xFF) << 8) | ((bytes[p + 5] ^ key[5]) & 0xFF);
            int dataLength =
                    (((bytes[p + 6] ^ key[6]) & 0xFF) << 24)
                            | (((bytes[p + 7] ^ key[7]) & 0xFF) << 16)
                            | (((bytes[p + 8] ^ key[8]) & 0xFF) << 8)
                            | ((bytes[p + 9] ^ key[9]) & 0xFF);
            int payloadLength = dataLength - (prefixMode ? 2 : 0);

            if (payloadLength < 0 || payloadLength > 10_000_000) continue;
            int frameLength = 10 + headerLength + payloadLength;
            if (p + frameLength <= bytes.length) return p;
        }
        return -1;
    }

    @Override
    public void handleClose() {
        setState(SessionState.INACTIVE);
        // send disconnection pack in case of reconnection
        Grasscutter.getLogger()
                .info(translate("messages.game.disconnect", this.getAddress().toString()));
        // Save after disconnecting
        if (this.isLoggedIn()) {
            Player player = getPlayer();
            // Call logout event.
            player.onLogout();
        }
        try {
            send(new BasePacket(PacketOpcodes.ServerDisconnectClientNotify));
        } catch (Throwable ignore) {
            Grasscutter.getLogger().warn("closing {} error", getAddress().getAddress().getHostAddress());
        }
        tunnel = null;
    }

    public void close() {
        tunnel.close();
    }

    public boolean isActive() {
        return getState() == SessionState.ACTIVE;
    }

    public enum SessionState {
        INACTIVE,
        WAITING_FOR_TOKEN,
        WAITING_FOR_LOGIN,
        PICKING_CHARACTER,
        ACTIVE,
        ACCOUNT_BANNED
    }
}
