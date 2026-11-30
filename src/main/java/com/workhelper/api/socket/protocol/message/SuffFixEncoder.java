package com.workhelper.api.socket.protocol.message;

import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SuffFixEncoder extends MessageToByteEncoder<ByteBuf> {

    byte[] suffixBytes;

    Logger logger = LoggerFactory.getLogger(SuffFixEncoder.class);


    public SuffFixEncoder(SocketLoopVo loop) {
        if("STX_ETX".equals(loop.getDelimiter())){
            suffixBytes = new byte[]{0x03};
        }else if("LINE".equals(loop.getDelimiter())){
            suffixBytes = new byte[]{0x0D,0x0A};
        }else {
            byte del = SocketUtility.hexToByte(loop.getDelimiter());
            byte[] delimiter = new byte[1];
            delimiter[0] = del;
            suffixBytes = delimiter;
        }
    }

    @Override
    protected void encode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, ByteBuf out) throws Exception {
        try {
            out.writeBytes(byteBuf);
            out.writeBytes(this.suffixBytes);
        } catch (Exception e) {
            logger.error("encode suffix exception :: outBuf={}, e={}",out,e);
        }
    }
}
