package com.workhelper.api.socket.protocol.http.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.*;
import io.netty.util.CharsetUtil;
import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.SingleThreadEventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class BusinessHttpSvHandler extends ChannelInboundHandlerAdapter {

    SocketLoopVo loop;

    Logger logger = LoggerFactory.getLogger(BusinessHttpSvHandler.class);
    ObjectMapper mapper= new ObjectMapper();

    private static final AtomicInteger counter = new AtomicInteger(0);

    public BusinessHttpSvHandler(SocketLoopVo loop){
        this.loop = loop;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ReciveHttpDto reciveDto = (ReciveHttpDto) msg;
        boolean keepAlive = reciveDto.isKeepAlive();
        try {
            reciveDto.setChannel(ctx.channel());
            if(reciveDto.getBzMethod() == null || reciveDto.getBzMethod().isEmpty()){
                InetSocketAddress host = (InetSocketAddress) ctx.channel().remoteAddress();
                logger.info("channelRead [BZ_METHOD_MISSING] :: LOOP_GRP={}, IP={}, PORT={}, reciveDto={}",loop.getLoopGrp(),host.getAddress().getHostAddress(),host.getPort(),reciveDto);
                throw new Exception("BZ_METHOD_MISSING");
            }

            logger.info("BusinessHttpHandler channelRead run action info :: LOOP_GRP={}, BZ_METHOD ={}",loop.getLoopGrp(),reciveDto.getBzMethod());
            Object rslt = SocketMain.actionRegistry.runAction(reciveDto.getBzMethod(), reciveDto);

            if(rslt == null){ // 의도적으로 null 반환시
                ObjectNode node = mapper.createObjectNode();
                node.put("result", "ok");
                sendResponse(node.toString(), ctx.channel(), HttpResponseStatus.OK,keepAlive);
                
            }else if (rslt instanceof FullHttpResponse) { // 자체 객체 반환시
                ctx.channel().writeAndFlush(rslt).addListener(ChannelFutureListener.CLOSE);

            }else if ((rslt instanceof Collection<?> || rslt instanceof Map<?, ?>) &&  mapper.canSerialize(rslt.getClass())) { // Map 등 시리얼라이즈 가능한 선에서 자유롭게 반환
                byte[] json = mapper.writeValueAsBytes(rslt);
                JsonNode node = mapper.readTree(json);
                sendResponse(node.toString(), ctx.channel(), HttpResponseStatus.OK,keepAlive);
                
            }else if (rslt instanceof String) { // Map 등 시리얼라이즈 가능한 선에서 자유롭게 반환
                sendResponse(rslt.toString(), ctx.channel(), HttpResponseStatus.OK,keepAlive);

            }else{
                // 직렬화 불가능한 타입의 경우 에러 반환
                throw new Exception("server return message error");
            }

            if("Y".equals(loop.getLogYn())){
                int count = counter.incrementAndGet();
                if (count % 30 == 0) {
                    EventExecutor executor = ctx.executor();
                    if (executor instanceof SingleThreadEventExecutor) {
                        int queueSize = ((SingleThreadEventExecutor) executor).pendingTasks();
                        if (queueSize > 50) {
                            // 과부하, 병목 대응
                            logger.info("LOOP_GRP:{} workThread too much pool size!!!! = {}",loop.getLoopGrp(),queueSize);
                        }
                        logger.info("LOOP_GRP:{} workThread pool size = {}",loop.getLoopGrp(),queueSize);
                    }
                    counter.set(0);
                }
            }
        } catch (Exception e) {
            ObjectNode node = mapper.createObjectNode();
            node.put("result", "fail");
            node.put("message", e.getMessage());
            sendResponse(node.toString(), ctx.channel(), HttpResponseStatus.INTERNAL_SERVER_ERROR,keepAlive);
            logger.error("channelRead exception :: LOOP_GRP={} ReciveHttpDto={}",loop.getLoopGrp(),reciveDto,e);
        }finally {
            FullHttpRequest copyRequest = reciveDto.getRequest();
            if (copyRequest != null) {
                reciveDto.setRequest(null); // DTO에 남은 참조를 제거해 중복 해제 방지
                copyRequest.release();
            }
        }
    }

    public void sendResponse(String message, Channel ch, HttpResponseStatus stat, boolean keepAlive){
        logger.info("sendResponse LOOP_GRP:{} responseStr={}",this.loop.getLoopGrp(),message);
        FullHttpResponse response = new DefaultFullHttpResponse(  HttpVersion.HTTP_1_1, stat, Unpooled.copiedBuffer(message, CharsetUtil.UTF_8) );
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=UTF-8");
        response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, response.content().readableBytes());

        if (keepAlive) {
            HttpUtil.setKeepAlive(response, true);
//            ch.writeAndFlush(response);
             // 킵모드를 사용하지만 일부 요청에서 채널을 재사용하지않고 보내기 때문에 일단 끊음.
            ch.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
        } else {
            ch.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
        }
    }

}
