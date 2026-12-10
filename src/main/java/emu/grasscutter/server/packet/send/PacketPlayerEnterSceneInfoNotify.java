package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.entity.EntityAvatar;
import emu.grasscutter.game.inventory.GameItem;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AbilitySyncStateInfoOuterClass.AbilitySyncStateInfo;
import emu.grasscutter.net.proto.AvatarEnterSceneInfoOuterClass.AvatarEnterSceneInfo;
import emu.grasscutter.net.proto.MPLevelEntityInfoOuterClass.MPLevelEntityInfo;
import emu.grasscutter.net.proto.PlayerEnterSceneInfoNotifyOuterClass.PlayerEnterSceneInfoNotify;
import emu.grasscutter.net.proto.TeamEnterSceneInfoOuterClass.TeamEnterSceneInfo;

public class PacketPlayerEnterSceneInfoNotify extends BasePacket {

    public PacketPlayerEnterSceneInfoNotify(Player player) {
        super(PacketOpcodes.PlayerEnterSceneInfoNotify, 11);

        AbilitySyncStateInfo empty = AbilitySyncStateInfo.newBuilder().build();

        var proto = PlayerEnterSceneInfoNotify.newBuilder()
            .setCurAvatarEntityId(player.getTeamManager().getCurrentAvatarEntity().getId())
            .setEnterSceneToken(player.getEnterSceneToken());

        proto.setTeamEnterInfo(
            TeamEnterSceneInfo.newBuilder()
                .setTeamAbilityInfo(empty)
                .setAuthorityPeerId(player.getWorld().getHostPeerId())
                .setTeamEntityId(player.getTeamManager().getEntity().getId())
        );

        proto.setMpLevelEntityInfo(
            MPLevelEntityInfo.newBuilder()
                .setEntityId(player.getWorld().getLevelEntityId())
                .setAbilityInfo(empty)
                .setAbilityControlBlock(player.getTeamManager().getAbilityControlBlock())
        );


        for (EntityAvatar av : player.getTeamManager().getActiveTeam()) {
            GameItem weapon = av.getAvatar().getWeapon();
            long weaponGuid = weapon != null ? weapon.getGuid() : 0L;

            proto.addAvatarEnterInfo(
                AvatarEnterSceneInfo.newBuilder()
                    .setAvatarEntityId(av.getId())
                    .setAvatarGuid(av.getAvatar().getGuid())
                    .setWeaponEntityId(av.getWeaponEntityId())
                    .setWeaponGuid(weaponGuid)
                    .setWeaponAbilityInfo(empty)
                    .setAvatarAbilityInfo(empty)
            );
        }

        var built = proto.build();
        emu.grasscutter.Grasscutter.getLogger().info("[4.8 SCENE_INFO] fields:\n{}", built.toString());
        this.setData(built);
    }
}

