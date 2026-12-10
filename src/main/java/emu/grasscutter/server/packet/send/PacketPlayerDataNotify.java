package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.game.props.PlayerProperty;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PlayerDataNotifyOuterClass.PlayerDataNotify;
import emu.grasscutter.net.proto.PropValueOuterClass.PropValue;

public class PacketPlayerDataNotify extends BasePacket {

    public PacketPlayerDataNotify(Player player) {
        super(PacketOpcodes.PlayerDataNotify, 11);

        PlayerDataNotify.Builder proto =
            PlayerDataNotify.newBuilder()
                .setNickName(player.getNickname())
                .setServerTime(System.currentTimeMillis())
                .setIsFirstLoginToday(true)
                .setRegionId(player.getRegionId());

        player.getProperties()
            .forEach(
                (key, value) -> {
                    proto.putPropMap(
                        key, PropValue.newBuilder().setType(key).setIval(value).setVal(value).build());
                });

        // Гарантируем наличие ключевых пропов игрока (уровень, стамина)
        int level = Math.max(1, player.getLevel());
        proto.putPropMap(
            PlayerProperty.PROP_PLAYER_LEVEL.getId(),
            PropValue.newBuilder()
                .setType(PlayerProperty.PROP_PLAYER_LEVEL.getId())
                .setIval(level)
                .setVal(level)
                .build());

        this.setData(proto.build());
    }
}
