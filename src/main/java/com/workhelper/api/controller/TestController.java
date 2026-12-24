package com.workhelper.api.controller;

import com.workhelper.api.config.IniConfig;
import com.workhelper.api.model.SMap;
import com.workhelper.api.service.PlcService;
import com.workhelper.api.socket.SendHelper;
import com.workhelper.api.socket.dto.CachingDto;
import com.workhelper.api.socket.dto.Snapshot;
import com.workhelper.api.socket.protocol.actions.BzHandler;
import com.workhelper.api.socket.protocol.actions.SchHandler;
import com.workhelper.api.socket.protocol.http.ContentTypes;
import com.workhelper.api.socket.protocol.http.client.dto.RequestHttpDto;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.vo.ScheduleVo;
import com.workhelper.api.utils.RestUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class TestController {

    PlcService plcService;
    String plcIp;
    int plcPort;

    public TestController(@Autowired PlcService plcService
            , @Value("${plc.request.ip}")String plcIp
            , @Value("${plc.request.port}")int plcPort
    ) {
        this.plcService = plcService;
        this.plcIp = plcIp;
        this.plcPort = plcPort;
    }

    // 클라이언트 - 중계 - plc요청
    @BzHandler("requestClient")
    public FullHttpResponse requestClient(ReciveHttpDto request) {
        FullHttpResponse res = null;
        String uri = request.getUri();
        String contentTy = request.getContentType();
        String method = request.getMethod();
        SMap<String, Object> bodys = request.getData();
        InetSocketAddress addr = (InetSocketAddress) request.getChannel().remoteAddress();
        String ip = addr.getAddress().getHostAddress();
        try {
            log.info("requestClient request detail : ip:{} uri:{} ,contentTy:{}, method:{}, bodys:{}", ip, uri, contentTy, method, bodys);
            if ("READ".equals(bodys.get("COMMAND"))) {
                res = plcService.logicRead(request);
            } else if ("WRITE".equals(bodys.get("COMMAND"))) {
                res = plcService.logicWrite(request);
            } else {
                // status 등등
                res = RestUtils.send(request.getRequest(), plcIp, plcPort);
            }
        } catch (Exception e) {
            log.error("requestClient exception", e);   // "{}" 없이 넘겨야 스택트레이스가 남음
            Throwable c = e;
            while (c.getCause() != null) c = c.getCause();   // RuntimeException으로 감싸져 있으므로 원인까지 내려감

            HttpResponseStatus st;
            if (c instanceof java.net.SocketTimeoutException
                    || c instanceof org.apache.http.conn.ConnectTimeoutException) {
                st = HttpResponseStatus.GATEWAY_TIMEOUT;        // 504: PlcMiddleware 응답 지연
            } else if (c instanceof java.net.ConnectException) {
                st = HttpResponseStatus.BAD_GATEWAY;            // 502: PlcMiddleware 연결 실패
            } else {
                st = HttpResponseStatus.INTERNAL_SERVER_ERROR;  // 500: 중계 내부 오류
            }
            String msg = String.valueOf(c.getMessage());     // getMessage()가 null이어도 NPE 안 남
            res = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, st,Unpooled.wrappedBuffer(msg.getBytes(StandardCharsets.UTF_8)));
        }

        if(res != null){
            ByteBuf d = res.content().copy();
            byte[] test = new byte[d.readableBytes()];
            d.readBytes(test);
            log.info("requestClient response detail : ip:{} body:{} ", ip, new String(test));
        }

        return res;
    }

    @SchHandler("schPlcRequest")
    public void schPlcRequest(ScheduleVo sch) {
        try {
            //log.info("schPlcRequest [alias] :: tt={}");
            plcService.scheduleRequest();
        } catch (Exception e) {
            log.error("schPlcRequest exception :: {}", e);
        }
    }

    @BzHandler("requestServerResponse")
    public void requestServerResponse(ResponseHttpDto reponse) {
        try {
            plcService.mainCaching(reponse);
            plcService.subCaching(reponse);
        } catch (Exception e) {
            log.error("requestServerResponse exception={}", e);
        }
    }

}