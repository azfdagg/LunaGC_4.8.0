package emu.grasscutter.server.packet.recv;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PlayerSetPauseReqOuterClass.PlayerSetPauseReq;
import emu.grasscutter.net.proto.RetcodeOuterClass.Retcode;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketPlayerSetPauseRsp;

@Opcodes(PacketOpcodes.PlayerSetPauseReq)
public class HandlerPlayerSetPauseReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        var req = PlayerSetPauseReq.parseFrom(payload);
        var player = session.getPlayer();
        var world = player.getWorld();

        emu.grasscutter.Grasscutter.getLogger()
                .info("[4.8 PAUSE] is_paused={} wasPaused={}", req.getIsPaused(), world.isPaused());

        // Check if the player is in a multiplayer world.
        if (!player.isInMultiplayer()) {
            world.setPaused(req.getIsPaused());
        }
        // NOTE (4.8): the matching PlayerSetPauseRsp CmdId is not identified yet, so no
        // Rsp is sent (PacketPlayerSetPauseRsp still maps to placeholder opcode 1).
        // A blanket reply over all single-retcode candidates was tried and made the
        // client drop back to the login door, so do not blast candidate opcodes.
    }
}
