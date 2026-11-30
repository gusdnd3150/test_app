package com.workhelper.api.socket.protocol.mitsubishi.conf;

import com.workhelper.api.socket.protocol.message.Decoder;
import com.workhelper.api.socket.protocol.message.Encoder;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

public class McAsciiPlcChannelInitializer extends ChannelInitializer<SocketChannel> {

    SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(McAsciiPlcChannelInitializer.class);

    public McAsciiPlcChannelInitializer(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) throws Exception {
        ChannelPipeline pipeline = socketChannel.pipeline();

        // MC 3E ASCII 모드: DataLen 필드가 ASCII hex 문자열이므로
        // LengthFieldBasedFrameDecoder 미사용.
        // McAsciiCodec.readPacketLength()가 "D000...XXXX..." 에서 DataLen 파싱 후 프레이밍 처리.
        pipeline.addLast(new IdleStateHandler(3, 0, 0, TimeUnit.SECONDS));
        pipeline.addLast("decoder", new Decoder(loop));
        pipeline.addLast("encoder", new Encoder(loop));
        pipeline.addLast(new McAsciiPlcHandler(loop));
    }
}