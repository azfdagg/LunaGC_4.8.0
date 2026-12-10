package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.AvatarChangeElementTypeRspOuterClass.AvatarChangeElementTypeRsp;

public class PacketAvatarChangeElementTypeRsp extends BasePacket {

    public PacketAvatarChangeElementTypeRsp() {
        super(PacketOpcodes.AvatarChangeElementTypeRsp, 11);
    }

    public PacketAvatarChangeElementTypeRsp(int retcode) {
        super(PacketOpcodes.AvatarChangeElementTypeRsp, 11);

        if (retcode > 0) {
            AvatarChangeElementTypeRsp proto =
                    AvatarChangeElementTypeRsp.newBuilder().setRetcode(retcode).build();

            this.setData(proto);
        }
    }
}
