package com.workhelper.api.socket.protocol.http.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.vo.SocketInVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public class HttpClientHandler extends ChannelInboundHandlerAdapter {

    private static final ObjectMapper mapper = new ObjectMapper();
    final SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(HttpClientHandler.class);

    public HttpClientHandler(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        super.channelActive(ctx);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        HttpPoolLease.releaseOnce(ch);

        super.channelInactive(ctx);
        SocketUtility.logConnChannel(loop.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"CLOSE",ch);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        super.channelRead(ctx, msg);
    }
public static byte[] addExtraBytes(byte[] data, byte[] extra) {
		byte[] result = Arrays.copyOf(data, data.length + extra.length);
		System.arraycopy(extra, 0, result, data.length, extra.length);
		return result;
	}
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        Channel ch = ctx.channel();
        logger.info("exceptionCaught :: LOOP_GRP={} exception={},{}",this.loop.getLoopGrp(),ch,cause);
        HttpPoolLease.closeAndRelease(ch);
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            String skid =  ctx.channel().attr(ChannelKeys.SK_ID).get();
            IdleStateEvent event = (IdleStateEvent) evt;
            IdleState state = event.state();
            if (state == IdleState.READER_IDLE) {
                HttpPoolLease.closeAndRelease(ctx.channel());
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

}
