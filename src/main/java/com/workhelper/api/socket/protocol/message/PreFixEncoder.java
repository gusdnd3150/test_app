package com.workhelper.api.socket.protocol.message;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.protocol.message.codec.FreeCodec;
import com.workhelper.api.socket.protocol.message.codec.JsonCodec;
import com.workhelper.api.socket.protocol.message.codec.LenghCodec;
import com.workhelper.api.socket.protocol.message.codec.MessageIf;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;

public class PreFixEncoder extends MessageToByteEncoder<ByteBuf> {

    byte preDelimiter;

    Logger logger = LoggerFactory.getLogger(PreFixEncoder.class);


    public PreFixEncoder(SocketLoopVo loop) {
        if("STX_ETX".equals(loop.getDelimiter())){
            preDelimiter = 0x02;
        }else {
            preDelimiter = SocketUtility.hexToByte(loop.getDelimiter());
        }
    }

    @Override
    protected void encode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, ByteBuf out) throws Exception {
        try {
            out.writeByte(this.preDelimiter);
            out.writeBytes(byteBuf);
        } catch (Exception e) {
            logger.error("encode prefix exception :: outBuf={}",out);
        }
    }
}
