package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.TowerTeamSelectRspOuterClass.TowerTeamSelectRsp;

public class PacketTowerTeamSelectRsp extends BasePacket {

    public PacketTowerTeamSelectRsp() {
        super(PacketOpcodes.TowerTeamSelectRsp, 11);

        TowerTeamSelectRsp proto = TowerTeamSelectRsp.newBuilder().build();

        this.setData(proto);
    }
}
