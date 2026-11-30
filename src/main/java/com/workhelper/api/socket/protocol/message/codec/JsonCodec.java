package com.workhelper.api.socket.protocol.message.codec;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

public class JsonCodec implements MessageIf {

    final SocketLoopVo loop;
    Logger logger = LoggerFactory.getLogger(LenghCodec.class);
    final ObjectMapper mapper = new ObjectMapper();

    public JsonCodec(SocketLoopVo loop){
        this.loop = loop;
    }

    @Override
    public ReciveDto messageDecode(byte[] totalbytes) throws Exception {
        ReciveDto reciveData = new ReciveDto();
        reciveData.setTotalBytes(totalbytes);
        JsonNode readJson = mapper.readTree(totalbytes);
        SMap<String,Object> dataMap = new SMap<>();
        SocketMsgBodyVo bodyInfo = null;
        try {

            // json 형식이기 때문에 해더(MID)만 파악 후  그대로 비즈니스로 넘김
            for (SocketHdVo socketHdVo : this.loop.getHeaderList()) {
                String dtId = socketHdVo.getDtId();
                String dtType = socketHdVo.getDtType();
                String msgIdRelYn = socketHdVo.getMsgIdRelYn();
                if ("STRING".equals(dtType) && msgIdRelYn != null && msgIdRelYn.equals("Y")) {// mid 구분은 문자열만 허용
                    String value = readJson.get(dtId).asText().trim();
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            }
            dataMap.put("JSON_NODE",readJson);
            bodyInfo = SocketUtility.getMessageInfo(reciveData);
            if (bodyInfo != null) {
                reciveData.setMsgId(bodyInfo.getMsgId());
                for (SocketInVo in : this.loop.getInMsgList()) {
                    if(in.getInMsgId()!=null&&in.getInMsgId().equals(reciveData.getMsgId())){
                        reciveData.setBzMethod(in.getBzMethod());
                        break;
                    }
                }
                SocketUtility.convertBody(bodyInfo.getMsgBodyList(),readJson,dataMap);
            }
            if(reciveData.getBzMethod() == null){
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
        }
        return null;
    }

    @Override
    public SendDto messageEncode(SendDto send) throws Exception {
        String msgId = send.getMsgId();
        SMap<String,Object> dataMap = send.getData();
        ObjectNode writeJson = mapper.createObjectNode();
        SocketMsgBodyVo bodyInfo = null;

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

            for (SocketHdVo socketHdVo : this.loop.getHeaderList()) {
                String dtId = socketHdVo.getDtId();
                String dtType = socketHdVo.getDtType();
                String msgIdRelYn = socketHdVo.getMsgIdRelYn();
                if ("STRING".equals(dtType) && msgIdRelYn != null && msgIdRelYn.equals("Y")) {// mid 구분은 문자열만 허용
                    writeJson.put(dtId, msgId);
                }
            }
            SocketUtility.writeBodyJson(bodyInfo.getMsgBodyList(),writeJson,dataMap);
            send.setTotalBytes(writeJson.binaryValue());
        }catch (Exception e){
            logger.error("messageEncode exception :: {}",e);
        }
        return send;
    }

    @Override
    public int readPacketLength(ByteBuf byteBuf) throws Exception {
        // json의 경우 이미 완전한 전체 프레임
        return byteBuf.readableBytes();
    }

}
