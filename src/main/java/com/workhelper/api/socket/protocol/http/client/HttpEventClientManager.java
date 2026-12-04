package com.workhelper.api.socket.protocol.http.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.ProtocolIf;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.pool.ChannelPoolHandler;
import io.netty.channel.pool.FixedChannelPool;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.*;
import io.netty.handler.codec.http.multipart.HttpPostRequestEncoder;
import io.netty.handler.codec.http.multipart.MemoryFileUpload;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import io.netty.util.concurrent.EventExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;

public class HttpEventClientManager implements ProtocolIf {

    // SendDto.data 예약 키
    private static final String FILE_KEY_PREFIX = "FILE:";         // "FILE:필드명" → Map{filename,contentType,bytes}
    private final SocketLoopVo loop;
    private EventLoopGroup group;
    private DefaultEventExecutorGroup workTh;
    private Bootstrap bootstrap;
    private boolean isRunning = false;
    private final ReentrantLock loopLock = new ReentrantLock();
    private final int maxPoolCnt;

    Logger logger = LoggerFactory.getLogger(HttpEventClientManager.class);

    public HttpEventClientManager(SocketLoopVo loop) {
        this.loop = loop;
        this.maxPoolCnt = 20;
    }

    public void generateLoop() {
        this.group = new NioEventLoopGroup(loop.getLoopThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_group"));
        this.workTh = new DefaultEventExecutorGroup(loop.getWkThrCnt(), new DefaultThreadFactory(loop.getLoopGrp() + "_work"));
        this.bootstrap = new Bootstrap();
        bootstrap.group(group)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.SO_KEEPALIVE, true)
                .option(ChannelOption.SO_TIMEOUT, 1000) // 타임아웃
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 1000) // 타임아웃
                .option(ChannelOption.TCP_NODELAY, true);
        for (SocketVo socketVo : loop.getSocketDtoList()) {
            if ("Y".equals(socketVo.getUseYn())){
                logger.info("sendHttpRequest pool create :: LOOP_GRP:{} SK_ID:{}",loop.getLoopGrp(),socketVo);
                SocketMain.httpPoolMap.put(socketVo.getSkId(), createPool(socketVo));
            }
        }
    }

    @Override
    public synchronized void startLoopGrp() {
        isRunning= true;
        generateLoop();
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
            group.shutdownGracefully().addListener(future -> {
                if (future.isSuccess()) isRunning = false;
            });
            workTh.shutdownGracefully();

            for (SocketVo socketVo : this.loop.getSocketDtoList()) {
                FixedChannelPool pool = SocketMain.httpPoolMap.get(socketVo.getSkId());
                if(null != pool){
                    pool.close();
                    SocketMain.httpPoolMap.remove(socketVo.getSkId());
                }
            }
        } catch (Exception e) {
            logger.error("stopLoopGrp exception LOOP_GRP:{}", loop.getLoopGrp(), e);
            return "ERROR";
        } finally {
            loopLock.unlock();
        }

        return "STOPPING";
    }

     private FixedChannelPool createPool(SocketVo socket) {
        Bootstrap boot = this.bootstrap.clone();
        boot.remoteAddress(socket.getSkIp(), socket.getSkPort());
        boot.attr(ChannelKeys.SK_ID, socket.getSkId());
        boot.attr(ChannelKeys.LOOP_GRP, socket.getLoopGrp());  
        boot.attr(ChannelKeys.CH_COLOR, socket.getChannelColor());
        boot.attr(ChannelKeys.TRAFFIC_MONITOR, "N");
        return new FixedChannelPool(
                boot,
                new ChannelPoolHandler() {
                    @Override
                    public void channelCreated(Channel channel) {
                        ChannelPipeline pipeline = channel.pipeline();
                        // [IN] 바운드
                        pipeline.addLast(new HttpClientCodec());
                        pipeline.addLast(new HttpObjectAggregator(loop.getMaxLeng()));
                        pipeline.addLast(new IdleStateHandler(3, 0, 0, TimeUnit.SECONDS));

                        pipeline.addLast("decoder",new HttpClientDecoder(loop));
                        pipeline.addLast(new HttpClientHandler(loop));
                        pipeline.addLast(workTh, "businessProcess", new ClientBusinessHandler(loop));

                        // [OUT] 바운드
                        pipeline.addLast("encoder",new HttpClientEncoder(loop));
                        if("Y".equals(loop.getLogYn())){
                            SocketUtility.logConnChannel(loop.getLoopGrp(),channel.attr(ChannelKeys.SK_ID).get(),"CREATE",channel);
                        }
                    }

                    @Override
                    public void channelAcquired(Channel channel) {
                        if("Y".equals(loop.getLogYn())){
                            SocketUtility.logConnChannel(loop.getLoopGrp(),channel.attr(ChannelKeys.SK_ID).get(),"GET_CH",channel);
                        }
                    }

                    @Override
                    public void channelReleased(Channel channel) {
                        if("Y".equals(loop.getLogYn())){
                            SocketUtility.logConnChannel(loop.getLoopGrp(),channel.attr(ChannelKeys.SK_ID).get(),"RELEASE",channel);
                        }
                    }
                },
                maxPoolCnt
        );
    }

    @Override
    public void sendMsg(SendDto sendDto) {
        sendHttpRequest(null, sendDto);
    }

    @Override
    public void sendMsg(String skId, SendDto sendDto) {
        sendHttpRequest(skId, sendDto);
    }

    public void sendHttpRequest(String skId, SendDto send) {

        if (this.group.isShutdown() || this.group.isTerminated()) {
            logger.info("sendHttpRequest fail :: LOOP_GRP:{} is not running", this.loop.getLoopGrp());
            return;
        }

        for (SocketVo socket : this.loop.getSocketDtoList()) {
            // 사용 여부 체크
            if (!"Y".equals(socket.getUseYn())) {
                continue;
            }
            if (skId != null) {
                if (skId.equals(socket.getSkId())) {
                    sendRequest(socket.getSkId(), send);
                    break;
                }
                continue;
            }
            // skId가 없으면 전체 실행
            sendRequest(socket.getSkId(), send);
        }
    }

    public void sendRequest(String skId, SendDto sendDto) {
        FixedChannelPool pool = SocketMain.httpPoolMap.get(skId);
        if (pool == null) {
            logger.warn(" {} HTTP POOL not found", skId);
            return;
        }
        pool.acquire().addListener(future -> {
            if (!future.isSuccess()) {
                logger.error("HTTP channel acquire fail :: skId={}, exception:{}",skId,future.cause());
                return;
            }
            Channel channel = (Channel) future.getNow();
            HttpPoolLease lease = HttpPoolLease.acquired(channel, pool);
            // The channel may have closed before the acquire listener ran.
            if (!channel.isActive()) {
                lease.closeAndRelease();
                return;
            }
            try {
                channel.writeAndFlush(sendDto).addListener(writeFuture -> {
                    if (!writeFuture.isSuccess()) {
                        logger.error("HTTP request write fail :: skId={} channel={} exception={}", skId, channel.id(), writeFuture.cause());
                        lease.closeAndRelease();
                    }
                });
            } catch (Exception e) {
                logger.error("HTTP request send exception :: skId={} channel={}, exception:{}",skId,channel,e);
                lease.closeAndRelease();
            }
        });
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
