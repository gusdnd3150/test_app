package com.example.demo;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Slf4j
@SpringBootApplication
public class DemoApplication {
    static ScheduledExecutorService barcodeSch = Executors.newScheduledThreadPool(1);
    static ScheduledExecutorService lineSch = Executors.newScheduledThreadPool(1);

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);


    }

}
