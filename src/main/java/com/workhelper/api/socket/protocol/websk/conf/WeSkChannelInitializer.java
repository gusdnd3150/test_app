package com.workhelper.api.socket.protocol.websk.conf;

import com.workhelper.api.socket.protocol.common.BusinessHandler;
import com.workhelper.api.socket.protocol.message.WebSkDecoder;
import com.workhelper.api.socket.protocol.message.WebSkEncoder;
import com.workhelper.api.socket.vo.SocketEventVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.stream.ChunkedWriteHandler;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

public class WeSkChannelInitializer extends ChannelInitializer<SocketChannel> {

    String delimiter;
    String header;
    int maxLen;
    int minLen;
    int wkThrCnt;
    final SocketLoopVo loop;

    Logger logger = LoggerFactory.getLogger(WeSkChannelInitializer.class);

    private final DefaultEventExecutorGroup workTh;

    public WeSkChannelInitializer(SocketLoopVo loop, DefaultEventExecutorGroup workTh) {
        this.delimiter = loop.getDelimiter();
        this.header = loop.getHdId();
        this.minLen = loop.getMinLeng();
        this.maxLen = loop.getMaxLeng();
        this.wkThrCnt = loop.getWkThrCnt();
        this.loop = loop;
        this.workTh = workTh;
    }



    @Override
    protected void initChannel(SocketChannel socketChannel) throws Exception {
        // 파이프라인 가져오기
        ChannelPipeline pipeline = socketChannel.pipeline();

        pipeline.addLast(new HttpServerCodec());
        pipeline.addLast(new HttpObjectAggregator(65536)); // FullHttpRequest 지원
        pipeline.addLast(new ChunkedWriteHandler());
        // websocket path "/ws" — 클라이언트는 ws://host:port/ws 로 연결
        pipeline.addLast(new WebSocketServerProtocolHandler(loop.getWebskPath()));
        // 실제 메시지 처리 핸들러
        pipeline.addLast("decoder", new WebSkDecoder(loop));
        SocketEventVo idle = loop.getEvent("IDLE_READ");
        if(idle != null){
            pipeline.addLast(new IdleStateHandler(idle.getSec(),0,0, TimeUnit.SECONDS));
        }
        pipeline.addLast(new WebSocketHelper(loop));
        pipeline.addLast(workTh, new BusinessHandler(loop));

        //[아웃] 바운드
        pipeline.addLast("encoder", new WebSkEncoder(loop));

    }

}
