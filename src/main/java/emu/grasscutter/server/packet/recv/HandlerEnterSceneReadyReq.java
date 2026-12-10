package emu.grasscutter.server.packet.recv;

import emu.grasscutter.Grasscutter;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.*;

@Opcodes(PacketOpcodes.EnterSceneReadyReq)
public class HandlerEnterSceneReadyReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) {
        Player p = session.getPlayer();
        int sceneId = p.getSceneId();

        // New scene entry: allow the SceneInit packet burst to be sent once again.
        p.setEnterSceneReadyFallbackSent(false);
        p.setSceneInitFinishRequested(false);

        Grasscutter.getLogger()
                .info("[4.8 DIAG] EnterSceneReadyReq -> PeerNotify(6031) + ReadyRsp(3286), scene="
                        + sceneId);

        session.send(new PacketEnterScenePeerNotify(p, sceneId, 1, 1));
        session.send(new PacketEnterSceneReadyRsp(p, false));
    }
}
