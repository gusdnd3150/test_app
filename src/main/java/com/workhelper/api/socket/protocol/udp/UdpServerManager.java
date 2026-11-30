package com.workhelper.api.socket.protocol.udp;

import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.ProtocolIf;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.udp.conf.UdpChannelInitializer;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class UdpServerManager implements Runnable, ProtocolIf {

    private final SocketLoopVo loop;
    private EventLoopGroup group;
    private DefaultEventExecutorGroup workTh;
    private boolean isRunning = false;
    private final ReentrantLock stopLock = new ReentrantLock();

    Logger logger = LoggerFactory.getLogger(UdpServerManager.class);

    public UdpServerManager(SocketLoopVo loop) {
        this.loop = loop;
        generateLoop();
    }

    @Override
    public void run() {
        try {
            startServers();
        } catch (Exception e) {
            logger.error("UdpServerManager run error", e);
        }
    }

    public void generateLoop() {
        this.loop.createChannelGroup();
        this.group = new NioEventLoopGroup(loop.getLoopThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_group"));
        this.workTh = new DefaultEventExecutorGroup(loop.getWkThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_work"));
    }

    @Override
    public synchronized void startLoopGrp() {
        if (isRunning) {
            logger.info("UdpServerManager startLoopGrp LOOP_GRP:{} is already running", this.loop.getLoopGrp());
            return;
        }
        this.isRunning = true;
        generateLoop();
        group.submit(this);
    }

    @Override
    public String stopLoopGrp() {
        if (group.isShuttingDown()) {
            return group.isTerminated() ? "STOPPED" : "STOPPING";
        }

        if (!stopLock.tryLock()) {
            return "STOPPING";
        }

        try {
            CompletableFuture.runAsync(() -> {
                try {
                    loop.getChannelGroup().close().sync();
                    workTh.shutdownGracefully().sync();
                    group.shutdownGracefully().sync();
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
        logger.info("sendMsg [UDP server no-op] :: LOOP_GRP={}", loop.getLoopGrp());
    }

    @Override
    public void sendMsg(String skId, SendDto sendDto) {
        logger.info("sendMsg [UDP server no-op] :: LOOP_GRP={} skId={}", loop.getLoopGrp(), skId);
    }

    private void startServers() {
        synchronized (loop.getSocketDtoList()) {
            for (SocketVo socket : loop.getSocketDtoList()) {
                if ("Y".equals(socket.getUseYn())) {
                    startServer(socket);
                }
            }
        }
    }

    private void startServer(SocketVo socket) {
        try {
            Bootstrap boot = new Bootstrap();
            boot.group(group)
                    .channel(NioDatagramChannel.class)
                    .option(ChannelOption.SO_BROADCAST, false)
                    .option(ChannelOption.SO_RCVBUF, 16384)
                    .attr(ChannelKeys.SK_ID, socket.getSkId())
                    .attr(ChannelKeys.LOOP_GRP, socket.getLoopGrp())
                    .attr(ChannelKeys.TRAFFIC_MONITOR, socket.getTrafficMonitor())
                    .attr(ChannelKeys.CH_COLOR, socket.getChannelColor())
                    .handler(new UdpChannelInitializer(loop, workTh));

            boot.bind(socket.getSkPort()).addListener(future -> {
                if (future.isSuccess()) {
                    logger.info("UDP SERVER STARTED: LOOP_GRP:{} skId:{} PORT:{}", loop.getLoopGrp(), socket.getSkId(), socket.getSkPort());
                } else {
                    logger.error("UDP SERVER BIND FAILED: LOOP_GRP:{} skId:{} PORT:{}", loop.getLoopGrp(), socket.getSkId(), socket.getSkPort());
                    scheduleReconnect(socket);
                }
            });
        } catch (Exception e) {
            logger.error("startServer exception :: skPort={} {}", socket.getSkPort(), e);
        }
    }

    protected void scheduleReconnect(SocketVo socket) {
        if (!isRunning && group.isShuttingDown()) return;
        try {
            group.next().schedule(() -> startServer(socket), 7, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.warn("scheduleReconnect rejected : skId={}", socket.getSkId());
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