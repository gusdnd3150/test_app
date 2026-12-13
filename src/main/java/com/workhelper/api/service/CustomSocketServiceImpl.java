package com.workhelper.api.service;

import com.workhelper.api.socket.service.SocketService;
import com.workhelper.api.socket.vo.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@Slf4j
@Service("customSocketService")
public class CustomSocketServiceImpl extends SocketService {

    String plcReqIp;
    int plcReqPort;
    Set<String> midPorts;

    public CustomSocketServiceImpl(
            @Value("${plc.request.ip}") String plcReqIp
            ,@Value("${plc.request.port}") int plcReqPort
            ,@Value("${middlware.port}") Set<String> midPorts
    ){
        this.plcReqIp= plcReqIp;
        this.plcReqPort = plcReqPort;
        this.midPorts = midPorts;
    }

    @Override
    public List<SocketLoopVo> selectInitSocket(String pkgId) {

        List<SocketLoopVo> loopList = new ArrayList<>();
        SocketLoopVo serverLoop = SocketLoopVo.builder().pkgId("CORE").loopGrp("RES_SERVER").endPointRole("SERVER").socketTy("HTTP")
                .connType("KEEP").hdId("JSON").hdType("JSON").loopThrCnt(2).wkThrCnt(100).delimiter("").maxLeng(20000).minLeng(1).webskPath(null).loadType("INIT").logYn("N")
                .build();

        SocketLoopVo clientLoop = SocketLoopVo.builder().pkgId("CORE").loopGrp("REQ_CLIENT").endPointRole("CLIENT").socketTy("HTTP")
                .connType("EVENT").hdId("JSON").hdType("JSON").loopThrCnt(1).wkThrCnt(20).delimiter("").maxLeng(20000).minLeng(1).webskPath(null).loadType("INIT").logYn("N")
                .build();
        loopList.add(serverLoop);
        loopList.add(clientLoop);

        return loopList;
    }

    @Override
    public List<SocketVo> selectSocketDt(SocketLoopVo dto) {
        List<SocketVo> dtList = new ArrayList<>();

        if("RES_SERVER".equals(dto.getLoopGrp())){
            for (String midPort : midPorts) {
                SocketVo sockets = SocketVo.builder()
                        .loopGrp(dto.getLoopGrp())
                        .skId("SERVER_"+midPort)
                        .skIp("0.0.0.0")
                        .skPort(Integer.parseInt(midPort))
                        .useYn("Y")
                        .trafficMonitor("N")
                        .channelColor("").build();
                dtList.add(sockets);
            }

        }else if("REQ_CLIENT".equals(dto.getLoopGrp())){
                SocketVo sockets = SocketVo.builder()
                        .loopGrp(dto.getLoopGrp())
                        .skId("CLIENT_"+plcReqIp)
                        .skIp(plcReqIp)
                        .skPort(plcReqPort)
                        .useYn("Y")
                        .trafficMonitor("N")
                        .channelColor("").build();
                dtList.add(sockets);
        }


        return dtList;
    }

    @Override
    public List<SocketEventVo> selectSocketEvent(SocketLoopVo dto) {
        return Collections.emptyList();
    }

    @Override
    public List<SocketInVo> selectInList(SocketLoopVo dto) {
        List<SocketInVo> inMsg = new ArrayList<>();

        if("RES_SERVER".equals(dto.getLoopGrp())){
            SocketInVo in = SocketInVo.builder()
                .inLoopGrp("RES_SERVER").inMsgId("PLC_RQUEST").skInSeq(1).bzMethod("requestClient")
                .msgKeyType("POST").msgKeyVal("/").pkgId("CORE").build();
            inMsg.add(in);
        }else if("REQ_CLIENT".equals(dto.getLoopGrp())){
                SocketInVo in = SocketInVo.builder()
                .inLoopGrp("REQ_CLIENT").inMsgId("PLC_RQUEST").skInSeq(1).bzMethod("requestServerResponse")
                .msgKeyType("POST").msgKeyVal("/").pkgId("CORE").build();
                inMsg.add(in);
        }

        return inMsg;
    }

    @Override
    public List<SocketHdVo> selectheaderList(SocketLoopVo dto) {
        SocketHdVo hd = SocketHdVo.builder().hdId("JSON").hdType("JSON").build();
        List<SocketHdVo> hdList = new ArrayList<>();
        hdList.add(hd);
        return hdList;
    }

    @Override
    public List<ScheduleVo> selectScheduleList(String dto) {
        List<ScheduleVo> schList = new ArrayList<>();
        ScheduleVo sch = ScheduleVo.builder()
                .pkgId("CORE")
                .schId("PLC read request")
                .schJobType("MSEC")
                .schJob(500)
                .bzMethod("schPlcRequest")
                .useYn("Y")
                .build();
        schList.add(sch);
        return schList;
    }

    @Override
    public List<SocketPlcAddrVo> selectPlcAddr(String pkgId) {
        return Collections.emptyList();
    }

    @Override
    public List<SocketMsgBodyVo> selectMsgBodyList(String dto) {
        List<SocketMsgBodyVo> msgBodys = new ArrayList<>() ;
        SocketMsgBodyVo post = SocketMsgBodyVo.builder().msgId("PLC_RQUEST").msgKeyType("POST").msgKeyVal("/").msgKeyLength("4").build();
        msgBodys.add(post);
        return msgBodys;
    }

    @Override
    public List<SocketMsgBodyDtVo> selectMsgBodyDtList(String dto) {
        return Collections.emptyList();
    }

}
