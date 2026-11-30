package com.workhelper.api.socket;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.dto.WritePlcDto;
import com.workhelper.api.socket.protocol.Protocol;
import com.workhelper.api.socket.protocol.actions.ActionRegistry;
import com.workhelper.api.socket.protocol.actions.BzVarTarget;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.protocol.common.ScheduleRunner;
import com.workhelper.api.socket.vo.ScheduleVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import com.workhelper.api.socket.vo.SocketPlcAddrVo;
import io.netty.channel.Channel;
import io.netty.channel.pool.FixedChannelPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Component
public class SocketMain {

    public static final ActionRegistry actionRegistry = new ActionRegistry(); // BZ 메서드 집합
    public static boolean isRunSocket = false;
    private final BlockingQueue<SocketLoopVo> socketQueue = new LinkedBlockingQueue<>();
    public static final Map<String, Protocol> protocolMap = new ConcurrentHashMap<>();
    public static final SMap<String, CopyOnWriteArrayList<SocketPlcAddrVo>> plcReadMap = new SMap<>();
    public static final SMap<String, ConcurrentLinkedQueue<WritePlcDto>> plcWriteMap = new SMap<>();
    public static final SMap<Channel, ChannelTraffic> trafficMap = new SMap<>();
    public static final List<ScheduleVo> scheduleList = new ArrayList<>();
    public static final List<SocketMsgBodyVo> messeageList = new CopyOnWriteArrayList<>();
    public static final Map<String, FixedChannelPool> httpPoolMap = new ConcurrentHashMap<>(); // HTTP client 전용 pool

    static Logger logger = LoggerFactory.getLogger(SocketMain.class);

    // 비즈니스 전용 시스템 변수
    @BzVarTarget("공정리스트")
    public List<SMap<String,Object>> procList = new ArrayList<>();

    @BzVarTarget("공구리스트")
    public List<SMap<String,Object>> toolList = new ArrayList<>();

    @BzVarTarget("라인가동 상태")
    public int line= 1;
    //==================
//
//    {
//        SMap<String,Object> proc = new SMap<>();
//        proc.put("procId", "1");
//        proc.put("procNm", "test");
//        proc.put("procDesc", "test");
//        proc.put("procType", "1");
//        proc.put("procStatus", "1");
//        proc.put("procUseYn", "Y");
//        proc.put("procCreateDt", "2021-01-01 00:00:00");
//        proc.put("procUpdateDt", "2021-01-01 00:00:00");
//        procList.add(proc);
//
//    }

    @Value("${pkg.id}")
	String  pkgId;

    @Autowired
    SocketSystemService socketSystemService;

    // Spring 컨텍스트 완전 초기화 후 ActionRegistry 생성 → AOP 프록시 보장
//    @EventListener(ContextRefreshedEvent.class)
//    public void onContextRefreshed() {
//        if (actionRegistry == null) {
//            actionRegistry = new ActionRegistry();
//        }
//    }

    public void initData(String pkgid) {
        if (!isRunSocket) {
            isRunSocket = true;
            initMessage();
            loadEventSocket(pkgid);
        }
    }

    public void initMessage() {
        replaceMessage(socketSystemService.selectMsgBodyList(pkgId));
        replacePlcAddr(pkgId);
        logger.info("initMessage  ::  size ={}", messeageList.size());
    }

    public void loadEventSocket(String pkgid) {
        List<SocketLoopVo> initSocket = socketSystemService.selectSocket(pkgid);
        for (SocketLoopVo socket : initSocket) {
            socketQueue.add(socket);
        }
        logger.info("loadEventSocket  :: loop size ={}", socketQueue.size());
    }

    public void loadInitSocket() {
        List<SocketLoopVo> initSocket = socketSystemService.selectInitSocket(pkgId);
        for (SocketLoopVo socket : initSocket) {
            socketQueue.add(socket);
        }
        logger.info("loadInitSocket  :: loop size ={}", socketQueue.size());
    }

    public void loadSchedule() {
        scheduleList.clear();
        scheduleList.addAll(socketSystemService.selectScheduleList(pkgId));
        logger.info("init Schedule  :: size ={}", scheduleList.size());
    }

    public static synchronized void replaceMessage(List<SocketMsgBodyVo> newList) {
        messeageList.clear();
        messeageList.addAll(newList);
    }

    public void replacePlcAddr(String pkgId) {
        List<SocketPlcAddrVo> list = socketSystemService.selectPlcAddr(pkgId);
        Map<String, CopyOnWriteArrayList<SocketPlcAddrVo>> bySkId = list.stream()
                .collect(Collectors.groupingBy(SocketPlcAddrVo::getSkId,
                        Collectors.toCollection(CopyOnWriteArrayList::new)));
        plcReadMap.putAll(bySkId);
        logger.info("plcReadMap size={}", list.size());
    }


    public static String stopLoopGrp(String loopGrp) throws InterruptedException {
        String runStat = "";
        try {
            Protocol protocol = protocolMap.get(loopGrp);
            if (protocol != null) {
                runStat = protocol.stopLoopGrp();
                if("STOPPED".equals(runStat)){ // 완전 종료시
                    logger.info("stopLoopGrp :: LOOP_GRP={} has been stopped", loopGrp);
                }else if("STOPPING".equals(runStat)){  // 종료중일때
                    logger.info("stopLoopGrp :: LOOP_GRP={} is stopping.", loopGrp);
                }else if("LOCK".equals(runStat)){  // 종료중일때
                    logger.info("stopLoopGrp :: stopping LOOP_GRP={} is locked by already process.", loopGrp);
                }
            } else {
                logger.info("stopLoopGrp :: LOOP_GRP={} not found.", loopGrp);
            }
        } catch (Exception e) {
            logger.info("stopLoopGrp Exception :: {}", e);
        }
        return runStat;
    }

    public static synchronized boolean reStartLoopGrp(String loopGrp) {
        try {
            Protocol protocol = protocolMap.get(loopGrp);
            if (protocol != null) {
                protocol.startLoopGrp();
            } else {
                logger.info("reStartLoopGrp :: LOOP_GRP={} not found.", loopGrp);
            }
        } catch (Exception e) {
            logger.info("reStartLoopGrp Exception :: {}", e);
        }
        return true;
    }

    public synchronized void startLoopGrpSockect() {
        try {
            SocketLoopVo socket;
            while ((socket = socketQueue.poll()) != null) {
                if (!protocolMap.containsKey(socket.getLoopGrp())) {
                    Protocol p = new Protocol(socket);
                    p.startLoopGrp();
                    protocolMap.put(socket.getLoopGrp(), p);
                } else {
                    logger.info("startLoopGrpSockect {} is already running. socket={}", socket.getLoopGrp(), socket);
                }
            }

            for (ScheduleVo scheduleVo : scheduleList) {
                if (scheduleVo.getUseYn().equals("Y") && !scheduleVo.getIsRunning()) {
                    logger.info("startLoopGrpSockect [alias] :: tt={}", scheduleVo);
                    ScheduleRunner runner = new ScheduleRunner(scheduleVo);
                    runner.runScheduls();
                    scheduleVo.setRunner(runner); // 추후 제어하기 위해
                    scheduleVo.setIsRunning(true);
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
