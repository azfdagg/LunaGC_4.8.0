package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.DungeonShowReminderNotifyOuterClass;

public class PacketDungeonShowReminderNotify extends BasePacket {

    public PacketDungeonShowReminderNotify(int reminderId) {
        super(PacketOpcodes.DungeonShowReminderNotify, 11);

        var proto = DungeonShowReminderNotifyOuterClass.DungeonShowReminderNotify.newBuilder();

        proto.setReminderId(reminderId);

        this.setData(proto);
    }
}
