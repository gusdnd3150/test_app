package com.workhelper.api.socket.protocol.websk;

import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.ProtocolIf;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.websk.conf.WeSkChannelInitializer;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.AdaptiveRecvByteBufAllocator;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class WebSkServerManager implements Runnable, ProtocolIf {

    private final SocketLoopVo loop;
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private DefaultEventExecutorGroup workTh;
    private boolean isRunning = false;
    private final ReentrantLock stopLock = new ReentrantLock();

    Logger logger = LoggerFactory.getLogger(WebSkServerManager.class);

    public WebSkServerManager(SocketLoopVo loop) {
        this.loop = loop;
        generateLoop();
    }

    @Override
    public void run() {
        try {
            startServers();
        } catch (Exception e) {
            logger.error("WebSkServerManager run error", e);
        }
    }

    public void generateLoop() {
        this.loop.createChannelGroup();
        this.bossGroup = new NioEventLoopGroup(1, new DefaultThreadFactory(loop.getLoopGrp() + "_boss"));
        this.workerGroup = new NioEventLoopGroup(loop.getLoopThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_group"));
        this.workTh = new DefaultEventExecutorGroup(loop.getWkThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_work"));
    }

    @Override
    public synchronized void startLoopGrp() {
        if (isRunning) {
            logger.info("WebSkServerManager startLoopGrp LOOP_GRP:{} is already running", this.loop.getLoopGrp());
            return;
        }
        this.isRunning = true;
        generateLoop();
        workerGroup.submit(this);
    }

    @Override
    public String stopLoopGrp() {
        if (bossGroup.isShuttingDown() || workerGroup.isShuttingDown()) {
            if (bossGroup.isTerminated() && workerGroup.isTerminated()) {
                return "STOPPED";
            }
            return "STOPPING";
        }

        if (!stopLock.tryLock()) {
            return "STOPPING";
        }

        try {
            CompletableFuture.runAsync(() -> {
                try {
                    loop.getChannelGroup().close().sync();
                    bossGroup.shutdownGracefully().sync();
                    workerGroup.shutdownGracefully().sync();
                    workTh.shutdownGracefully().sync();
                    isRunning = false;
                    logger.info("Server closeLoopGrp LOOP_GRP:{}", loop.getLoopGrp());
                } catch (InterruptedException e) {
                    //Thread.currentThread().interrupt();
                    logger.error("stopLoopGrp exception ::{}", e);
                }
            });
            return "STOPPING";
        } finally {
            stopLock.unlock();
        }
    }

    @Override
    public void sendMsg(SendDto sendDto) {
        logger.info("sendMsg [no need]");
    }

    @Override
    public void sendMsg(String skId, SendDto sendDto) {
        logger.info("sendMsg [no need]");
    }

    private void startServers() throws Exception {
        synchronized (loop.getSocketDtoList()) {
            for (SocketVo socket : loop.getSocketDtoList()) {
                if ("Y".equals(socket.getUseYn())) {
                    startServer(socket);
                }
            }
        }
    }

    private void startServer(SocketVo socket) throws Exception {
        try {
            ServerBootstrap boot = new ServerBootstrap();
            boot.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.RCVBUF_ALLOCATOR, new AdaptiveRecvByteBufAllocator(10240, 16384, 16384))
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childHandler(new WeSkChannelInitializer(loop, workTh));
            boot.childAttr(ChannelKeys.SK_ID, socket.getSkId());
            boot.childAttr(ChannelKeys.LOOP_GRP, socket.getLoopGrp());
            boot.childAttr(ChannelKeys.TRAFFIC_MONITOR, socket.getTrafficMonitor());
            boot.childAttr(ChannelKeys.CH_COLOR, socket.getChannelColor());
            boot.bind(socket.getSkPort()).addListener(future -> {
                if (!future.isSuccess()) {
                    logger.info("WEB_SOCKET SERVER START FAIL: LOOP_GRP:{} PORT:{}, exception:{}", loop.getLoopGrp(), socket.getSkPort(), future.cause());
                    scheduleReconnect(socket);
                } else {
                    logger.info("WEB_SOCKET SERVER STARTED: LOOP_GRP:{} PORT:{}", loop.getLoopGrp(), socket.getSkPort());
                }
            });
        } catch (Exception e) {
            logger.error("startServer exception :: skPort={} {}", socket.getSkPort(), e);
        }
    }

    protected void scheduleReconnect(SocketVo socket) {
        if (!isRunning && (bossGroup.isShuttingDown() || workerGroup.isShuttingDown())) return;
        try {
            workerGroup.next().schedule(() -> {
                try {
                    startServer(socket);
                } catch (Exception e) {
                    logger.warn("scheduleReconnect exception : skId={}", socket.getSkId());
                }
            }, 7, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.warn("scheduleReconnect rejected : skId={}", socket.getSkId());
        }
    }

    @Override
    public List<EventLoopGroup> getEventLoopGroup() {
        return Arrays.asList(this.bossGroup, this.workerGroup);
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