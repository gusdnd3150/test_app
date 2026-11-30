package com.workhelper.api.socket.protocol.mitsubishi.conf;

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

public class McPlcChannelInitializer extends ChannelInitializer<SocketChannel> {

    SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(McPlcChannelInitializer.class);

    public McPlcChannelInitializer(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) throws Exception {
        ChannelPipeline pipeline = socketChannel.pipeline();

        // MC 3E 응답 프레임: 헤더 9바이트 고정
        // offset 7~8 (Little-Endian) = DataLen (EndCode 포함 이후 길이)
        // 전체 프레임 = 9(헤더) + DataLen
        // LengthFieldBasedFrameDecoder: offset=7, length=2, adjustment=0, strip=0
        pipeline.addLast(new LengthFieldBasedFrameDecoder(
                ByteOrder.LITTLE_ENDIAN, loop.getMaxLeng(), 7, 2, 0, 0, true));
        pipeline.addLast(new IdleStateHandler(3, 0, 0, TimeUnit.SECONDS));
        pipeline.addLast("decoder", new Decoder(loop));
        pipeline.addLast("encoder", new Encoder(loop));
        pipeline.addLast(new McPlcHandler(loop));
    }
}