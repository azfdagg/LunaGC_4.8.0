package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;

public final class PacketGetAllMailResultNotify extends BasePacket {
    public PacketGetAllMailResultNotify(Player player, boolean gifts) {
        super(PacketOpcodes.GetAllMailResultNotify, 11);
        this.setData(new byte[0]);
    }
}
