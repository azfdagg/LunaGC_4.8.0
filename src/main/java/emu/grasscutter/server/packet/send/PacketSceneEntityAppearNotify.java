package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.entity.GameEntity;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.SceneEntityAppearNotifyOuterClass.SceneEntityAppearNotify;
import emu.grasscutter.net.proto.VisionTypeOuterClass.VisionType;
import java.util.Collection;

public class PacketSceneEntityAppearNotify extends BasePacket {

    public PacketSceneEntityAppearNotify(GameEntity entity) {
        super(PacketOpcodes.SceneEntityAppearNotify, 11);

        var builtEntity = entity.toProto();
        emu.grasscutter.Grasscutter.getLogger().info(
            "[4.8 APPEAR] eid={} type={} pos=({}, {}, {}) hasAvatar={} avatarId={} depot={} hasWeapon={}",
            builtEntity.getEntityId(),
            builtEntity.getEntityType(),
            builtEntity.getMotionInfo().getPos().getX(),
            builtEntity.getMotionInfo().getPos().getY(),
            builtEntity.getMotionInfo().getPos().getZ(),
            builtEntity.hasAvatar(),
            builtEntity.getAvatar().getAvatarId(),
            builtEntity.getAvatar().getSkillDepotId(),
            builtEntity.getAvatar().hasWeapon());

        if (entity instanceof emu.grasscutter.game.entity.EntityAvatar) {
            emu.grasscutter.Grasscutter.getLogger().info("[4.8 APPEAR AVATAR FULL]\n{}", builtEntity.toString());
        }

        SceneEntityAppearNotify.Builder proto =
            SceneEntityAppearNotify.newBuilder()
                .setAppearType(VisionType.VISION_TYPE_BORN)
                .addEntityList(builtEntity);


        this.setData(proto.build());

    }

    public PacketSceneEntityAppearNotify(GameEntity entity, VisionType vision, int param) {
        super(PacketOpcodes.SceneEntityAppearNotify, 11);

        SceneEntityAppearNotify.Builder proto =
            SceneEntityAppearNotify.newBuilder()
                .setAppearType(vision)
                .setParam(param)
                .addEntityList(entity.toProto());

        this.setData(proto.build());
    }

    public PacketSceneEntityAppearNotify(Player player) {
        this(player.getTeamManager().getCurrentAvatarEntity());
    }

    public PacketSceneEntityAppearNotify(
        Collection<? extends GameEntity> entities, VisionType visionType) {
        super(PacketOpcodes.SceneEntityAppearNotify, 11);

        SceneEntityAppearNotify.Builder proto =
            SceneEntityAppearNotify.newBuilder().setAppearType(visionType);

        entities.forEach(e -> proto.addEntityList(e.toProto()));

        this.setData(proto.build());
    }
}
