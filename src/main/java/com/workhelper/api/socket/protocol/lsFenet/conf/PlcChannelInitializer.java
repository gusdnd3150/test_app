package com.workhelper.api.socket.protocol.lsFenet.conf;

import com.workhelper.api.socket.protocol.message.Decoder;
import com.workhelper.api.socket.protocol.message.Encoder;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.timeout.IdleStateHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteOrder;
import java.util.concurrent.TimeUnit;

public class PlcChannelInitializer extends ChannelInitializer<SocketChannel> {

    String delimiter;
    int maxLen;
    int minLen;
    SocketLoopVo loop;

    Logger logger = LoggerFactory.getLogger(PlcChannelInitializer.class);

    public PlcChannelInitializer(SocketLoopVo loop) {
        this.delimiter = loop.getDelimiter();
        this.minLen    = loop.getMinLeng();
        this.maxLen    = loop.getMaxLeng();
        this.loop      = loop;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) throws Exception {
        ChannelPipeline pipeline = socketChannel.pipeline();
        // XGT 프로토콜: 헤더 offset 16~17 (Little-Endian) = bodyLength
        // frameLength = bodyLength + lengthAdjustment(2) + lengthFieldEndOffset(18) = bodyLength + 20
        pipeline.addLast(new LengthFieldBasedFrameDecoder(
                ByteOrder.LITTLE_ENDIAN, maxLen, 16, 2, 2, 0, true));
        pipeline.addLast(new IdleStateHandler(3, 0, 0, TimeUnit.SECONDS));
        pipeline.addLast("decoder", new Decoder(loop));
        pipeline.addLast("encoder", new Encoder(loop));
        pipeline.addLast(new PlcHandler(loop));
    }
}