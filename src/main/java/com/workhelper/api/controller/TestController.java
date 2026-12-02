package com.workhelper.api.controller;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SendHelper;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.actions.BzHandler;
import com.workhelper.api.socket.protocol.actions.SchHandler;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.vo.ScheduleVo;
import com.workhelper.api.utils.RestUtils;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.FullHttpResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class TestController {

    SMap<String, List<SMap<String, Object>>> msg = null;


    // 클라이언트 - 중계 - plc요청
    @BzHandler("requestClient")
    public FullHttpResponse requestClient(ReciveHttpDto request) {
        try {
            byte[] totalBytes = request.getTotalBytes();
            String uri = request.getUri();
            String contentTy = request.getContentType();
            String method = request.getMethod();
            String bytesStr = new String(totalBytes);
            SMap<String,Object> bodys = request.getData();
            log.info("requestClient detail : uri:{} ,contentTy:{}, method:{}, bytesStr:{}, bodys:{}", uri,contentTy,method,bytesStr,bodys);

            Map<String, String> queryMap = RestUtils.parseFormBody(new String(totalBytes));
            if("READ".equals(queryMap.get("COMMAND"))){

            }else if("WRITE".equals(queryMap.get("COMMAND"))){

            }
            FullHttpResponse res = RestUtils.send(request.getRequest(),"127.0.0.1",8800);
            return res;
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        }
        return null;
    }


    // PLC - 프로그램 간 요청에 대한 응답 수신
    @BzHandler("responseServer")
    public void responseServer(ReciveDto recv) {
        try {

        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        } finally {

        }
    }
}
