package com.workhelper.api.socket.protocol.websk;

import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.ProtocolIf;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.websk.conf.WeSkChannelInitializer;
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
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class WebSkClientManager implements Runnable, ProtocolIf {

    private final SocketLoopVo loop;
    private final String connTy;
    public EventLoopGroup group;
    private DefaultEventExecutorGroup workTh;
    private Bootstrap bootstrap;
    private boolean isRunning = false;
    private final ReentrantLock loopLock = new ReentrantLock();

    Logger logger = LoggerFactory.getLogger(WebSkClientManager.class);

    public WebSkClientManager(SocketLoopVo loop) {
        this.loop = loop;
        this.connTy = loop.getConnType();
        generateLoop();
    }

    @Override
    public void run() {
        init();
    }

    public void generateLoop() {
        this.loop.createChannelGroup();
        this.group = new NioEventLoopGroup(loop.getLoopThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_group"));
        this.workTh = new DefaultEventExecutorGroup(loop.getWkThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_work"));
        this.bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.SO_KEEPALIVE, true)
                .option(ChannelOption.RCVBUF_ALLOCATOR, new AdaptiveRecvByteBufAllocator(10240, 16384, 16384))
                .option(ChannelOption.TCP_NODELAY, true)
                .handler(new WeSkChannelInitializer(loop, workTh));
    }

    @Override
    public synchronized void startLoopGrp() {
        if (!this.group.isTerminated() && isRunning) {
            logger.info("startSocket fail :: LOOP_GRP:{} is already running", this.loop.getLoopGrp());
        } else {
            isRunning = true;
            generateLoop();
            this.group.submit(this);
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
        logger.info("sendMsg [no need]");
    }

    @Override
    public void sendMsg(String skId, SendDto sendDto) {
        logger.info("sendMsg [no need]");
    }

    private void init() {
        for (SocketVo socket : this.loop.getSocketDtoList()) {
            if ("Y".equals(socket.getUseYn())) {
                connect(socket);
            }
        }
    }

    public void connect(SocketVo socket) {

        Bootstrap boot = this.bootstrap.clone();
        boot.attr(ChannelKeys.SK_ID, socket.getSkId());
        boot.attr(ChannelKeys.LOOP_GRP, socket.getLoopGrp());
        boot.attr(ChannelKeys.TRAFFIC_MONITOR, socket.getTrafficMonitor());
        boot.attr(ChannelKeys.CH_COLOR, socket.getChannelColor());
        ChannelFuture future = boot.connect(socket.getSkIp(), socket.getSkPort());

        future.addListener((ChannelFutureListener) f -> {
            Channel ch = f.channel();
            if (f.isSuccess()) {
                logger.info("Connected: skId:{}  / {}:{}", socket.getSkId(), socket.getSkIp(), socket.getSkPort());

                ch.closeFuture().addListener(cf -> {
                    logger.info("Connection: closed:{}  / {}:{}", socket.getSkId(), socket.getSkIp(), socket.getSkPort());
                    if ("KEEP".equals(connTy) && !this.group.isTerminated()) {
                        ch.close();
                        scheduleReconnect(socket);
                    }
                });

            } else {
                logger.info("Failed to connect: : skId:{}  / {}:{}", socket.getSkId(), socket.getSkIp(), socket.getSkPort());
                if ("KEEP".equals(connTy) && !this.group.isTerminated()) {
                    ch.close();
                    scheduleReconnect(socket);
                }
            }
        });
    }

    protected void scheduleReconnect(SocketVo socket) {
        if (!isRunning || group.isShuttingDown()) return;
        try {
            group.next().schedule(() -> connect(socket), 7, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.warn("scheduleReconnect rejected (group shutting down): skId={}", socket.getSkId());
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