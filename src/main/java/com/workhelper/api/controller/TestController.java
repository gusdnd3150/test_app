package com.workhelper.api.controller;

import com.workhelper.api.config.IniConfig;
import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SendHelper;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.actions.BzHandler;
import com.workhelper.api.socket.protocol.actions.SchHandler;
import com.workhelper.api.socket.protocol.http.ContentTypes;
import com.workhelper.api.socket.protocol.http.client.dto.RequestHttpDto;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.vo.ScheduleVo;
import com.workhelper.api.utils.RestUtils;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.FullHttpResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class TestController {

    Map<String, List<Map<String, String>>> alias;
    String targetIp = "127.0.0.1";
    int targetPort = 8800;

    public TestController()  {
        try {
            alias = IniConfig.loadFromJarDir("plc.ini").getRangesByGroup();
            log.info("TestController ini = {}",alias);
        } catch (Exception e) {
            log.info("TestController init ini file data exception::{}",e);
        }
    }

    // 클라이언트 - 중계 - plc요청
    @BzHandler("requestClient")
    public FullHttpResponse requestClient(ReciveHttpDto request) {
        try {
            byte[] totalBytes = request.getTotalBytes();
            Channel ch = request.getChannel();
            String uri = request.getUri();
            String contentTy = request.getContentType();
            String method = request.getMethod();
            SMap<String,Object> bodys = request.getData();
            log.info("requestClient detail : uri:{} ,contentTy:{}, method:{}, bodys:{}", uri,contentTy,method,bodys);

            FullHttpResponse res = null;
            if("READ".equals(bodys.get("COMMAND"))){
                // 동일한 요청한해 캐싱하여 최근값 보내기
                res = RestUtils.send(request.getRequest(),targetIp,targetPort);
            }else if("WRITE".equals(bodys.get("COMMAND"))){
                // 특정 ip 한해 요청 허용
            }

            return res;
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        }
        return null;
    }

    @SchHandler("schPlcRequest")
    public void schPlcRequest(ScheduleVo sch){
        try {
            for (Map.Entry<String, List<Map<String, String>>> stringListEntry : alias.entrySet()) {
                String plcalias = stringListEntry.getKey();
                List<Map<String, String>> ranges = stringListEntry.getValue();
                for (int i = 0; i < ranges.size(); i++) {
                    Map<String, String> rangeMap = ranges.get(i);
                    SMap<String,Object> sendMap = new SMap<>();
                    log.info("PLCALIAS:{}, RANG:{}",plcalias,rangeMap);
                    RequestHttpDto send = new RequestHttpDto();
                    send.setContentTy(ContentTypes.FORM);
                    sendMap.put("ASYN","TRUE");
                    sendMap.put("PLCALIAS",plcalias);
                    sendMap.put("RANGEALIAS",rangeMap.get("RANGEALIAS").toString());
                    sendMap.put("POS",rangeMap.get("POS").toString());
                    sendMap.put("LENGTH",rangeMap.get("LENGTH").toString());
                    send.setData(sendMap);
                    SendHelper.sendLoopSkWithMsgId("REQ_CLIENT","REQ_CLIENT","PLC_RQUEST",send);
                }
            }
        } catch (Exception e) {
            log.error("schPlcRequest exception :: {}",e);
        }
    }

    //
    @BzHandler("requestServerResponse")
    public void requestServerResponse(ResponseHttpDto request) {
        try {
            log.info("requestServerResponse :: {}",request);

        } catch (Exception e) {
            log.error("requestServerResponse exception={}", e);
        }
    }
}
