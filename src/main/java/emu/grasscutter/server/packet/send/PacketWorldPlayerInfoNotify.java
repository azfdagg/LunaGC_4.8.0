package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.WorldPlayerInfoNotifyOuterClass.WorldPlayerInfoNotify;

public class PacketWorldPlayerInfoNotify extends BasePacket {

    public PacketWorldPlayerInfoNotify(World world) {
        super(PacketOpcodes.WorldPlayerInfoNotify, 11);

        WorldPlayerInfoNotify.Builder proto = WorldPlayerInfoNotify.newBuilder();

        for (Player p : world.getPlayers()) {
            proto.addPlayerInfoList(p.getOnlinePlayerInfo());
            proto.addPlayerUidList(p.getUid());
        }

        this.setData(proto.build());
    }
}
