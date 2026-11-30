package com.workhelper.api.socket.protocol.udp.conf;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UdpHandler extends ChannelInboundHandlerAdapter {

    final SocketLoopVo dto;

    Logger logger = LoggerFactory.getLogger(UdpHandler.class);

    public UdpHandler(SocketLoopVo dto) {
        this.dto = dto;
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        logger.error("exceptionCaught :: LOOP_GRP={} channel={} cause={}",
                dto.getLoopGrp(), ctx.channel(), cause.getMessage());
    }

    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) throws Exception {
        super.channelReadComplete(ctx);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        super.channelRead(ctx, msg);
    }

    /**
     * UDP 채널이 활성화될 때 호출됩니다.
     * - 서버(bind): 포트에 바인드 완료 후 호출
     * - 클라이언트(connect): 원격 주소와 연결 완료 후 호출 channelActive = "내 소켓이 준비됨" 의미 (상대방 상태 무관)
     */
    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        dto.setChildChannel(ch);
        SocketUtility.logConnChannel(dto.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"ACTIVE",ch);


        if (ch.attr(ChannelKeys.TRAFFIC_MONITOR).get() != null
                && ch.attr(ChannelKeys.TRAFFIC_MONITOR).get().equals("Y")) {
            SocketMain.trafficMap.put(ch, new ChannelTraffic());
        }

        logger.info("channelActive :: LOOP_GRP={} skId={} localAddress={}",
                dto.getLoopGrp(), ch.attr(ChannelKeys.SK_ID).get(), ch.localAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        dto.removeChannel(ch);
        SocketUtility.logConnChannel(dto.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"CLOSE",ch);

        if (ch.attr(ChannelKeys.TRAFFIC_MONITOR).get() != null
                && ch.attr(ChannelKeys.TRAFFIC_MONITOR).get().equals("Y")) {
            SocketMain.trafficMap.remove(ch);
        }

        logger.info("channelInactive :: LOOP_GRP={} skId={}",
                dto.getLoopGrp(), ch.attr(ChannelKeys.SK_ID).get());
        ch.close();
    }
}