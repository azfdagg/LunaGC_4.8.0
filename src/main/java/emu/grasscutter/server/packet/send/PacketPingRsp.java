package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.PingRspOuterClass.PingRsp;

public class PacketPingRsp extends BasePacket {

    public PacketPingRsp(int clientSeq, int time) {
        super(PacketOpcodes.PingRsp, 11);

        PingRsp proto =
            PingRsp.newBuilder()
                .setLKECBPMCNDA(clientSeq)
                .setEDOEENGNEEO(time)
                .setRetcode(0)
                .build();

        this.setData(proto);
    }
}
