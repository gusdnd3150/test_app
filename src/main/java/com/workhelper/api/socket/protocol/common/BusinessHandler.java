package com.workhelper.api.socket.protocol.common;

import com.workhelper.api.config.AppContextProvider;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.SingleThreadEventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public class BusinessHandler extends ChannelInboundHandlerAdapter {

    SocketLoopVo socketDto;

    Logger logger = LoggerFactory.getLogger(BusinessHandler.class);

     private static final AtomicInteger counter = new AtomicInteger(0);

    public BusinessHandler(SocketLoopVo socketDto){
        this.socketDto = socketDto;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ReciveDto reciveDto = (ReciveDto) msg;
        try {
            reciveDto.setChannel(ctx.channel());
            if(reciveDto.getBzMethod() == null || reciveDto.getBzMethod().isEmpty()){
                InetSocketAddress host = (InetSocketAddress) ctx.channel().remoteAddress();
                logger.info("channelRead [BZ_METHOD_MISSING] :: LOOP_GRP={}, IP={}, PORT={}, reciveDto={}",socketDto.getLoopGrp(),host.getAddress().getHostAddress(),host.getPort(),reciveDto);
                return;
            }

            logger.info("BusinessHandler channelRead run action info :: LOOP_GRP={}, BZ_METHOD ={}",socketDto.getLoopGrp(),reciveDto.getBzMethod());
            SocketMain.actionRegistry.runAction(reciveDto.getBzMethod(), reciveDto);

            if("Y".equals(socketDto.getLogYn())){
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
            logger.error("channelRead exceptopn :: LOOP_GRP={} reciveDto={}",socketDto.getLoopGrp(),reciveDto,e);
        }
    }
}
