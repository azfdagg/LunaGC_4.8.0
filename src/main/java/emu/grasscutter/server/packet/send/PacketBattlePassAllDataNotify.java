package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.BattlePassAllDataNotifyOuterClass.BattlePassAllDataNotify;

public class PacketBattlePassAllDataNotify extends BasePacket {
    public PacketBattlePassAllDataNotify(Player player) {
        super(PacketOpcodes.BattlePassAllDataNotify, 11);

        var proto = BattlePassAllDataNotify.newBuilder();
        proto.setHaveCurSchedule(false);

        /* Перевести BattlePassSchedule и BattlePassMission на 4.8 перед включением:
        proto.setHaveCurSchedule(true).setCurSchedule(player.getBattlePassManager().getScheduleProto());

        for (var missionData : GameData.getBattlePassMissionDataMap().values()) {
            if (!missionData.isValidRefreshType()) {
                continue;
            }
            if (player.getBattlePassManager().hasMission(missionData.getId())) {
                proto.addMissionList(
                        player.getBattlePassManager().loadMissionById(missionData.getId()).toProto());
            } else {
                proto.addMissionList(missionData.toProto());
            }
        }
        */

        setData(proto.build());
    }
}
