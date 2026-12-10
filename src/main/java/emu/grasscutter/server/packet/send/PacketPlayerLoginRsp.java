package emu.grasscutter.server.packet.send;

import static emu.grasscutter.config.Configuration.*;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.Grasscutter.ServerRunMode;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.RegionInfoOuterClass.RegionInfo;
import emu.grasscutter.net.proto.ResVersionConfigOuterClass.ResVersionConfig;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.http.dispatch.RegionHandler;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class PacketPlayerLoginRsp extends BasePacket {

    private static void writeVarint(ByteArrayOutputStream out, long value) {
        while ((value & ~0x7FL) != 0) {
            out.write((int) ((value & 0x7F) | 0x80));
            value >>>= 7;
        }
        out.write((int) value);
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

    private static void writeUInt64(ByteArrayOutputStream out, int field, long value) {
        if (value == 0) return;
        writeTag(out, field, 0);
        writeVarint(out, value);
    }

    public PacketPlayerLoginRsp(GameSession session) {
        super(PacketOpcodes.PlayerLoginRsp, 11);
        // ВАЖНО: false! Клиент 4.8.0 уже перешёл на secretKey!
        this.setUseDispatchKey(false);

        ResVersionConfig resCfg = null;
        if (Grasscutter.getRunMode() != ServerRunMode.GAME_ONLY && RegionHandler.getCurrentRegion() != null) {
            RegionInfo info = RegionHandler.getCurrentRegion().getRegionInfo();
            if (info != null && info.hasResVersionConfig()) {
                resCfg = info.getResVersionConfig();
            }
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream(256);

        // target_uid (#6: uint64)
        if (session.getPlayer() != null) {
            writeUInt64(out, 6, session.getPlayer().getUid());
        }

        // res_version_config (#365 и #1641 — два поля типа ResVersionConfig в OHMIGHGDCFA)
        if (resCfg != null) {
            byte[] resBytes = resCfg.toByteArray();
            writeBytes(out, 365, resBytes);
            writeBytes(out, 1641, resBytes);
        }

        // game_biz ("hk4e_global") в строковые поля OHMIGHGDCFA
        for (int f : new int[]{9, 477, 816, 868, 906, 1033, 1176, 1720, 1984, 2039}) {
            writeString(out, f, "hk4e_global");
        }

        this.setData(out.toByteArray());
    }
}
