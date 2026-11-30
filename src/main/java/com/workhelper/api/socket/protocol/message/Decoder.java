package com.workhelper.api.socket.protocol.message;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.protocol.message.codec.*;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;

public class Decoder extends ByteToMessageDecoder {

    final SocketLoopVo loop;
    MessageIf messageDecoder;

    Logger logger = LoggerFactory.getLogger(Decoder.class);

    public Decoder(SocketLoopVo loop){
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
    protected void decode(ChannelHandlerContext ctx, ByteBuf byteBuf, List<Object> list) throws Exception {
        try {
            InetSocketAddress remote = (InetSocketAddress) ctx.channel().remoteAddress();
            while (true) {
                // 최소 길이 확보 전까지는 대기
                if (byteBuf.readableBytes() < loop.getMinLeng()) return;
                if (byteBuf.readableBytes() > loop.getMaxLeng()) {
                    logger.info("decode [maxLeng 초과] :: readableBytes={}",  byteBuf.readableBytes());
                    ctx.channel().close();
                    return;
                }

                byteBuf.markReaderIndex(); // 아직 패킷이 다 안 들어왔을 경우 대비

                int packetLeng = messageDecoder.readPacketLength(byteBuf);
                // 길이필드 읽느라 이동한 readerIndex를 되돌림 (전체 프레임을 다시 읽기 위해)
                byteBuf.resetReaderIndex();
                if (packetLeng == 0) return;

                // 전체 패킷이 들어오지 않았으면 readerIndex 되돌리고 대기
                if (packetLeng > byteBuf.readableBytes()) {
                    logger.info("decode [packetLeng] ::={}, readableBytes={}", packetLeng, byteBuf.readableBytes());
                    return;
                }

                // 패킷 읽기
                byte[] bytes = new byte[packetLeng];
                byteBuf.readBytes(bytes);

                String skId = ctx.channel().attr(ChannelKeys.SK_ID).get();
                String trafficMonitor = ctx.channel().attr(ChannelKeys.TRAFFIC_MONITOR).get();

                // 데이터 디코딩
                ReciveDto data = messageDecoder.messageDecode(bytes);
                data.setSkId(skId);
                data.setParameter(ctx.channel().attr(ChannelKeys.CH_PARAM).get());

                if("Y".equals(this.loop.getLogYn())){
                    logger.info("decode {}:{} parameter={}, msgId={} target={}:{} bytes={}",
                    loop.getLoopGrp(), skId, data.getParameter(), data.getMsgId(), remote.getHostString(), remote.getPort(), new String(data.getTotalBytes()));
                    SocketUtility.logPacket(loop.getLoopGrp(), skId, data.getMsgId(), " IN", bytes);
                }

                if("Y".equals(trafficMonitor)) {
                    ChannelTraffic traffic = SocketMain.trafficMap.get(ctx.channel());
                    if (traffic != null) {
                        traffic.addRead(bytes.length);
                    }
                    ctx.channel().attr(ChannelKeys.LAST_RES_TM).set(SocketUtility.getCurrentTime());
                }
                list.add(data);
            }
        } catch (Exception e) {
            logger.info("decode [exception] :: {}",e);
            ctx.close();
        }

    }




}
