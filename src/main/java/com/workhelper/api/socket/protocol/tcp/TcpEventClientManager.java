package com.workhelper.api.socket.protocol.tcp;

import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.ProtocolIf;
import com.workhelper.api.socket.protocol.tcp.conf.SkChannelInitializer;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;

public class TcpEventClientManager implements ProtocolIf {

    private final SocketLoopVo loop;
    private EventLoopGroup group;
    private DefaultEventExecutorGroup workTh;
    private Bootstrap bootstrap;
    private boolean isRunning  = false;
    private final ReentrantLock loopLock = new ReentrantLock();

    Logger logger = LoggerFactory.getLogger(TcpEventClientManager.class);

    public TcpEventClientManager(SocketLoopVo loop) {
        this.loop = loop;
        generateLoop();
    }

    public void generateLoop() {
        this.loop.createChannelGroup();
        this.group = new NioEventLoopGroup(loop.getLoopThrCnt(), new DefaultThreadFactory(loop.getLoopGrp()+ "_group"));
        this.workTh = new DefaultEventExecutorGroup(loop.getWkThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_work"));
        this.bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.SO_KEEPALIVE, true)
                .option(ChannelOption.RCVBUF_ALLOCATOR, new AdaptiveRecvByteBufAllocator(10240, 16384, 16384))
                .option(ChannelOption.TCP_NODELAY, true)
                .handler(new SkChannelInitializer(loop, workTh));
    }

    @Override
    public synchronized void startLoopGrp() {
        logger.info("skip to start event sokcet :: LOOP_GRP={}", loop.getLoopGrp());
        if (this.group.isShutdown() || this.group.isTerminated()) {
            this.isRunning = true;
            generateLoop();
        }
    }

    @Override
    public String stopLoopGrp() {
        if (group.isShuttingDown()) {
            return group.isTerminated() ? "STOPPED" : "STOPPING";
        }

        if (!loopLock.tryLock()) {
            return "LOCK";
        }
        try {
            CompletableFuture.runAsync(() -> {
                try {
                    workTh.shutdownGracefully().sync();
                    loop.getChannelGroup().close().sync();
                    group.shutdownGracefully().sync();
                    isRunning = false;
                    logger.info("Server closeLoopGrp LOOP_GRP:{}", loop.getLoopGrp());
                } catch (InterruptedException e) {
                    //Thread.currentThread().interrupt();
                    logger.error("stopLoopGrp exception ::{}", e);
                }
            });
        } catch (Exception e) {
            logger.error("stopSocket exception LOOP_GRP:{}", loop.getLoopGrp(), e);
            return "ERROR";
        } finally {
            loopLock.unlock();
        }
        return "STOPPING";
    }

    @Override
    public void sendMsg(SendDto sendDto) {
        startSocket(null, sendDto);
    }

    @Override
    public void sendMsg(String skId, SendDto sendDto) {
        startSocket(skId, sendDto);
    }

    public synchronized void startSocket(String skId, SendDto send) {

        if (this.group.isShutdown() || this.group.isTerminated()) {
            logger.info("startSocket fail :: LOOP_GRP:{} is not running", this.loop.getLoopGrp());
            return;
        }

        for (SocketVo socket : this.loop.getSocketDtoList()) {
            // 사용 여부 체크
            if (!"Y".equals(socket.getUseYn())) {
                continue;
            }
            if (skId != null) {
                if (skId.equals(socket.getSkId())) {
                    connect(socket, send);
                    break;
                }
                continue;
            }
            // skId가 없으면 전체 실행
            connect(socket, send);
        }
    }


    public void connect(SocketVo socket, SendDto send) {
        try {
            Bootstrap boot = bootstrap.clone();
            boot.attr(ChannelKeys.SK_ID, socket.getSkId());
            boot.attr(ChannelKeys.LOOP_GRP, socket.getLoopGrp());
            boot.attr(ChannelKeys.CH_COLOR, socket.getChannelColor());
            boot.attr(ChannelKeys.TRAFFIC_MONITOR, "N");
            boot.attr(ChannelKeys.CH_PARAM, send.getParameter());
            ChannelFuture future = boot.connect(socket.getSkIp(), socket.getSkPort());
            future.addListener((ChannelFutureListener) f -> {
                if (f.isSuccess() && f.channel().isRegistered() && f.channel().isActive()) {
                    SocketUtility.logConnChannel(loop.getLoopGrp(),f.channel().attr(ChannelKeys.SK_ID).get(),"ACTIVE",f.channel());
                    f.channel().writeAndFlush(send);
                } else {
                    f.channel().close();
                    logger.info("connect [alias] :: tt={}");
                }
            });

        } catch (Exception e) {
            logger.error("connect exception :: {}", e);
        }

    }

    @Override
    public List<EventLoopGroup> getEventLoopGroup() {
        return Arrays.asList(this.group);
    }

    @Override
    public SocketVo getSocketVo(String skId) {
        return null;
    }

    @Override
    public boolean stopTargetSocket(String skId) {
        return false;
    }

    @Override
    public boolean startTargetSocket(String skId) {
        return false;
    }

    @Override
    public boolean addSocket(SocketVo socket) {
        return false;
    }
}
