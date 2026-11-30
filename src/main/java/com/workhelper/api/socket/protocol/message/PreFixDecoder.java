package com.workhelper.api.socket.protocol.message;

import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.MessageToByteEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;

// 딜리미터 구분이 확실한 경우에만 사용가능한 디코더
public class PreFixDecoder extends ByteToMessageDecoder {

    byte[] prefixBytes;
    int minLeng;
    Logger logger = LoggerFactory.getLogger(PreFixDecoder.class);


    public PreFixDecoder(SocketLoopVo loop) {
        this.minLeng = loop.getMinLeng();
        if ("STX_ETX".equals(loop.getDelimiter())) {
            prefixBytes = new byte[]{0x02};
        } else {
            byte del = SocketUtility.hexToByte(loop.getDelimiter());
            byte[] delimiter = new byte[1];
            delimiter[0] = del;
            prefixBytes = delimiter;
        }
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf byteBuf, List<Object> list) throws Exception {
        byte[] temp;
        try {
            if (this.minLeng > byteBuf.readableBytes()) {
                return;
            }
            temp = new byte[prefixBytes.length];
            byteBuf.readBytes(temp);
            if (!Arrays.equals(temp, prefixBytes)) {
                throw new Exception(SocketUtility.formatMessage("{0} prefix is invalid",ctx.channel())
                );
            }
            list.add(byteBuf.readRetainedSlice(byteBuf.readableBytes()));
        } catch (Exception e) {
            byte[] total = new byte[byteBuf.readableBytes()];
            byteBuf.readBytes(total);
            ctx.channel().close();
            logger.error("decode prefix exception :: totalbyte:{}, {}",new String(total), e);
        }
    }
}
