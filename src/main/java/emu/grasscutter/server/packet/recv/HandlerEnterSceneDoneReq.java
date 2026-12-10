package emu.grasscutter.server.packet.recv;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.*;

@Opcodes(PacketOpcodes.EnterSceneDoneReq)
public class HandlerEnterSceneDoneReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var player = session.getPlayer();
        if (player == null) {
            return;
        }

        if (player.getSceneLoadState().getValue() < SceneLoadState.INIT.getValue()) {
            HandlerSceneInitFinishReq.sendSceneInitPackets(session, "EnterSceneDoneReq-fallback");
        }

        var scene = player.getScene();

        // Для интерьеров (1004, 1005) — синхронная предзагрузка скриптов до спавна игрока
        if (scene.getId() >= 10) {
            if (!scene.getScriptManager().isInit()) {
                scene.getScriptManager().init();
            }
            if (scene.getScriptManager().isInit()) {
                scene.checkGroups();
            }
            scene.checkNpcGroup();
        }

        // Finished loading
        player.setSceneLoadState(SceneLoadState.LOADED);

        // Sync player time before spawning entities
        session.send(new PacketPlayerTimeNotify(player));

        // Spawn player in world
        scene.spawnPlayer(player);

        // Spawn other entities already in world
        scene.showOtherEntities(player);

        // Locations
        session.send(new PacketWorldPlayerLocationNotify(player.getWorld()));
        session.send(new PacketScenePlayerLocationNotify(scene));
        session.send(new PacketWorldPlayerRTTNotify(player.getWorld()));

        // Spawn NPC & quest groups
        scene.loadNpcForPlayerEnter(player);
        var questGroupSuites = player.getQuestManager().getSceneGroupSuite(player.getSceneId());
        scene.loadGroupForQuest(questGroupSuites);
        session.send(new PacketGroupSuiteNotify(questGroupSuites));

        // Reset timer for sending player locations
        player.resetSendPlayerLocTime();

        // Rsp (8002 = EnterSceneDoneRsp)
        session.send(new PacketEnterSceneDoneRsp(player));
    }
}
