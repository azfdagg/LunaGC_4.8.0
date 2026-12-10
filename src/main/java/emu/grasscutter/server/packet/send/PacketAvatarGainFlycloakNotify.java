package emu.grasscutter.server.packet.send;

import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.AvatarGainFlycloakNotifyOuterClass.AvatarGainFlycloakNotify;

public class PacketAvatarGainFlycloakNotify extends BasePacket {

    public PacketAvatarGainFlycloakNotify(int flycloak) {
        super(PacketOpcodes.AvatarGainFlycloakNotify, 11);

        AvatarGainFlycloakNotify proto =
                AvatarGainFlycloakNotify.newBuilder().setFlycloakId(flycloak).build();

        this.setData(proto);
    }
}
