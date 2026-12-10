package emu.grasscutter.server.packet.recv;

import com.google.protobuf.CodedInputStream;
import com.google.protobuf.WireFormat;
import emu.grasscutter.net.packet.*;
import emu.grasscutter.net.proto.PacketHeadOuterClass.PacketHead;
import emu.grasscutter.server.game.GameSession;
import emu.grasscutter.server.packet.send.PacketPingRsp;

@Opcodes(PacketOpcodes.PingReq)
public class HandlerPingReq extends PacketHandler {

    @Override
    public void handle(GameSession session, byte[] header, byte[] payload) throws Exception {
        int seqId = 0;
        try {
            PacketHead head = PacketHead.parseFrom(header);
            seqId = head.getClientSequenceId();
        } catch (Exception ignored) {
        }

        int clientTime = (int) (System.currentTimeMillis() / 1000L);
        try {
            CodedInputStream input = CodedInputStream.newInstance(payload);
            while (!input.isAtEnd()) {
                int tag = input.readTag();
                if (tag == 0) break;
                int wireType = WireFormat.getTagWireType(tag);
                if (wireType == WireFormat.WIRETYPE_VARINT) {
                    int val = (int) input.readInt64();
                    if (val > 1_000_000_000) clientTime = val;
                } else if (wireType == WireFormat.WIRETYPE_FIXED32) {
                    int val = input.readFixed32();
                    if (val > 1_000_000_000) clientTime = val;
                } else {
                    input.skipField(tag);
                }
            }
        } catch (Exception ignored) {
        }

        session.updateLastPingTime(clientTime);
        session.send(new PacketPingRsp(seqId, clientTime));
    }
}
