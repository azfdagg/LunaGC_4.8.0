package emu.grasscutter.server.packet.send;

import emu.grasscutter.data.GameData;
import emu.grasscutter.data.excels.scene.SceneTagData;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.MapLayerInfoOuterClass.MapLayerInfo;
import emu.grasscutter.net.proto.PlayerWorldSceneInfoListNotifyOuterClass.PlayerWorldSceneInfoListNotify;
import emu.grasscutter.net.proto.PlayerWorldSceneInfoOuterClass.PlayerWorldSceneInfo;
import java.util.List;

public class PacketPlayerWorldSceneInfoListNotify extends BasePacket {

    private static final List<Integer> SCENE_3_TAGS =
        List.of(102, 107, 113, 117, 121, 124, 127, 129, 130, 131, 132, 133, 134, 135);

    private static List<Integer> getDefaultSceneTags(int sceneId) {
        return GameData.getSceneTagDataMap().values().stream()
            .filter(tag -> tag.getSceneId() == sceneId && tag.isDefaultValid())
            .map(SceneTagData::getId)
            .sorted()
            .toList();
    }

    /** Scene tags exactly as the client should receive them in PlayerEnterSceneNotify. */
    public static List<Integer> getSceneTagIds(int sceneId, Player player) {
        if (sceneId == 3) {
            return SCENE_3_TAGS;
        }
        var playerTags = player.getSceneTags().get(sceneId);
        if (playerTags != null && !playerTags.isEmpty()) {
            return List.copyOf(playerTags);
        }
        return getDefaultSceneTags(sceneId);
    }

    public PacketPlayerWorldSceneInfoListNotify(Player player) {
        super(PacketOpcodes.PlayerWorldSceneInfoListNotify, 11);

        PlayerWorldSceneInfoListNotify.Builder proto = PlayerWorldSceneInfoListNotify.newBuilder();

        if (!GameData.getSceneDataMap().containsKey(1)) {
            proto.addInfoList(
                PlayerWorldSceneInfo.newBuilder()
                    .setSceneId(1)
                    .setIsLocked(false)
                    .build());
        }

        for (int scene : GameData.getSceneDataMap().keySet()) {
            var worldInfoBuilder =
                PlayerWorldSceneInfo.newBuilder()
                    .setSceneId(scene)
                    .setIsLocked(false);

            var tags = getSceneTagIds(scene, player);
            if (!tags.isEmpty()) {
                worldInfoBuilder.addAllSceneTagIdList(tags);
            }

            if (scene == 3) {
                worldInfoBuilder.setMapLayerInfo(
                    MapLayerInfo.newBuilder()
                        .addAllUnlockedMapLayerIdList(GameData.getMapLayerDataMap().keySet())
                        .addAllUnlockedMapLayerFloorIdList(GameData.getMapLayerFloorDataMap().keySet())
                        .addAllUnlockedMapLayerGroupIdList(GameData.getMapLayerGroupDataMap().keySet())
                        .build());
            }

            proto.addInfoList(worldInfoBuilder.build());
        }

        this.setData(proto.build());
    }
}
