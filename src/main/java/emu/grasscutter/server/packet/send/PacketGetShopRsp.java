package emu.grasscutter.server.packet.send;

import emu.grasscutter.game.player.Player;
import emu.grasscutter.net.packet.BasePacket;
import emu.grasscutter.net.packet.PacketOpcodes;
import emu.grasscutter.net.proto.GetShopRspOuterClass.GetShopRsp;
import emu.grasscutter.net.proto.ShopOuterClass.Shop;

public class PacketGetShopRsp extends BasePacket {

    public PacketGetShopRsp(Player player, int shopType) {
        super(PacketOpcodes.GetShopRsp, 11);

        Shop shop = Shop.newBuilder()
            .setShopType(shopType)
            .build();

        GetShopRsp proto = GetShopRsp.newBuilder()
            .setRetcode(0)
            .setShop(shop)
            .build();

        this.setData(proto);
    }
}
