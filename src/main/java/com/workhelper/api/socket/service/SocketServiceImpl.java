package com.workhelper.api.socket.service;


import com.workhelper.api.socket.dao.SocketSystemDao;
import com.workhelper.api.socket.vo.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service("socketServiceImpl")
public class SocketServiceImpl implements SocketService {

    @Autowired
    SocketSystemDao socketSystemDao;

    public List<SocketLoopVo> selectSocket(String pkgId){
        List<SocketLoopVo> socketList= socketSystemDao.selectSocket(pkgId);
        for (SocketLoopVo socket : socketList) {
            socket.setSocketDtoList(socketSystemDao.selectSocketDt(socket));
            socket.setInMsgList(socketSystemDao.selectInList(socket));
            socket.setHeaderList(socketSystemDao.selectheaderList(socket));
            socket.setEventList(socketSystemDao.selectSocketEvent(socket));
        }
        return socketList;
    }

    // 시스템 최초 실행시 구동시킬 소켓
    public List<SocketLoopVo> selectInitSocket(String pkgId){
        List<SocketLoopVo> socketList= socketSystemDao.selectInitSocket(pkgId);
        for (SocketLoopVo socket : socketList) {
            socket.setSocketDtoList(socketSystemDao.selectSocketDt(socket));
            socket.setInMsgList(socketSystemDao.selectInList(socket));
            socket.setHeaderList(socketSystemDao.selectheaderList(socket));
            socket.setEventList(socketSystemDao.selectSocketEvent(socket));
        }
        return socketList;
    }

    public List<SocketVo> selectSocketDt(SocketLoopVo dto){
        return socketSystemDao.selectSocketDt(dto);
    }
    public List<SocketEventVo> selectSocketEvent(SocketLoopVo dto){
        return socketSystemDao.selectSocketEvent(dto);
    }
    public List<SocketInVo> selectInList(SocketLoopVo dto){
        return socketSystemDao.selectInList(dto);
    }
    public List<SocketHdVo> selectheaderList(SocketLoopVo dto){
        return socketSystemDao.selectheaderList(dto);
    }
    public List<ScheduleVo> selectScheduleList(String dto){
        return socketSystemDao.selectScheduleList(dto);
    }

    public List<SocketPlcAddrVo> selectPlcAddr(String pkgId){
        return socketSystemDao.selectPlcAddr(pkgId);
    }

    public List<SocketMsgBodyVo> selectMsgBodyList(String dto){
        List<SocketMsgBodyVo> msgList =  socketSystemDao.selectMsgBodyList(dto);
        for (SocketMsgBodyVo body : msgList) {
             body.setMsgDt(socketSystemDao.selectMsgBodyDtList(body.getMsgId()));
        }
        return msgList;
    }

    @Override
    public List<SysConfVo> selectConfList() {
        return socketSystemDao.selectConf();
    }
}
