package emu.grasscutter.utils;

import java.util.zip.CRC32;

/**
 * Checksum algorithms that may be used for the 4-byte prefix the 4.8 client prepends to
 * every game packet. The exact algorithm, byte order and covered byte range are
 * calibrated at runtime by comparing candidates against the prefix observed on the first
 * client packet.
 */
public final class PacketChecksum {
    private PacketChecksum() {}

    public static final int KIND_CRC32 = 0;
    public static final int KIND_CRC32C = 1;
    public static final int KIND_XXH32 = 2;
    public static final int KIND_COUNT = 3;

    /** whole frame, magic -> 0x89AB */
    public static final int COV_FRAME = 0;
    /** frame without the trailing 0x89AB constant */
    public static final int COV_FRAME_NO_TAIL = 1;
    /** packet header + payload (frame header excluded) */
    public static final int COV_DATA = 2;
    /** packet header + payload, trailing constant excluded */
    public static final int COV_DATA_NO_TAIL = 3;

    public static int crc32(byte[] data, int off, int len) {
        CRC32 crc = new CRC32();
        crc.update(data, off, len);
        return (int) crc.getValue();
    }

    private static final int[] CRC32C_TABLE = buildCrc32cTable();

    private static int[] buildCrc32cTable() {
        int[] table = new int[256];
        for (int i = 0; i < 256; i++) {
            int c = i;
            for (int k = 0; k < 8; k++) {
                c = (c & 1) != 0 ? (0x82F63B78 ^ (c >>> 1)) : (c >>> 1);
            }
            table[i] = c;
        }
        return table;
    }

    public static int crc32c(byte[] data, int off, int len) {
        int crc = 0xFFFFFFFF;
        for (int i = off; i < off + len; i++) {
            crc = CRC32C_TABLE[(crc ^ data[i]) & 0xFF] ^ (crc >>> 8);
        }
        return ~crc;
    }

    private static final int P1 = 0x9E3779B1;
    private static final int P2 = 0x85EBCA77;
    private static final int P3 = 0xC2B2AE3D;
    private static final int P4 = 0x27D4EB2F;
    private static final int P5 = 0x165667B1;

    private static int readIntLE(byte[] b, int i) {
        return (b[i] & 0xFF)
                | ((b[i + 1] & 0xFF) << 8)
                | ((b[i + 2] & 0xFF) << 16)
                | ((b[i + 3] & 0xFF) << 24);
    }

    private static int xxhRound(int acc, int input) {
        acc += input * P2;
        acc = Integer.rotateLeft(acc, 13);
        return acc * P1;
    }

    public static int xxh32(byte[] b, int off, int len) {
        int end = off + len;
        int i = off;
        int h;
        if (len >= 16) {
            int v1 = P1 + P2;
            int v2 = P2;
            int v3 = 0;
            int v4 = -P1;
            int limit = end - 16;
            do {
                v1 = xxhRound(v1, readIntLE(b, i));
                i += 4;
                v2 = xxhRound(v2, readIntLE(b, i));
                i += 4;
                v3 = xxhRound(v3, readIntLE(b, i));
                i += 4;
                v4 = xxhRound(v4, readIntLE(b, i));
                i += 4;
            } while (i <= limit);
            h =
                    Integer.rotateLeft(v1, 1)
                            + Integer.rotateLeft(v2, 7)
                            + Integer.rotateLeft(v3, 12)
                            + Integer.rotateLeft(v4, 18);
        } else {
            h = P5;
        }
        h += len;
        while (i + 4 <= end) {
            h += readIntLE(b, i) * P3;
            h = Integer.rotateLeft(h, 17) * P4;
            i += 4;
        }
        while (i < end) {
            h += (b[i] & 0xFF) * P5;
            h = Integer.rotateLeft(h, 11) * P1;
            i++;
        }
        h ^= h >>> 15;
        h *= P2;
        h ^= h >>> 13;
        h *= P3;
        h ^= h >>> 16;
        return h;
    }

    public static int compute(int kind, byte[] data, int off, int len) {
        return switch (kind) {
            case KIND_CRC32C -> crc32c(data, off, len);
            case KIND_XXH32 -> xxh32(data, off, len);
            default -> crc32(data, off, len);
        };
    }

    public static String kindName(int kind) {
        return switch (kind) {
            case KIND_CRC32C -> "crc32c";
            case KIND_XXH32 -> "xxh32";
            default -> "crc32";
        };
    }
}
