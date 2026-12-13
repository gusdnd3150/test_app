package com.workhelper.api.socket.service;


import com.workhelper.api.socket.vo.*;

import java.util.List;

public abstract class SocketService {

    public List<SocketLoopVo> initSocket(String pkgId){
        List<SocketLoopVo> socketList= selectInitSocket(pkgId);
        for (SocketLoopVo socket : socketList) {
            socket.setSocketDtoList(selectSocketDt(socket));
            socket.setInMsgList(selectInList(socket));
            socket.setHeaderList(selectheaderList(socket));
            socket.setEventList(selectSocketEvent(socket));
        }
        return socketList;
    };

    public List<SocketMsgBodyVo> selectMessage(String dto){
        List<SocketMsgBodyVo> msgList =  selectMsgBodyList(dto);
        for (SocketMsgBodyVo body : msgList) {
             body.setMsgDt(selectMsgBodyDtList(body.getMsgId()));
        }
        return msgList;
    }
    public abstract List<SocketLoopVo> selectInitSocket(String pkgId);
    public abstract List<SocketVo> selectSocketDt(SocketLoopVo dto);
    public abstract List<SocketEventVo> selectSocketEvent(SocketLoopVo dto);
    public abstract List<SocketInVo> selectInList(SocketLoopVo dto);
    public abstract List<SocketHdVo> selectheaderList(SocketLoopVo dto);
    public abstract List<ScheduleVo> selectScheduleList(String dto);
    public abstract List<SocketPlcAddrVo> selectPlcAddr(String pkgId);
    public abstract List<SocketMsgBodyVo> selectMsgBodyList(String dto);
    public abstract List<SocketMsgBodyDtVo> selectMsgBodyDtList(String dto);
}
