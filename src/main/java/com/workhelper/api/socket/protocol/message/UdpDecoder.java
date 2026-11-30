package com.workhelper.api.socket.protocol.message;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.message.codec.*;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.socket.DatagramPacket;
import io.netty.handler.codec.MessageToMessageDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;

public class UdpDecoder extends MessageToMessageDecoder<DatagramPacket> {

    final SocketLoopVo loop;
    MessageIf messageDecoder;

    Logger logger = LoggerFactory.getLogger(UdpDecoder.class);

    public UdpDecoder(SocketLoopVo loop) {
        this.loop = loop;

        if(loop.getHdType().equals("LENGTH")){
            messageDecoder = new LenghCodec(loop);
        }else if(loop.getHdType().equals("JSON")){
            messageDecoder = new JsonCodec(loop);
        }else if(loop.getHdType().equals("FREE")){
            messageDecoder = new FreeCodec(loop);
        }else if(loop.getHdType().equals("PLC_LS_FENET")){
            messageDecoder = new LsXgtCodec(loop);
        }else if(loop.getHdType().equals("PLC_MC_PROTOCOL")){
            messageDecoder = new McCodec(loop);
        }else if(loop.getHdType().equals("PLC_MC_ASCII")){
            messageDecoder = new McAsciiCodec(loop);
        }
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, DatagramPacket packet, List<Object> out) throws Exception {
        try {
            byte[] bytes = new byte[packet.content().readableBytes()];
            packet.content().readBytes(bytes);

            String skId = ctx.channel().attr(ChannelKeys.SK_ID).get();
            String trafficMonitor = ctx.channel().attr(ChannelKeys.TRAFFIC_MONITOR).get();
            InetSocketAddress sender = packet.sender();

            ReciveDto data = messageDecoder.messageDecode(bytes);
            data.setSkId(skId);

            if ("Y".equals(loop.getLogYn())) {
                logger.info("udp decode {}:{} sender={}:{} bytes={}",
                        loop.getLoopGrp(), skId,
                        sender != null ? sender.getHostString() : "unknown",
                        sender != null ? sender.getPort() : -1,
                        new String(bytes));
                SocketUtility.logPacket(loop.getLoopGrp(), skId, data.getMsgId(), " IN", bytes);
            }

            if ("Y".equals(trafficMonitor)) {
                ChannelTraffic traffic = SocketMain.trafficMap.get(ctx.channel());
                if (traffic != null) {
                    traffic.addRead(bytes.length);
                }
                ctx.channel().attr(ChannelKeys.LAST_RES_TM).set(SocketUtility.getCurrentTime());
            }

            out.add(data);
        } catch (Exception e) {
            logger.error("udp decode exception :: {}", e);
        }
    }
}