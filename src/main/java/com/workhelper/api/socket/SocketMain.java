package com.workhelper.api.socket;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.dto.WritePlcDto;
import com.workhelper.api.socket.protocol.Protocol;
import com.workhelper.api.socket.protocol.actions.ActionRegistry;
import com.workhelper.api.socket.protocol.actions.BzVarTarget;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.protocol.common.ScheduleRunner;
import com.workhelper.api.socket.service.SocketService;
import com.workhelper.api.socket.service.SocketSystemService;
import com.workhelper.api.socket.vo.*;
import io.netty.channel.Channel;
import io.netty.channel.pool.FixedChannelPool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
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
    public static List<SysConfVo> confList = new ArrayList<>();

    static Logger logger = LoggerFactory.getLogger(SocketMain.class);

	String  pkgId;
    SocketService socketService;

    public SocketMain(SocketServiceFactory socketFactory, @Value("${pkg.id}") String pkgId){
        this.socketService = socketFactory.get("customSocketService");
        this.pkgId= pkgId;
        initConf();
        initMessage();
		loadInitSocket();
		loadSchedule();
		startLoopGrpSockect();
    }

    public void initData(String pkgid) {
        if (!isRunSocket) {
            isRunSocket = true;
            initMessage();
            loadEventSocket(pkgid);
        }
    }

    public void initConf() {
        confList = socketService.selectConfList();
        logger.info("confList  ::  size ={}", confList.size());
    }

    public void initMessage() {
        replaceMessage(socketService.selectMsgBodyList(pkgId));
        replacePlcAddr(pkgId);
        logger.info("initMessage  ::  size ={}", messeageList.size());
    }

    public void loadEventSocket(String pkgid) {
        List<SocketLoopVo> initSocket = socketService.selectSocket(pkgid);
        for (SocketLoopVo socket : initSocket) {
            socketQueue.add(socket);
        }
        logger.info("loadEventSocket  :: loop size ={}", socketQueue.size());
    }

    public void loadInitSocket() {
        List<SocketLoopVo> initSocket = socketService.selectInitSocket(pkgId);
        for (SocketLoopVo socket : initSocket) {
            socketQueue.add(socket);
        }
        logger.info("loadInitSocket  :: loop size ={}", socketQueue.size());
    }

    public void loadSchedule() {
        scheduleList.clear();
        scheduleList.addAll(socketService.selectScheduleList(pkgId));
        logger.info("init Schedule  :: size ={}", scheduleList.size());
    }

    public static synchronized void replaceMessage(List<SocketMsgBodyVo> newList) {
        messeageList.clear();
        messeageList.addAll(newList);
    }

    public void replacePlcAddr(String pkgId) {
        List<SocketPlcAddrVo> list = socketService.selectPlcAddr(pkgId);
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
