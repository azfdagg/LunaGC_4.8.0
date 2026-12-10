package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PlayerTimeNotifyOuterClass.PlayerTimeNotify;

public class PacketPlayerTimeNotify extends BasePacket {

    public PacketPlayerTimeNotify(Player player) {
        super(PacketOpcodes.PlayerTimeNotify, 11);

        PlayerTimeNotify proto =
                PlayerTimeNotify.newBuilder()
                        .setIsPaused(player.isPaused())
                        .setPlayerTime(player.getClientTime())
                        .setServerTime(System.currentTimeMillis())
                        .build();

        this.setData(proto);
    }
}
