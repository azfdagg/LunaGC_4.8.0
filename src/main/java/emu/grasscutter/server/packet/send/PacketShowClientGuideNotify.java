package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.ShowClientGuideNotifyOuterClass.ShowClientGuideNotify;

public class PacketShowClientGuideNotify extends BasePacket {

    public PacketShowClientGuideNotify(String guideName) {
        super(PacketOpcodes.ShowClientGuideNotify, 11);

        ShowClientGuideNotify proto =
                ShowClientGuideNotify.newBuilder().setGuideName(guideName).build();
        this.setData(proto);
    }
}
