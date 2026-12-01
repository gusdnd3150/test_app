package com.workhelper.api.controller;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SendHelper;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.actions.BzHandler;
import com.workhelper.api.socket.protocol.actions.SchHandler;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.vo.ScheduleVo;
import io.netty.channel.Channel;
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


    // 프로그램 - client 간 요청에 대한 응답 처리
    @BzHandler("requestClient")
    public String requestClient(ReciveHttpDto request) {
        Map<String,Object> responseMap = new HashMap<>();
        try {
            log.info("requestClient infor : {} ", request);
            responseMap.put("test","test");
            return "[DONE]AQE=";
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        } finally {

        }
        return "[DONE]AQE=";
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
