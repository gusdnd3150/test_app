package com.workhelper.api.socket.protocol.common;

import com.workhelper.api.socket.protocol.tcp.TcpClientManager;
import com.workhelper.api.socket.vo.ScheduleVo;
import com.workhelper.api.socket.vo.SocketEventVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class ScheduleRunner {

    final ScheduleVo scheduleVo;
    ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    ScheduledFuture<?> future;
    Logger logger = LoggerFactory.getLogger(ScheduleRunner.class);

    public ScheduleRunner(ScheduleVo scheduleVo) {
        this.scheduleVo = scheduleVo;
    }


    public synchronized void runScheduls() {
        if (future != null && !future.isDone()) return;
        if (scheduleVo.getSchJob() <= 0) {
            throw new IllegalArgumentException("스케줄 주기는 0보다 커야 합니다.");
        }
        if (scheduler.isShutdown()) {
            if (!scheduler.isTerminated()) {
                throw new IllegalStateException("이전 작업을 중지하는 중입니다. 잠시 후 다시 구동해 주세요.");
            }
            scheduler = Executors.newScheduledThreadPool(1);
        }
        SchActivetor activetor = new SchActivetor(scheduleVo);
        String jobType = scheduleVo.getSchJobType();
        if ("SEC".equals(jobType)) {
            future = scheduler.scheduleAtFixedRate(activetor, 5, scheduleVo.getSchJob(), TimeUnit.SECONDS);
        }else if ("MSEC".equals(jobType)) {
            future = scheduler.scheduleAtFixedRate(activetor, 5, scheduleVo.getSchJob(), TimeUnit.MILLISECONDS);
        } else if ("MIN".equals(jobType)) {
            future = scheduler.scheduleAtFixedRate(activetor, 5, scheduleVo.getSchJob(), TimeUnit.MINUTES);
        } else if ("HOUR".equals(jobType)) {
            future = scheduler.scheduleAtFixedRate(activetor, 5, scheduleVo.getSchJob(), TimeUnit.HOURS);
        }else{
            future = scheduler.scheduleAtFixedRate(activetor, 5, scheduleVo.getSchJob(), TimeUnit.SECONDS);
        }
        scheduleVo.setIsRunning(true);
    }

    public void stopSchedule() throws InterruptedException {
        if (future != null) {
            future.cancel(true); // 실행 중이면 인터럽트 요청
        }

        scheduler.shutdownNow(); // 새 작업 차단 + 실행 중인 작업 중단 요청

        boolean terminated = scheduler.awaitTermination(10, TimeUnit.SECONDS);

        if (!terminated) {
            throw new IllegalStateException("10초 내에 스케줄이 종료되지 않았습니다.");
        }
        // 실제 종료 확인 후 상태 변경
        scheduleVo.setIsRunning(false);
    }

    public boolean isShutdownRunner(){
        return scheduler.isShutdown();
    }

}
