package com.workhelper.api.socket.protocol.message.codec;

import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import io.netty.buffer.ByteBuf;

public interface MessageIf {

    public ReciveDto messageDecode(byte[] byteBuf) throws Exception;
    public SendDto messageEncode(SendDto byteBuf) throws Exception;
    public int readPacketLength(ByteBuf byteBuf) throws Exception;
}
