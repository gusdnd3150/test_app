package com.workhelper.api.socket.protocol.message.codec;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.message.codec.lsMsg.LsResponseDto;
import com.workhelper.api.socket.protocol.message.codec.lsMsg.LsXgtPacket;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import io.netty.buffer.ByteBuf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public class LsXgtCodec implements MessageIf {

    final SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(LsXgtCodec.class);

    public LsXgtCodec(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    public ReciveDto messageDecode(byte[] totalbytes) throws Exception {
        SMap<String, Object> dataMap = new SMap<>();
        LsResponseDto lsRes = (LsResponseDto) LsXgtPacket.getResponseData(totalbytes);
        if (lsRes == null) {
            logger.error("messageDecode: 알 수 없는 커맨드 코드 :: bytes={}", new String(totalbytes));
            return new LsResponseDto((short) 0, -1);
        }
        if (lsRes.isSuccess()) {
            try {
                SocketMsgBodyVo bodyInfo = SocketUtility.getMessageInfo(lsRes);
                if (bodyInfo != null) {
                    SocketUtility.convertBody(bodyInfo.getMsgBodyList(), lsRes.getTotalBytes(), dataMap);
                }
            } catch (Exception e) {
                logger.error("messageDecode body 파싱 오류 :: bytes={}", new String(totalbytes), e);
            }
        }
        lsRes.setData(dataMap);
        return lsRes;
    }

    @Override
    public SendDto messageEncode(SendDto send) throws Exception {
        // PLC 요청 패킷은 PlcHandler에서 LsXgtPacket.readReqFrame / writeReqFrame으로 직접 생성.
        // Encoder.encode()는 totalBytes가 세팅된 SendDto를 raw write하므로 이 메서드는 호출되지 않음.
        return send;
    }

    @Override
    public int readPacketLength(ByteBuf byteBuf) throws Exception {
        // XGT 응답 헤더: 20 bytes 고정
        // offset 16~17 (Little-Endian) = bodyLength (헤더 이후 페이로드 길이)
        // 전체 패킷 길이 = 20 (헤더) + bodyLength
        if (byteBuf.readableBytes() < 20) return 0;
        int base = byteBuf.readerIndex();
        int bodyLen = (byteBuf.getByte(base + 16) & 0xFF)
                    | ((byteBuf.getByte(base + 17) & 0xFF) << 8);
        return 20 + bodyLen;
    }
}