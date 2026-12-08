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
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class TestController {

    PlcService plcService;
    String plcIp;
    int plcPort;
    String aceptIp;

    public TestController(@Autowired PlcService plcService
            , @Value("${plc.request.ip}")String plcIp
            , @Value("${plc.request.port}")int plcPort
            , @Value("${plc.write.accept.ip}")String acceptIp
    ) {
        this.plcService = plcService;
        this.plcIp = plcIp;
        this.plcPort = plcPort;
        this.aceptIp = acceptIp;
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
            log.error("requestClient exception={}", e);
            res = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.valueOf(400), Unpooled.wrappedBuffer(e.getMessage().toString().getBytes(StandardCharsets.UTF_8)));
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