package com.workhelper.api.socket.protocol.message.codec;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.message.codec.mcMsg.McPacket;
import com.workhelper.api.socket.protocol.message.codec.mcMsg.McResponseDto;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import io.netty.buffer.ByteBuf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public class McCodec implements MessageIf {

    final SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(McCodec.class);

    public McCodec(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    public ReciveDto messageDecode(byte[] totalBytes) throws Exception {
        SMap<String, Object> dataMap = new SMap<>();
        McResponseDto res = (McResponseDto) McPacket.getResponseData(totalBytes);
        if (res == null) {
            logger.error("messageDecode: 알 수 없는 MC 응답 :: bytes={}", new String(totalBytes));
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
        // PLC 요청 패킷은 McPlcHandler에서 McPacket.readReqFrame / writeReqFrame으로 직접 생성.
        return send;
    }

    @Override
    public int readPacketLength(ByteBuf byteBuf) throws Exception {
        // MC 3E 응답 헤더: 9바이트 고정
        // offset 7~8 (LE) = DataLen (EndCode 2 + 데이터 N 포함 길이)
        // 전체 패킷 길이 = 9 + DataLen
        if (byteBuf.readableBytes() < 9) return 0;
        int base    = byteBuf.readerIndex();
        int dataLen = (byteBuf.getByte(base + 7) & 0xFF)
                    | ((byteBuf.getByte(base + 8) & 0xFF) << 8);
        return 9 + dataLen;
    }
}