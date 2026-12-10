package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.SceneDataNotifyOuterClass.SceneDataNotify;
import java.util.Set;

public class PacketSceneDataNotify extends BasePacket {

    public PacketSceneDataNotify(Player player) {
        super(PacketOpcodes.SceneDataNotify, 11);

        var tags = player.getSceneTags().getOrDefault(player.getSceneId(), Set.of());

        var proto =
            SceneDataNotify.newBuilder()
                .addAllSceneTagIdList(tags)
                .build();

        this.setData(proto);
    }
}
