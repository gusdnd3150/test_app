package com.workhelper.api.socket.protocol.message.codec;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.vo.SocketHdVo;
import com.workhelper.api.socket.vo.SocketInVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;

public class LenghCodec implements MessageIf {

    final SocketLoopVo loop;
    String delimiter;
    int headerLength;
    int lenOffset;
    int len;
    String lenType;
    Logger logger = LoggerFactory.getLogger(LenghCodec.class);

    public LenghCodec(SocketLoopVo loop){
        this.loop = loop;
        this.delimiter = loop.getDelimiter();
        this.headerLength = loop.getHeaderList().stream().mapToInt(value -> value.getDtLen()).sum();
        List<SocketHdVo> header = loop.getHeaderList();
        // header 길이부분 offset 확인
        int offset = 0;
        for (SocketHdVo hd : header) {
            if ("Y".equals(hd.getMsgLenRelYn())) {
                this.lenOffset = offset;   // 길이 필드 시작 위치
                this.len = hd.getDtLen(); // 길이 필드 자체의 바이트 수
                this.lenType = hd.getDtType();
                break;
            }
            offset += hd.getDtLen();
        }
    }

    @Override
    public ReciveDto messageDecode(byte[] totalbytes) throws Exception {
        ReciveDto reciveData = new ReciveDto();
        reciveData.setTotalBytes(totalbytes);
        reciveData.setMsgLength(totalbytes.length);
        SMap<String,Object> dataMap = new SMap<>();
        SocketMsgBodyVo bodyInfo = null;
        ByteBuf buf = Unpooled.wrappedBuffer(totalbytes); // fix 해서 사용할 경우 문제 없음
        try {

            SocketUtility.convertHeader(this.loop.getHeaderList(),buf,reciveData,dataMap);
            bodyInfo = SocketUtility.getMessageInfo(reciveData);
            if (bodyInfo != null) {
                reciveData.setMsgId(bodyInfo.getMsgId());
                for (SocketInVo in : this.loop.getInMsgList()) {
                    if(in.getInMsgId()!=null&&in.getInMsgId().equals(reciveData.getMsgId())){
                        reciveData.setBzMethod(in.getBzMethod());
                        break;
                    }
                }
                SocketUtility.convertBody(bodyInfo.getMsgBodyList(),buf,dataMap);
            }
            if(reciveData.getBzMethod() == null){
                for (SocketInVo in : this.loop.getInMsgList()) {
                    if(in.getInMsgId() == null ||in.getInMsgId().isEmpty()){
                        reciveData.setBzMethod(in.getBzMethod());
                        break;
                    }
                }
            }
            reciveData.setData(dataMap);
            return reciveData;
        }catch (Exception e){
            logger.error("messageDecode 전문 길이 확인 필요 :: totalbytes={}, {}", new String(totalbytes),e);
        }finally {
            buf.release();
        }

        return null;
    }

    @Override
    public SendDto messageEncode(SendDto send) throws Exception {
        String msgId = send.getMsgId();
        SMap<String,Object> dataMap = send.getData();
        SocketMsgBodyVo bodyInfo = null;
        ByteBuf buf = Unpooled.buffer();

        try {
            for (SocketMsgBodyVo bodyList : SocketMain.messeageList) {
                if(bodyList.getMsgId().equals(msgId)){
                    bodyInfo = bodyList;
                    break;
                }
            }
            if(bodyInfo == null){
                logger.info("messageEncode [alias] :: MSG_ID {} is empty" ,send.getMsgId());
                return null;
            }
            SocketUtility.writeHeader(this.loop.getHeaderList(),buf,bodyInfo,dataMap,headerLength);
            SocketUtility.writeBody(bodyInfo.getMsgBodyList(),buf,dataMap);

            // 화성,인도 별도처리
            if("LENGTH_20B".equals(loop.getHdId())){
                byte b = SocketUtility.hexToByte("0x00");
                buf.writeByte(b);
            }

            byte[] sendBytes = new byte[buf.readableBytes()];
            buf.readBytes(sendBytes);
            send.setTotalBytes(sendBytes);
        }catch (Exception e){
            logger.error(e.getMessage(),e);
        }finally {
            buf.release();
        }
        return send;
    }

    @Override
    public int readPacketLength(ByteBuf byteBuf) throws Exception {
        int packgetLeng = 0;
        try {
            if(byteBuf.readableBytes() < this.headerLength) {
                return 0;
            }
            if ("STRING".equals(this.lenType)) {
                byte[] lengthBytes = new byte[this.len];
                byteBuf.getBytes(this.lenOffset, lengthBytes);
                packgetLeng = Integer.parseInt(new String(lengthBytes).trim());

            } else if ("INT".equals(this.lenType)) {
                // Big-endian 4바이트 정수
                packgetLeng = byteBuf.getInt(this.lenOffset);

            } else if ("INT_LE".equals(this.lenType)) {
                // Little-endian 4바이트 정수
                packgetLeng = byteBuf.getIntLE(this.lenOffset);

            } else if ("SHORT".equals(this.lenType)) {
                // Big-endian 2바이트 정수
                packgetLeng = byteBuf.getUnsignedShort(this.lenOffset);

            } else if ("SHORT_LE".equals(this.lenType)) {
                // Little-endian 2바이트 정수
                packgetLeng = byteBuf.getUnsignedShortLE(this.lenOffset);

            } else {
                throw new IllegalArgumentException("지원하지 않는 lenType: " + this.lenType);
            }

            // 화성,인도 별도처리
            if("LENGTH_20B".equals(loop.getHdId())){
                if(byteBuf.readableBytes() > packgetLeng){
                    packgetLeng = packgetLeng+1; // H6 는 끝에 0x00 을 포함함. 실제 30길이라면 +1 31바이트를 읽어야함
                }else{
                    packgetLeng = 0;
                }
            }

        } catch (Exception e) {
            throw new RuntimeException("패킷 길이 읽기 실패 [lenType=" + this.lenType + ", lenOffset=" + this.lenOffset + "]", e);
        }

        return packgetLeng;
    }
}
