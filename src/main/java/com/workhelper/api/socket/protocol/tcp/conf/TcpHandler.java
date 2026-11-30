package com.workhelper.api.socket.protocol.tcp.conf;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.protocol.common.BzActivetor;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketEventVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.concurrent.ScheduledFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class TcpHandler extends ChannelInboundHandlerAdapter {

    final SocketLoopVo dto;
    ScheduledExecutorService scheduler;
    Thread activeThread;
    Thread idleThread;
    Logger logger = LoggerFactory.getLogger(TcpHandler.class);

    public TcpHandler(SocketLoopVo dto){
        this.dto=dto;
    }


    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        Channel ch = ctx.channel();
        logger.info("exceptionCaught :: LOOP_GRP={} exception={},{}",this.dto.getLoopGrp(),ch,cause);
    }

    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) throws Exception {
        super.channelReadComplete(ctx);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        super.channelRead(ctx, msg);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        String skid =  ch.attr(ChannelKeys.SK_ID).get();
        removeChannel(ch);

        if (activeThread != null && activeThread.isAlive()) {
            activeThread.interrupt();
        }
        if (idleThread != null && idleThread.isAlive()) {
            idleThread.interrupt();
        }
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdownNow();
            try {
                if (!scheduler.awaitTermination(3, TimeUnit.SECONDS)) {
                    logger.warn("channelInactive scheduler did not terminate in time {}:{}", dto.getLoopGrp(), skid);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            logger.info("channelInactive stop scheduler {}:{} isShutdown={}, isTerminated={}"
                    , dto.getLoopGrp(), skid, scheduler.isShutdown(), scheduler.isTerminated());
        }
        logger.info("channelInactive :: SK_ID={} close event is done ",skid);
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        logger.info("channelActive :: skId={}",ch.attr(ChannelKeys.SK_ID).get());
        dto.setChildChannel(ch);
        if(!"EVENT".equals(this.dto.getConnType())){ // 이벤트 소켓의 활성은 매니저 클래스에서 먼저 확인됨.
            SocketUtility.logConnChannel(dto.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"ACTIVE",ch);
        }

        if(ch.attr(ChannelKeys.TRAFFIC_MONITOR).get().equals("Y")){
            SocketMain.trafficMap.put(ch, new ChannelTraffic());
        }

        SocketEventVo active = this.dto.getEvent("ACTIVE");
        SocketEventVo keep = this.dto.getEvent("KEEP");
        if (active != null) {
            active.setChannel(ch);
            logger.info("channelActive event start :: tt={}", active);
            BzActivetor activeEvent = new BzActivetor(active);
            this.activeThread = new Thread(activeEvent);
            this.activeThread.start();
        }
        if (keep != null) {
            keep.setChannel(ch);
            BzActivetor keepEvent = new BzActivetor(keep);
            logger.info("channelActive keep start :: tt={}", keep);
            this.scheduler = Executors.newScheduledThreadPool(1);
            this.scheduler.scheduleAtFixedRate(keepEvent, 3, keep.getSec(), TimeUnit.SECONDS);
        }
    }

    @Override
    public void channelUnregistered(ChannelHandlerContext ctx) throws Exception {
        super.channelUnregistered(ctx);
    }

    @Override
    public void channelRegistered(ChannelHandlerContext ctx) throws Exception {
        super.channelRegistered(ctx);
    }


   @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            IdleState state = event.state();
            if (state == IdleState.READER_IDLE) {
                SocketEventVo idle = this.dto.getEvent("IDLE_READ");

                if (idle != null) {
                    idle.setChannel(ctx.channel());
                    logger.info("userEventTriggered idle read start :: {}", idle);
                    BzActivetor idleEvent = new BzActivetor(idle);
                    this.idleThread = new Thread(idleEvent);
                    this.idleThread.start();
                }
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    public void removeChannel(Channel ch) {
        if(ch == null) return;

        try {
            dto.removeChannel(ch);
            SocketUtility.logConnChannel(dto.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"CLOSE",ch);

            if(ch.attr(ChannelKeys.TRAFFIC_MONITOR).get().equals("Y")){
                SocketMain.trafficMap.remove(ch);
            }
            logger.info("removeChannel channelClose:: {}:{}:{}",dto.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),ch.remoteAddress());
        } catch (Exception e) {
            logger.error("removeChannel :: exception {},{}", e.getMessage(), e);
        }finally {
            ch.close();
        }
    }
}
