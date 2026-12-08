package com.workhelper.api.socket.service;


import com.workhelper.api.socket.vo.*;

import java.util.List;

public interface SocketService {

    public List<SocketLoopVo> selectSocket(String pkgId);
    public List<SocketLoopVo> selectInitSocket(String pkgId);
    public List<SocketVo> selectSocketDt(SocketLoopVo dto);
    public List<SocketEventVo> selectSocketEvent(SocketLoopVo dto);
    public List<SocketInVo> selectInList(SocketLoopVo dto);
    public List<SocketHdVo> selectheaderList(SocketLoopVo dto);
    public List<ScheduleVo> selectScheduleList(String dto);
    public List<SocketPlcAddrVo> selectPlcAddr(String pkgId);
    public List<SocketMsgBodyVo> selectMsgBodyList(String dto);
    public List<SysConfVo> selectConfList();
}
