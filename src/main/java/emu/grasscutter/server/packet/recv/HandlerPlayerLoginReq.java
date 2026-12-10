package emu.grasscutter.server.packet.recv;

import emu.grasscutter.data.GameData;
import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.AvatarTypeOuterClass;
import emu.grasscutter.net.proto.PlayerLoginReqOuterClass.PlayerLoginReq;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.game.GameSession.SessionState;
import emu.grasscutter.server.packet.send.PacketPlayerLoginRsp;

import static emu.grasscutter.config.Configuration.GAME_OPTIONS;

@Opcodes(PacketOpcodes.PlayerLoginReq) // Sends initial data packets
public class HandlerPlayerLoginReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        // Check
        if (session.getAccount() == null) {
            session.close();
            return;
        }

        // Parse request
        if (session.getAccount() == null || session.getPlayer() == null) {
            session.close();
            return;
        }

        // Load character from db
        // Load character from db
        Player player = session.getPlayer();

        // Show opening cutscene if player has no avatars
        if (player.getAvatars().getAvatarCount() == 0) {
            int avatarId = 10000007;
            Avatar mainCharacter = new Avatar(avatarId);
            mainCharacter.setSkillDepotData(GameData.getAvatarSkillDepotDataMap().get(704));
            mainCharacter.recalcStats();

            player.addAvatar(mainCharacter, false);
            player.setMainCharacterId(avatarId);
            player.setHeadImage(avatarId);
            player
                .getTeamManager()
                .getCurrentSinglePlayerTeamInfo()
                .getAvatars()
                .add(mainCharacter.getAvatarId());
            player.save();
        } else {
            Avatar mc = player.getAvatars().getAvatarById(10000007);
            if (mc != null && mc.getSkillDepotId() == 0) {
                mc.setSkillDepotData(GameData.getAvatarSkillDepotDataMap().get(704));
                mc.recalcStats();
                mc.save();
            }
        }

        session.getPlayer().onLogin();

        // Final packet to tell client logging in is done
        session.send(new PacketPlayerLoginRsp(session));

    }
}
