package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.player.Player.SceneLoadState;
import emu.grasscutter.game.props.EnterReason;
import emu.grasscutter.game.world.Position;
import emu.grasscutter.game.world.data.TeleportProperties;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.EnterTypeOuterClass.EnterType;
import emu.grasscutter.net.proto.PlayerEnterSceneNotifyOuterClass.PlayerEnterSceneNotify;
import emu.grasscutter.utils.Utils;
import java.util.Set;

public class PacketPlayerEnterSceneNotify extends BasePacket {

    /** 4.8: reset the login camera by a same-scene GOTO re-entry after the first enter. */
    private static final boolean CAMERA_REENTER = true;

    public static boolean isCameraReenter() {
        return CAMERA_REENTER;
    }

    // Login
    public PacketPlayerEnterSceneNotify(Player player) {
        super(PacketOpcodes.PlayerEnterSceneNotify, 11);

        player.setSceneLoadState(SceneLoadState.LOADING);
        player.setEnterSceneToken(Utils.randomRange(1000, 99999));

        var sceneTags =
            PacketPlayerWorldSceneInfoListNotify.getSceneTagIds(
                player.getSceneId(), player);

        var proto =
            PlayerEnterSceneNotify.newBuilder()
                // 4.8: login must use ENTER_TYPE_SELF. Forcing ENTER_TYPE_GOTO here
                // leaves the client stuck on a white screen (verified), so the entry type
                // of the working 4.7/5.0 login path is kept. prev_pos/prev_scene_id alone
                // do not fix the camera either; see HandlerPostEnterSceneReq.
                .setSceneId(player.getSceneId())
                .setPos(player.getPosition().toProto())
                .setEnterSceneBeginTime(System.currentTimeMillis())
                .setType(EnterType.ENTER_TYPE_SELF)
                .setEnterReason(EnterReason.Login.getValue())
                .setWorldType(1)
                // 4.8: isFirstLoginEnterScene() is !hasSentLoginPackets, i.e. always true on
                // login. That put the 4.8 client into the "very first entry" prologue mode
                // (Start Journey door + scripted intro camera) on every login, which locks
                // mouse-look until something resets the camera (e.g. a teleport). Only a
                // brand-new account should ever get this flag; treat every login as a
                // normal returning login for now.
                .setIsFirstLoginEnterScene(false)
                // The working GOTO/teleport path always carries rot; login did not, leaving
                // the client to bind camera yaw to a zero/undefined rotation.
                // 4.8 EXPERIMENT: the 4.7/5.0 login builders never send rot, and with rot
                // the 4.8 client put the camera at the avatar's position looking along its
                // facing (no avatar in frame). Omit it again and let the client build the
                // default third-person camera.
                // .setRot(player.getRotation().toProto())
                .setTargetUid(player.getUid())
                .setEnterSceneToken(player.getEnterSceneToken())
                .setWorldLevel(player.getWorldLevel())
                .addAllSceneTagIdList(sceneTags)
                .setSceneTransaction(
                    player.getSceneId()
                        + "-"
                        + player.getUid()
                        + "-"
                        + (int) (System.currentTimeMillis() / 1000)
                        + "-"
                        + 18402);



        var built = proto.build();
        emu.grasscutter.Grasscutter.getLogger().info(
            "[4.8 ENTER_SELF] fields:\n{}rawHex={}",
            built.toString(),
            emu.grasscutter.utils.Utils.bytesToHex(built.toByteArray()));
        this.setData(built);
    }


    public PacketPlayerEnterSceneNotify(
        Player player, EnterType type, EnterReason reason, int newScene, Position newPos) {
        this(player, player, type, reason, newScene, newPos);
    }

    public PacketPlayerEnterSceneNotify(Player player, TeleportProperties teleportProperties) {
        this(player, player, teleportProperties);
    }

    public PacketPlayerEnterSceneNotify(
        Player player,
        Player target,
        EnterType type,
        EnterReason reason,
        int newScene,
        Position newPos) {
        this(
            player,
            target,
            TeleportProperties.builder()
                .enterType(type)
                .enterReason(reason)
                .sceneId(newScene)
                .teleportTo(newPos)
                .build());
    }

    // Teleport or go somewhere
    public PacketPlayerEnterSceneNotify(
        Player player, Player target, TeleportProperties teleportProperties) {
        super(PacketOpcodes.PlayerEnterSceneNotify, 11);

        player.setSceneLoadState(SceneLoadState.LOADING);
        player.setEnterSceneToken(Utils.randomRange(1000, 99999));

        var tags = target.getSceneTags().getOrDefault(teleportProperties.getSceneId(), Set.of());

        var proto =
            PlayerEnterSceneNotify.newBuilder()
                .setPrevSceneId(player.getSceneId())
                .setPrevPos(player.getPosition().toProto())
                .setSceneId(teleportProperties.getSceneId())
                .setPos(teleportProperties.getTeleportTo().toProto())
                .setEnterSceneBeginTime(System.currentTimeMillis())
                .setType(teleportProperties.getEnterType())
                .setTargetUid(target.getUid())
                .setEnterSceneToken(player.getEnterSceneToken())
                .setWorldLevel(target.getWorld().getWorldLevel())
                .setEnterReason(teleportProperties.getEnterReason().getValue())
                .setWorldType(1)
                .addAllSceneTagIdList(tags)
                .setSceneTransaction(
                    teleportProperties.getSceneId()
                        + "-"
                        + target.getUid()
                        + "-"
                        + (int) (System.currentTimeMillis() / 1000)
                        + "-"
                        + 18402);

        if (teleportProperties.getTeleportRot() != null) {
            proto.setRot(teleportProperties.getTeleportRot().toProto());
        }

        var built = proto.build();
        emu.grasscutter.Grasscutter.getLogger().info(
            "[4.8 ENTER_SELF] fields:\n{}rawHex={}",
            built.toString(),
            emu.grasscutter.utils.Utils.bytesToHex(built.toByteArray()));
        this.setData(built);
    }


    // Go home
    public PacketPlayerEnterSceneNotify(
        Player player, int targetUid, TeleportProperties teleportProperties, boolean other) {
        super(PacketOpcodes.PlayerEnterSceneNotify, 11);

        player.setSceneLoadState(SceneLoadState.LOADING);
        player.setEnterSceneToken(Utils.randomRange(1000, 99999));

        var proto =
            PlayerEnterSceneNotify.newBuilder()
                .setPrevSceneId(player.getSceneId())
                .setPrevPos(player.getPosition().toProto())
                .setSceneId(teleportProperties.getSceneId())
                .setPos(teleportProperties.getTeleportTo().toProto())
                .setEnterSceneBeginTime(System.currentTimeMillis())
                .setType(other ? EnterType.ENTER_TYPE_OTHER_HOME : EnterType.ENTER_TYPE_SELF_HOME)
                .setTargetUid(targetUid)
                .setEnterSceneToken(player.getEnterSceneToken())
                .setEnterReason(teleportProperties.getEnterReason().getValue())
                .setWorldType(64)
                .setSceneTransaction(
                    teleportProperties.getSceneId()
                        + "-"
                        + targetUid
                        + "-"
                        + (int) (System.currentTimeMillis() / 1000)
                        + "-"
                        + 105092);

        var built = proto.build();
        emu.grasscutter.Grasscutter.getLogger().info(
            "[4.8 ENTER_SELF] fields:\n{}rawHex={}",
            built.toString(),
            emu.grasscutter.utils.Utils.bytesToHex(built.toByteArray()));
        this.setData(built);
    }

}
