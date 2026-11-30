package com.workhelper.api.socket.protocol.http.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.common.BzActivetor;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketEventVo;
import com.workhelper.api.socket.vo.SocketInVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.*;
import io.netty.handler.codec.http.multipart.Attribute;
import io.netty.handler.codec.http.multipart.FileUpload;
import io.netty.handler.codec.http.multipart.HttpPostRequestDecoder;
import io.netty.handler.codec.http.multipart.InterfaceHttpData;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

public class HttpServerHandler extends ChannelInboundHandlerAdapter {

    final SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(HttpServerHandler.class);
    private static final ObjectMapper mapper = new ObjectMapper();

    public HttpServerHandler(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        loop.setChildChannel(ch);
        SocketUtility.logConnChannel(loop.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"ACTIVE",ch);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        SocketUtility.logConnChannel(loop.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"CLOSE",ch);
        logger.info("channelInactive :: {}:{}:{}", loop.getLoopGrp(), ch.attr(ChannelKeys.SK_ID).get(), ch.remoteAddress());
        removeChannel(ch);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        super.channelRead(ctx, msg);
    }


    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            String skid =  ctx.channel().attr(ChannelKeys.SK_ID).get();
            IdleStateEvent event = (IdleStateEvent) evt;
            IdleState state = event.state();
            if (state == IdleState.ALL_IDLE) {
                logger.info("userEventTriggered idle close :: {}:", skid,ctx.channel());
                ctx.channel().close();
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        Channel ch = ctx.channel();
        logger.info("exceptionCaught :: LOOP_GRP={} exception={},{}",this.loop.getLoopGrp(),ch,cause);
    }


    public void removeChannel(Channel ch) {
        if(ch == null) return;

        try {
            loop.removeChannel(ch);
            SocketUtility.logConnChannel(loop.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"CLOSE",ch);

            if(ch.attr(ChannelKeys.TRAFFIC_MONITOR).get().equals("Y")){
                SocketMain.trafficMap.remove(ch);
            }
            logger.info("removeChannel channelClose:: {}:{}:{}",loop.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),ch.remoteAddress());
        } catch (Exception e) {
            logger.error("removeChannel :: exception {},{}", e.getMessage(), e);
        }finally {
            ch.close();
        }
    }
}