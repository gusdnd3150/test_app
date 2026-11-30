package com.workhelper.api.socket.protocol.message;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.message.codec.JsonCodec;
import com.workhelper.api.socket.protocol.message.codec.MessageIf;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageDecoder;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;

public class WebSkDecoder extends MessageToMessageDecoder<TextWebSocketFrame> {

    final SocketLoopVo loop;
    MessageIf messageDecoder;

    Logger logger = LoggerFactory.getLogger(WebSkDecoder.class);

    public WebSkDecoder(SocketLoopVo loop) {
        this.loop = loop;
        messageDecoder = new JsonCodec(loop);
    }


    @Override
    protected void decode(ChannelHandlerContext ctx, TextWebSocketFrame frame, List<Object> list) throws Exception {
        try {

            String reciveJsonStr = frame.text();
            InetSocketAddress remote = (InetSocketAddress) ctx.channel().remoteAddress();
            String skId = ctx.channel().attr(ChannelKeys.SK_ID).get();

            // 데이터 디코딩
            ReciveDto data = messageDecoder.messageDecode(reciveJsonStr.getBytes());
            data.setParameter(ctx.channel().attr(ChannelKeys.CH_PARAM).get());
            data.setSkId(skId);
            
            if("Y".equals(this.loop.getLogYn())){
                logger.info("decode {}:{} parameter={}, msgId={} target={}:{} bytes={}",
                    loop.getLoopGrp(), skId, data.getParameter(), data.getMsgId(), remote.getHostString(), remote.getPort(), new String(reciveJsonStr.getBytes()));
                SocketUtility.logPacket(loop.getLoopGrp(), skId, data.getMsgId(), " IN", reciveJsonStr.getBytes());
            }

            list.add(data);

            String trafficMonitor = ctx.channel().attr(ChannelKeys.TRAFFIC_MONITOR).get();
            if ("Y".equals(trafficMonitor)) {
                ChannelTraffic traffic = SocketMain.trafficMap.get(ctx.channel());
                if (traffic != null) {
                    traffic.addRead(reciveJsonStr.getBytes().length);
                }
                ctx.channel().attr(ChannelKeys.LAST_RES_TM).set(SocketUtility.getCurrentTime());
            }

        } catch (Exception e) {
            logger.error("decode [exception] :: {}", e);

        }
    }
}
