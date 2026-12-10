package emu.grasscutter.server.packet.recv;

import emu.grasscutter.game.props.SceneType;
import emu.grasscutter.game.quest.enums.QuestContent;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.event.player.PlayerTeleportEvent.TeleportType;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketPostEnterSceneRsp;

@Opcodes(PacketOpcodes.PostEnterSceneReq)
public class HandlerPostEnterSceneReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var player = session.getPlayer();
        var scene = player.getScene();
        var questManager = player.getQuestManager();

        switch (session.getPlayer().getScene().getSceneType()) {
            case SCENE_ROOM -> questManager.queueEvent(
                QuestContent.QUEST_CONTENT_ENTER_ROOM, scene.getId(), 0);
            case SCENE_WORLD -> {
                questManager.queueEvent(QuestContent.QUEST_CONTENT_ENTER_MY_WORLD, scene.getId());
                questManager.queueEvent(QuestContent.QUEST_CONTENT_ENTER_MY_WORLD_SCENE, scene.getId());
            }
            case SCENE_DUNGEON -> {
                var dungeonManager = scene.getDungeonManager();
                if (dungeonManager != null) dungeonManager.startDungeon();
            }
        }
        questManager.queueEvent(QuestContent.QUEST_CONTENT_LEAVE_SCENE, scene.getPrevScene());

        session.send(new PacketPostEnterSceneRsp(session.getPlayer()));

        if (!player.isHasInitialSceneReloaded()) {
            player.setHasInitialSceneReloaded(true);
            // Only open-world logins need the camera reset; dungeons/rooms keep their
            // own entry flow.
            if (scene.getSceneType() != SceneType.SCENE_WORLD) return;
            if (!emu.grasscutter.server.packet.send.PacketPlayerEnterSceneNotify.isCameraReenter())
                return;

            // 4.8: the login ENTER_TYPE_SELF notify leaves the client camera unframed
            // (the avatar sits off-screen and the view is stuck low at ground level).
            // A same-scene GOTO re-entry (what /scene 3 does) puts the camera back
            // behind the avatar, so repeat it once right after the initial login.
            emu.grasscutter.Grasscutter.getGameServer()
                .getScheduler()
                .scheduleDelayedTask(() -> {
                    try {
                        var currentScene = player.getScene();
                        if (currentScene == null) return;

                        // Re-enter exactly where the player is, so logout position is kept.
                        var pos = player.getPosition().clone();

                        emu.grasscutter.Grasscutter.getLogger().info(
                            "[4.8 CAMERA] re-entering scene {} as GOTO to reset the camera",
                            currentScene.getId());
                        player.getWorld().transferPlayerToScene(
                            player, currentScene.getId(), TeleportType.COMMAND, pos);
                    } catch (Exception e) {
                        emu.grasscutter.Grasscutter.getLogger().error(
                            "[4.8 CAMERA] auto re-enter failed", e);
                    }
                }, 4);
        }
    }
}
