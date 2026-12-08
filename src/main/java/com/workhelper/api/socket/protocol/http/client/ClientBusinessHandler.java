package com.workhelper.api.socket.protocol.http.client;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.SingleThreadEventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

public class ClientBusinessHandler extends ChannelInboundHandlerAdapter {

    SocketLoopVo socketDto;

    Logger logger = LoggerFactory.getLogger(ClientBusinessHandler.class);

     private static final AtomicInteger counter = new AtomicInteger(0);

    public ClientBusinessHandler(SocketLoopVo socketDto){
        this.socketDto = socketDto;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ResponseHttpDto reciveDto = (ResponseHttpDto) msg;
        Channel ch = ctx.channel();
        try {
            reciveDto.setChannel(ch);
            if(reciveDto.getBzMethod() == null || reciveDto.getBzMethod().isEmpty()){
                InetSocketAddress host = (InetSocketAddress) ctx.channel().remoteAddress();
                String error = SocketUtility.formatMessage("channelRead [BZ_METHOD_MISSING] :: LOOP_GRP={0}, IP={1}, PORT={2}, reciveDto={3}"
                        ,socketDto.getLoopGrp(),host.getAddress().getHostAddress(),host.getPort(),reciveDto);
                throw new Exception(error);
            }

            SocketMain.actionRegistry.runAction(reciveDto.getBzMethod(), reciveDto);

            if("Y".equals(socketDto.getLogYn())){
                logger.info("BusinessHandler channelRead run action info :: LOOP_GRP={}, BZ_METHOD ={}",socketDto.getLoopGrp(),reciveDto.getBzMethod());
                int count = counter.incrementAndGet();
                if (count % 30 == 0) {
                    EventExecutor executor = ctx.executor();
                    if (executor instanceof SingleThreadEventExecutor) {
                        int queueSize = ((SingleThreadEventExecutor) executor).pendingTasks();
                        if (queueSize > 50) {
                            // 과부하, 병목 대응
                            logger.info("LOOP_GRP:{} workThread too much pool size!!!! = {}",socketDto.getLoopGrp(),queueSize);
                        }
                        logger.info("LOOP_GRP:{} workThread pool size = {}",socketDto.getLoopGrp(),queueSize);
                    }
                    counter.set(0);
                }
            }
        } catch (Exception e) {
            logger.error("ClientBusinessHandler channelRead exception :: LOOP_GRP={} reciveDto={},{}",socketDto.getLoopGrp(),reciveDto,e);
        }finally {
            FullHttpResponse copyResponse = reciveDto.getResponse();
            if (copyResponse != null) {
                reciveDto.setResponse(null);
                copyResponse.release();
            }
        }
    }
}
