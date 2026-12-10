package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.EnterScenePeerNotifyOuterClass.EnterScenePeerNotify;

public class PacketEnterScenePeerNotify extends BasePacket {

    public PacketEnterScenePeerNotify(Player player) {
        this(
            player,
            player.getSceneId(),
            player.getPeerId(),
            player.getWorld().getHostPeerId());
    }

    public PacketEnterScenePeerNotify(Player player, int destSceneId, int peerId, int hostPeerId) {
        super(PacketOpcodes.EnterScenePeerNotify, 11);

        EnterScenePeerNotify proto =
            EnterScenePeerNotify.newBuilder()
                .setDestSceneId(destSceneId)
                .setEnterSceneToken(player.getEnterSceneToken())
                .setHostPeerId(hostPeerId)
                .setPeerId(peerId)
                .build();

        this.setData(proto);
    }
}
