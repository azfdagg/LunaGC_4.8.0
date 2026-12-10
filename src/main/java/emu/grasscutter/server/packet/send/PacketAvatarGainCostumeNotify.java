package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.AvatarGainCostumeNotifyOuterClass.AvatarGainCostumeNotify;

public class PacketAvatarGainCostumeNotify extends BasePacket {

    public PacketAvatarGainCostumeNotify(int costumeId) {
        super(PacketOpcodes.AvatarGainCostumeNotify, 11);

        AvatarGainCostumeNotify proto =
                AvatarGainCostumeNotify.newBuilder().setCostumeId(costumeId).build();

        this.setData(proto);
    }
}
