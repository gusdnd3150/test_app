package com.workhelper.api.socket.protocol.message.codec;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.message.codec.mcMsg.McAsciiPacket;
import com.workhelper.api.socket.protocol.message.codec.mcMsg.McResponseDto;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import io.netty.buffer.ByteBuf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public class McAsciiCodec implements MessageIf {

    final SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(McAsciiCodec.class);

    public McAsciiCodec(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    public ReciveDto messageDecode(byte[] totalBytes) throws Exception {
        SMap<String, Object> dataMap = new SMap<>();
        McResponseDto res = (McResponseDto) McAsciiPacket.getResponseData(totalBytes);
        if (res == null) {
            logger.error("messageDecode: 알 수 없는 MC ASCII 응답 :: bytes={}", new String(totalBytes));
            return new McResponseDto(-1);
        }
        if (res.isSuccess()) {
            try {
                SocketMsgBodyVo bodyInfo = SocketUtility.getMessageInfo(res);
                if (bodyInfo != null) {
                    SocketUtility.convertBody(bodyInfo.getMsgBodyList(), res.getTotalBytes(), dataMap);
                }
            } catch (Exception e) {
                logger.error("messageDecode body 파싱 오류 :: bytes={}", new String(totalBytes), e);
            }
        }
        res.setData(dataMap);
        return res;
    }

    @Override
    public SendDto messageEncode(SendDto send) throws Exception {
        // PLC 요청 패킷은 McAsciiPlcHandler에서 McAsciiPacket으로 직접 생성.
        return send;
    }

    @Override
    public int readPacketLength(ByteBuf byteBuf) throws Exception {
        // MC 3E ASCII 응답 헤더: 18 bytes 고정
        // [Subheader 4][Network 2][PC 2][IO 4][Station 2][DataLen 4]
        // offset 14~17 = DataLen (ASCII hex 4자리)
        // 전체 패킷 길이 = 18 + DataLen
        if (byteBuf.readableBytes() < 18) return 0;
        int base = byteBuf.readerIndex();
        byte[] lenBytes = new byte[4];
        for (int i = 0; i < 4; i++) {
            lenBytes[i] = byteBuf.getByte(base + 14 + i);
        }
        int dataLen = Integer.parseInt(new String(lenBytes), 16);
        return 18 + dataLen;
    }
}