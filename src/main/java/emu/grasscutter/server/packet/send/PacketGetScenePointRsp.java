package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GetScenePointRspOuterClass.GetScenePointRsp;

public class PacketGetScenePointRsp extends BasePacket {

    public PacketGetScenePointRsp(Player player, int sceneId) {
        super(PacketOpcodes.GetScenePointRsp, 11);

        var unlocked = player.getUnlockedScenePoints(sceneId);
        var proto =
            GetScenePointRsp.newBuilder()
                .setRetcode(0)
                .setOGPMNLEMANI(player.getUid())
                .setSceneId(sceneId)
                .addAllDPEGEEMHNAI(unlocked)
                .addAllIOFPEGKKAJO(unlocked)
                .addAllCHIGGCDCKGD(player.getUnlockedSceneAreas(sceneId));

        for (int i = 1; i < 1000; i++) {
            proto.addDPEGEEMHNAI(i);
            proto.addIOFPEGKKAJO(i);
        }


        this.setData(proto.build());
    }
}
