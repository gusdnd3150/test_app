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


    String targetIp = "127.0.0.1";
    int targetPort = 8800;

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
}
