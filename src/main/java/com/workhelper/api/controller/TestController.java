package com.workhelper.api.controller;

import com.workhelper.api.config.IniConfig;
import com.workhelper.api.model.SMap;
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
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class TestController {

    Map<String, List<Map<String, String>>> alias;
    Map<String, CachingDto> cachingMap =  new ConcurrentHashMap<>();
    String targetIp = "127.0.0.1";
    int targetPort = 5000;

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
        FullHttpResponse res = null;
        long currentMs = System.currentTimeMillis();

        try {
            byte[] totalBytes = request.getTotalBytes();
            Channel ch = request.getChannel();
            String uri = request.getUri();
            String contentTy = request.getContentType();
            String method = request.getMethod();
            SMap<String,Object> bodys = request.getData();
            log.info("requestClient detail : uri:{} ,contentTy:{}, method:{}, bodys:{}", uri,contentTy,method,bodys);


            if("READ".equals(bodys.get("COMMAND"))){
                // 동일한 요청한해 캐싱하여 최근값 보내기

                String plcAlias = bodys.getString("PLCALIAS");
                String rangeAlias = bodys.getString("RANGEALIAS");
                CachingDto rsltData = null;
                //rsltData = cachingMap.get(plcAlias+rangeAlias);
                rsltData = cachingMap.get(plcAlias+rangeAlias);
                if(null == rsltData){
                    res = RestUtils.send(request.getRequest(),targetIp,targetPort);
                }else{
                    Snapshot snh = rsltData.snapshot();
                    String data = snh.getData();
                    long msSec = snh.getUpdDt();
                    res = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.valueOf(200), Unpooled.wrappedBuffer(data.getBytes()));
                }

            }else if("WRITE".equals(bodys.get("COMMAND"))){
                // 특정 ip 한해 요청 허용
                res = RestUtils.send(request.getRequest(),targetIp,targetPort);
            }else{
                // status 등등
                res = RestUtils.send(request.getRequest(),targetIp,targetPort);
            }
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
            res = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.valueOf(400), Unpooled.wrappedBuffer(e.getMessage().toString().getBytes(StandardCharsets.UTF_8)));;
        }
        return res;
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
                    //log.info("PLCALIAS:{}, RANG:{}",plcalias,rangeMap);
                    RequestHttpDto send = new RequestHttpDto();
                    String rangeAlias = rangeMap.get("RANGEALIAS").toString();
                    String pos = rangeMap.get("POS").toString();
                    String length = rangeMap.get("LENGTH").toString();
                    String parmas = String.join("/",plcalias,rangeAlias,pos,length);
                    send.setContentTy(ContentTypes.FORM);
                    sendMap.put("ASYNC","TRUE");
                    sendMap.put("PLCALIAS",plcalias);
                    sendMap.put("RANGEALIAS",rangeAlias);
                    sendMap.put("COMMAND","READ");
                    sendMap.put("POS",pos);
                    sendMap.put("LENGTH",length);
                    send.setData(sendMap);
                    send.setParameter(parmas);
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
            String params =request.getParameter();
            String[] alias = params.split("/");
            String plcAlias = alias[0];
            String rangeAlias = alias[1];
            String pos = alias[2];
            //log.info("requestServerResponse  {}:::{}",params,new String(request.getTotalBytes()));
            String key = plcAlias+rangeAlias;
            String readData = new String(request.getTotalBytes());

            cachingMap.compute(key, (k, dto) -> {
                if (dto == null) {
                    return new CachingDto(readData);
                }
                dto.setData(readData);
                return dto;
            });


        } catch (Exception e) {
            log.error("requestServerResponse exception={}", e);
        }
    }
}