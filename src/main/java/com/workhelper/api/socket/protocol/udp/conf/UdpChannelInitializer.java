package com.workhelper.api.socket.protocol.udp.conf;

import com.workhelper.api.socket.protocol.message.*;
import com.workhelper.api.socket.protocol.common.BusinessHandler;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UdpChannelInitializer extends ChannelInitializer<NioDatagramChannel> {

    final SocketLoopVo loop;

    Logger logger = LoggerFactory.getLogger(UdpChannelInitializer.class);

    private final DefaultEventExecutorGroup workTh;

    public UdpChannelInitializer(SocketLoopVo loop, DefaultEventExecutorGroup workTh) {
        this.loop = loop;
        this.workTh = workTh;
    }

    @Override
    protected void initChannel(NioDatagramChannel ch) throws Exception {
        ChannelPipeline pipeline = ch.pipeline();
        String strDelimiter = loop.getDelimiter();

        // [IN] 바운드 설정 : UDP는 패킷 단위로 완전한 프레임이므로 별도의 딜리미터 구분 필요X
        if("STX_ETX".equals(strDelimiter)){
            pipeline.addLast(new PreFixDecoder(loop));
        }
        pipeline.addLast("decoder", new UdpDecoder(loop));
        pipeline.addLast(new UdpHandler(loop));
        pipeline.addLast(workTh, "businessProcess", new BusinessHandler(loop));
        
        // [OUT] 바운드 설정
        if("STX_ETX".equals(strDelimiter)){
            pipeline.addLast(new SuffFixEncoder(loop));
            pipeline.addLast(new PreFixEncoder(loop));
        }else if(strDelimiter != null &&  strDelimiter.startsWith("0x") || "LINE".equals(strDelimiter)){
            pipeline.addLast(new SuffFixEncoder(loop));
        }
        pipeline.addLast("encoder", new Encoder(loop));
    }
}