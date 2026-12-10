package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.AbilitySyncStateInfoOuterClass.AbilitySyncStateInfo;
import emu.grasscutter.net.proto.SceneTeamAvatarOuterClass.SceneTeamAvatar;
import emu.grasscutter.net.proto.SceneTeamUpdateNotifyOuterClass.SceneTeamUpdateNotify;

public class PacketSceneTeamUpdateNotify extends BasePacket {

    public PacketSceneTeamUpdateNotify(Player player) {
        super(PacketOpcodes.SceneTeamUpdateNotify, 11);

        boolean isMp = player.getWorld().isMultiplayer();
        AbilitySyncStateInfo emptyAbility = AbilitySyncStateInfo.newBuilder().build();

        var proto = SceneTeamUpdateNotify.newBuilder()
            .setIsInMp(isMp);

        for (var p : player.getWorld().getPlayers()) {
            var curEntity = p.getTeamManager().getCurrentAvatarEntity();
            for (var entityAvatar : p.getTeamManager().getActiveTeam(true)) {
                boolean isCur = curEntity != null && curEntity.getId() == entityAvatar.getId();
                long weaponGuid = entityAvatar.getAvatar().getWeapon() != null
                    ? entityAvatar.getAvatar().getWeapon().getGuid() : 0L;

                var avBuilder = SceneTeamAvatar.newBuilder()
                    .setSceneEntityInfo(entityAvatar.toProto())
                    .setEntityId(entityAvatar.getId())
                    .setWeaponEntityId(entityAvatar.getWeaponEntityId())
                    .setIsPlayerCurAvatar(isCur)
                    .setWeaponGuid(weaponGuid)
                    .setSceneId(p.getSceneId())
                    .setAvatarAbilityInfo(emptyAbility)
                    .setPlayerUid(p.getUid())
                    .setAvatarGuid(entityAvatar.getAvatar().getGuid())
                    .setWeaponAbilityInfo(emptyAbility)
                    .setAbilityControlBlock(entityAvatar.getAbilityControlBlock())
                    .setIsOnScene(isCur);

                if (isMp) {
                    avBuilder.setAvatarInfo(entityAvatar.getAvatar().toProto());
                    avBuilder.setSceneAvatarInfo(entityAvatar.getSceneAvatarInfo());
                }

                proto.addSceneTeamAvatarList(avBuilder.build());

            }
        }

        this.setData(proto.build());
    }
}
