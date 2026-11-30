package com.workhelper.api.socket.protocol.lsFenet;

import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.ProtocolIf;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.lsFenet.conf.PlcChannelInitializer;
import com.workhelper.api.socket.protocol.tcp.conf.SkChannelInitializer;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.concurrent.DefaultThreadFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class LsPlcClientManager implements Runnable, ProtocolIf {

    private final SocketLoopVo loop;
    private final String connTy;
    private EventLoopGroup group;
    private Bootstrap bootstrap;

    Logger logger = LoggerFactory.getLogger(LsPlcClientManager.class);

    public LsPlcClientManager(SocketLoopVo loop) {
        this.loop = loop;
        this.connTy = loop.getConnType();
        this.group = new NioEventLoopGroup(loop.getLoopThrCnt(), new DefaultThreadFactory(loop.getLoopGrp()));
        this.bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.SO_KEEPALIVE, true)
                .option(ChannelOption.RCVBUF_ALLOCATOR, new AdaptiveRecvByteBufAllocator(10240, 16384, 16384))
                .option(ChannelOption.TCP_NODELAY, true)
                .handler(new PlcChannelInitializer(loop));
    }


    @Override
    public void run() {
        init();
    }

    @Override
    public synchronized void startLoopGrp() {
        this.group.submit(this);
    }

    @Override
    public String stopLoopGrp() {
        try {
            this.loop.getChannelGroup().close();
            this.group.shutdownGracefully().sync();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }finally {
            this.group = new NioEventLoopGroup(loop.getLoopThrCnt(), new DefaultThreadFactory(loop.getLoopGrp()));
            this.bootstrap = new Bootstrap();
            bootstrap.group(group)
                    .channel(NioSocketChannel.class)
                    .option(ChannelOption.SO_KEEPALIVE, true)
                    .option(ChannelOption.RCVBUF_ALLOCATOR, new AdaptiveRecvByteBufAllocator(10240, 16384, 16384))
                    .option(ChannelOption.TCP_NODELAY, true)
                    .handler(new PlcChannelInitializer(loop));
        }
        logger.info("closeLoopGrp LOOP_GRP:{}", loop.getLoopGrp());
        return "STOPPED";
    }

    @Override
    public void sendMsg(SendDto sendDto) {

    }

    @Override
    public void sendMsg(String skId, SendDto sendDto) {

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
            if (f.isSuccess()) {
                Channel ch = f.channel(); // 채널 로컬로 관리
                logger.info("Connected: skId:{}  / {}:{}", socket.getSkId(), socket.getSkIp(), socket.getSkPort());

                ch.closeFuture().addListener(cf -> {
                    logger.info("Connection: closed:{}  / {}:{}", socket.getSkId(), socket.getSkIp(), socket.getSkPort());
                    scheduleReconnect(socket);
                });
            } else {
                logger.info("Failed to connect: : skId:{}  / {}:{}", socket.getSkId(), socket.getSkIp(), socket.getSkPort());
                scheduleReconnect(socket);
            }
        });
    }

    protected void scheduleReconnect(SocketVo socket) {
        this.group.next().schedule(() -> connect(socket), 3, TimeUnit.SECONDS);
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
