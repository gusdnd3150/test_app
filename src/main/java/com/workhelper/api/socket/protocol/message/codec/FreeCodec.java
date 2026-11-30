package com.workhelper.api.socket.protocol.message.codec;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.vo.*;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public class FreeCodec implements MessageIf {

    final SocketLoopVo loop;
    String delimiter;
    int headerLength;
    boolean hasDefaulIn;
    Logger logger = LoggerFactory.getLogger(LenghCodec.class);

    public FreeCodec(SocketLoopVo loop){
        this.loop = loop;
        this.delimiter = loop.getDelimiter();
        this.headerLength = loop.getHeaderList().stream().mapToInt(value -> value.getDtLen()).sum();
        this.hasDefaulIn = loop.getInMsgList().stream().anyMatch(in -> in.getInMsgId() == null||in.getInMsgId().isEmpty()); // IN 메시지없이 다 받는 핸들러가 있을 경우
    }

    @Override
    public ReciveDto messageDecode(byte[] totalbytes) throws Exception {
        ReciveDto reciveData = new ReciveDto();
        reciveData.setTotalBytes(totalbytes);
        reciveData.setMsgLength(totalbytes.length);
        reciveData.setMsgKeyVal(totalbytes.length);
        reciveData.setMsgKeyType("LENGTH");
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

            if(this.hasDefaulIn && reciveData.getBzMethod() == null){
                for (SocketInVo in : this.loop.getInMsgList()) {
                    if(in.getInMsgId() == null || in.getInMsgId().isEmpty()){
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
        int readBytesCnt = 0;
        int reableCnt = byteBuf.readableBytes();
        if(this.hasDefaulIn){ // IN 메시지 없이 다 받는 핸들러가 있을 경우
            readBytesCnt = reableCnt;
        }else{
            // 그외 메시지 길이만큼 무조건 기다려야 하는 경우
            ReciveDto reciveData = new ReciveDto();
            reciveData.setMsgKeyVal(reableCnt);
            reciveData.setMsgKeyType("LENGTH");
            SocketMsgBodyVo bodyInfo = SocketUtility.getMessageInfo(reciveData);
            if(bodyInfo!= null){
                readBytesCnt = reableCnt;
            }else{
                readBytesCnt = 0;
            }
        }

        return readBytesCnt;
    }

}
