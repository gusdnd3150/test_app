package com.workhelper.api.controller;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SendHelper;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.actions.SchHandler;
import com.workhelper.api.socket.protocol.http.client.dto.RequestHttpDto;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.protocol.actions.BzEventHandler;
import com.workhelper.api.socket.protocol.actions.BzHandler;
import com.workhelper.api.socket.vo.ScheduleVo;
import com.workhelper.api.socket.vo.SocketEventVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class TestController {

    SMap<String, List<SMap<String,Object>>> msg = null;

    AtomicInteger count = new AtomicInteger(0);

    @BzHandler("receiveTcp")
    public void stressTest(ReciveDto recv){
        try {
            count.incrementAndGet();

            log.info("count.incrementAndGet()={}", count);
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        }finally {

        }
    }

    @BzHandler("plcResponse")
    public void stressTest2(ReciveDto recv){
        try {
            count.incrementAndGet();

            log.info("count.incrementAndGet()={}", count);
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        }finally {

        }
    }
}
