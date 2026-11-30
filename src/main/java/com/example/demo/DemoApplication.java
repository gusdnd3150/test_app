package com.example.demo;

import com.example.demo.conf.AppContextProvider;
import com.example.demo.controller.PlcTempController;
import com.example.demo.dto.SMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@SpringBootApplication
public class DemoApplication {
    static ScheduledExecutorService barcodeSch = Executors.newScheduledThreadPool(1);
    static ScheduledExecutorService lineSch = Executors.newScheduledThreadPool(1);

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);

        boolean readBcd = AppContextProvider.getContext().getEnvironment().getRequiredProperty("plc.read.bcd", Boolean.class);
        boolean readLine = AppContextProvider.getContext().getEnvironment().getRequiredProperty("plc.read.line", Boolean.class);
        String httpUrl = AppContextProvider.getContext().getEnvironment().getRequiredProperty("plc.http.url");
        PlcTempController test = AppContextProvider.getContext().getBean(PlcTempController.class);

        log.info("DemoApplication start flags :: readBcd={}, readLine={}, httpUrl={}",readBcd,readLine,httpUrl);

        if(readBcd){
            barcodeSch.scheduleAtFixedRate(() -> {
                test.readBarcodePlcData(new SMap<>());
            }, 0, 1, TimeUnit.SECONDS);
        }

        if (readLine){
            lineSch.scheduleAtFixedRate(() -> {
                test.readLinePlcData(new SMap<>());
            }, 0, 1, TimeUnit.SECONDS);
        }
    }

}
