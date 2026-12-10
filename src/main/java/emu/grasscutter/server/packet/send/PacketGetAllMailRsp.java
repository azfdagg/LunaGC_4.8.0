package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.mail.Mail;
import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.*;
import java.util.List;

public class PacketGetAllMailRsp extends BasePacket {

    public PacketGetAllMailRsp(Player player) {
        this(player, false);
    }

    public PacketGetAllMailRsp(Player player, boolean isCollected) {
        super(PacketOpcodes.GetAllMailRsp, 11);
        // 4.8.0 GetAllMailRsp (24861): retcode = 0 (пустое тело = валидный пустой список писем)
        this.setData(new byte[0]);
    }

    public PacketGetAllMailRsp(Player player, List<Mail> mailList, boolean isCollected) {
        this(player, isCollected);
    }
}
