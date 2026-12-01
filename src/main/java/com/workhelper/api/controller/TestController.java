package com.workhelper.api.controller;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SendHelper;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.protocol.actions.BzHandler;
import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class TestController {

    SMap<String, List<SMap<String, Object>>> msg = null;

    AtomicInteger count = new AtomicInteger(0);

    @BzHandler("receiveTcp")
    public void stressTest(ReciveDto recv) {
        try {
            count.incrementAndGet();
            Channel ch = (Channel) recv.getChannel();

            SendHelper.sendChannelWithBytes(ch,recv.getTotalBytes());
            log.info("count.incrementAndGet()={}", count);
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        } finally {

        }
    }

    @BzHandler("plcResponse")
    public void stressTest2(ReciveDto recv) {
        try {
            count.incrementAndGet();

            log.info("count.incrementAndGet()={}", count);
        } catch (Exception e) {
            log.error("indoTest exception={}", e);
        } finally {

        }
    }
}
