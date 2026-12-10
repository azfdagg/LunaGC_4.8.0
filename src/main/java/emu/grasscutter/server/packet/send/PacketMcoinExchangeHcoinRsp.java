package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.McoinExchangeHcoinRspOuterClass;

public class PacketMcoinExchangeHcoinRsp extends BasePacket {

    public PacketMcoinExchangeHcoinRsp(int retCode) {
        super(PacketOpcodes.McoinExchangeHcoinRsp, 11);

        McoinExchangeHcoinRspOuterClass.McoinExchangeHcoinRsp proto =
                McoinExchangeHcoinRspOuterClass.McoinExchangeHcoinRsp.newBuilder()
                        .setRetcode(retCode)
                        .build();

        this.setData(proto);
    }
}
