package com.workhelper.api.socket.protocol.http.server;

import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;

import java.util.concurrent.TimeUnit;

public class HttpServerChannelInitializer extends ChannelInitializer<SocketChannel> {

    final SocketLoopVo loop;

    private final DefaultEventExecutorGroup workTh;

    public HttpServerChannelInitializer(SocketLoopVo loop, DefaultEventExecutorGroup workTh) {
        this.loop = loop;
        this.workTh = workTh;
    }

    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        ChannelPipeline pipeline = ch.pipeline();

        pipeline.addLast(new HttpServerCodec());
        pipeline.addLast(new HttpObjectAggregator(loop.getMaxLeng()));

        pipeline.addLast(new HttpServerDecoder(loop));
        pipeline.addLast(new IdleStateHandler(0,0,30, TimeUnit.SECONDS));
        pipeline.addLast(new HttpServerHandler(loop));
        pipeline.addLast(workTh, "businessProcess", new BusinessHttpSvHandler(loop));
    }
}