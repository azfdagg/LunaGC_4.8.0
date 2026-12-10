package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.world.World;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.ScenePlayerInfoNotifyOuterClass.ScenePlayerInfoNotify;
import emu.grasscutter.net.proto.ScenePlayerInfoOuterClass.ScenePlayerInfo;

public class PacketScenePlayerInfoNotify extends BasePacket {

    public PacketScenePlayerInfoNotify(World world) {
        super(PacketOpcodes.ScenePlayerInfoNotify, 11);

        ScenePlayerInfoNotify.Builder proto = ScenePlayerInfoNotify.newBuilder();

        for (Player p : world.getPlayers()) {
            proto.addPlayerInfoList(
                ScenePlayerInfo.newBuilder()
                    .setUid(p.getUid())
                    .setPeerId(p.getPeerId() > 0 ? p.getPeerId() : 1)
                    .setName(p.getNickname())
                    .setIsConnected(true)
                    .setSceneId(p.getSceneId())
                    .setOnlinePlayerInfo(p.getOnlinePlayerInfo())
            );
        }

        this.setData(proto.build());
    }
}
