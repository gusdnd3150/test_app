package com.workhelper.api.socket.protocol.tcp.conf;

import com.workhelper.api.socket.protocol.common.BusinessHandler;
import com.workhelper.api.socket.protocol.message.*;
import com.workhelper.api.socket.vo.SocketEventVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.DelimiterBasedFrameDecoder;
import io.netty.handler.codec.FixedLengthFrameDecoder;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.codec.LineBasedFrameDecoder;
import io.netty.handler.codec.json.JsonObjectDecoder;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.TimeUnit;

public class SkChannelInitializer  extends ChannelInitializer<SocketChannel> {

    String delimiter;
    String header;
    int maxLen;
    int minLen;
    final SocketLoopVo loop;
    private final DefaultEventExecutorGroup workTh;

    Logger logger = LoggerFactory.getLogger(SkChannelInitializer.class);

    public SkChannelInitializer(SocketLoopVo loop, DefaultEventExecutorGroup workTh) {
        this.delimiter = loop.getDelimiter();
        this.header = loop.getHdId();
        this.minLen = loop.getMinLeng();
        this.maxLen = loop.getMaxLeng();
        this.loop = loop;
        this.workTh = workTh;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) throws Exception {
        try {
            // 파이프라인 가져오기
            ChannelPipeline pipeline = socketChannel.pipeline();

            String strDelimiter = this.delimiter;
            // [IN] bound

            logger.info("initChannel :: loopGrp={}, delimiter={}", this.loop.getLoopGrp(), strDelimiter);
            if("LINE".equals(strDelimiter)){
                 pipeline.addLast(new LineBasedFrameDecoder(maxLen));
            }else if("STX_ETX".equals(strDelimiter)){ // STX(0x02), 0x03 ETX(0x03)
                pipeline.addLast(new DelimiterBasedFrameDecoder(maxLen,Unpooled.wrappedBuffer(new byte[]{0x03})));
                pipeline.addLast(new PreFixDecoder(loop));
            }else if("FIXED_LEN".equals(strDelimiter)){ // 고정길이 패킷 (딜리미터x)
                pipeline.addLast(new FixedLengthFrameDecoder(maxLen));
            }else if("JSON".equals(strDelimiter)){ // JSON
                pipeline.addLast(new JsonObjectDecoder()); // TCP 한해 자동 딜리미터처리 (udp 는 패킷 단위로 오기때문에 필요없음)
            }else{
                if(strDelimiter != null &&  !strDelimiter.isEmpty() && strDelimiter.startsWith("0x")){
                    byte del = (byte) Integer.parseInt(strDelimiter.substring(2), 16);
                    pipeline.addLast(new DelimiterBasedFrameDecoder(maxLen,Unpooled.wrappedBuffer(new byte[]{del})));
                }
            }
            pipeline.addLast("decoder", new Decoder(loop));
            SocketEventVo idle = loop.getEvent("IDLE_READ");
            if(idle != null){
                logger.info("initChannel :: loopGrp={}, idle {} sec init", loop.getLoopGrp(),idle.getSec());
                pipeline.addLast(new IdleStateHandler(idle.getSec(),0,0, TimeUnit.SECONDS));
            }
            pipeline.addLast(new TcpHandler(loop));
            pipeline.addLast(workTh, "businessProccess", new BusinessHandler(loop));

            // [OUT] bound
            if("STX_ETX".equals(strDelimiter)){
                pipeline.addLast(new SuffFixEncoder(loop));
                pipeline.addLast(new PreFixEncoder(loop));
            }else if(strDelimiter != null &&  strDelimiter.startsWith("0x") || "LINE".equals(strDelimiter)){
                pipeline.addLast(new SuffFixEncoder(loop));
            }
            pipeline.addLast("encoder", new Encoder(loop));
        } catch (Exception e) {
            logger.error("initChannel exception :: {}",e);
            throw new RuntimeException(e);
        }
    }
}
