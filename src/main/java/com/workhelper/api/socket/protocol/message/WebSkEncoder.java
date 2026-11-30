package com.workhelper.api.socket.protocol.message;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.message.codec.JsonCodec;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.message.codec.MessageIf;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageEncoder;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;

public class WebSkEncoder extends MessageToMessageEncoder<SendDto> {

    final SocketLoopVo loop;
    MessageIf messageEncoder;


    Logger logger = LoggerFactory.getLogger(WebSkEncoder.class);

    public WebSkEncoder(SocketLoopVo loop) {
        this.loop = loop;
        messageEncoder = new JsonCodec(loop);
    }

    @Override
    protected void encode(ChannelHandlerContext ctx, SendDto msgDto, List<Object> out) throws Exception {

        InetSocketAddress remote = (InetSocketAddress) ctx.channel().remoteAddress();

        if (msgDto.getParameter() != null && !msgDto.getParameter().equals("")) {
            ctx.channel().attr(ChannelKeys.CH_PARAM).set(msgDto.getParameter());
        }
        String skId = ctx.channel().attr(ChannelKeys.SK_ID).get();
        String trafficMonitor = ctx.channel().attr(ChannelKeys.TRAFFIC_MONITOR).get();

        if (msgDto.getTotalBytes() != null && msgDto.getTotalBytes().length > 0 && msgDto.getMsgId() == null) {
            WebSocketFrame frame = new TextWebSocketFrame(new String(msgDto.getTotalBytes()));
            out.add(frame);
            if("Y".equals(this.loop.getLogYn())){
                logger.info("encode {}:{} parameter={}, msgId={} target={}:{} bytes={}",
                    loop.getLoopGrp(), skId, msgDto.getParameter(), "bytesSend", remote.getHostString(), remote.getPort(), new String(msgDto.getTotalBytes()));
                SocketUtility.logPacket(loop.getLoopGrp(), skId, null, "OUT", msgDto.getTotalBytes());
            }
            if ("Y".equals(trafficMonitor)) {
                ChannelTraffic traffic = SocketMain.trafficMap.get(ctx.channel());
                if (traffic != null) {
                    traffic.addWritten(msgDto.getTotalBytes().length);
                }
            }
            return;
        }

        SendDto send = messageEncoder.messageEncode(msgDto);
        if (null != send) {
            WebSocketFrame frame = new TextWebSocketFrame(new String(send.getTotalBytes()));
            out.add(frame);
            if("Y".equals(this.loop.getLogYn())){
                logger.info("encode {}:{} parameter={}, msgId={} target={}:{} bytes={}",
                    loop.getLoopGrp(), skId, msgDto.getParameter(), send.getMsgId(), remote.getHostString(), remote.getPort(), new String(send.getTotalBytes()));
                SocketUtility.logPacket(loop.getLoopGrp(), skId, send.getMsgId(), "OUT", send.getTotalBytes());
            }

            if ("Y".equals(trafficMonitor)) {
                ChannelTraffic traffic = SocketMain.trafficMap.get(ctx.channel());
                if (traffic != null) {
                    traffic.addWritten(send.getTotalBytes().length);
                }
            }
        }
    }

}
