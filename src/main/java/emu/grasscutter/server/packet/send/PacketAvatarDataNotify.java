package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.avatar.Avatar;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AvatarDataNotifyOuterClass.AvatarDataNotify;
import emu.grasscutter.net.proto.AvatarTeamOuterClass.AvatarTeam;
import java.util.List;

public class PacketAvatarDataNotify extends BasePacket {

    public PacketAvatarDataNotify(Player player) {
        super(PacketOpcodes.AvatarDataNotify, 11);

        long chooseGuid = player.getTeamManager().getCurrentCharacterGuid();
        Avatar mainCharacter = player.getAvatars().getAvatarById(player.getMainCharacterId());
        if (mainCharacter != null) {
            chooseGuid = mainCharacter.getGuid();
        }

        var flycloaks = player.getFlyCloakList().isEmpty() ? List.of(140001) : player.getFlyCloakList();

        var proto = AvatarDataNotify.newBuilder()
            .setCurAvatarTeamId(player.getTeamManager().getCurrentTeamId())
            .setChooseAvatarGuid(chooseGuid)
            .addAllOwnedFlycloakList(flycloaks)
            .addAllOwnedCostumeList(player.getCostumeList());

        player.getAvatars().forEach(avatar -> {
            if (avatar.getFlyCloak() == 0) {
                avatar.setFlyCloak(140001);
            }
            proto.addAvatarList(avatar.toProto());
        });

        player.getTeamManager().getTeams().forEach((id, teamInfo) -> {
            AvatarTeam.Builder avatarTeam = AvatarTeam.newBuilder()
                .setTeamName(teamInfo.getName());

            for (int avatarId : teamInfo.getAvatars()) {
                Avatar avatar = player.getAvatars().getAvatarById(avatarId);
                if (avatar != null) {
                    avatarTeam.addAvatarGuidList(avatar.getGuid());
                }
            }

            proto.putAvatarTeamMap(id, avatarTeam.build());
        });

        this.setData(proto.build());
    }
}
