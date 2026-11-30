package com.workhelper.api.socket;

import com.workhelper.api.socket.vo.*;
import org.apache.ibatis.session.SqlSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SocketSystemService {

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

    public List<ScheduleVo> selectScheduleAdminList(String pkgId) {
        return socketSystemDao.selectScheduleAdminList(pkgId);
    }

    public void saveSchedule(ScheduleVo dto, boolean create) {
        if (isBlank(dto.getPkgId())
                || isBlank(dto.getSchId())
                || isBlank(dto.getBzMethod())
                || dto.getSchJob() <= 0
                || !Arrays.asList("SEC", "MIN", "HOUR").contains(dto.getSchJobType())
                || !Arrays.asList("Y", "N").contains(dto.getUseYn())) {
            throw new IllegalArgumentException("필수 항목과 주기(양의 정수)를 확인하세요.");
        }
        int count = create ? socketSystemDao.insertSchedule(dto) : socketSystemDao.updateSchedule(dto);
        if (count == 0) {
            throw new IllegalStateException(create ? "이미 존재하는 스케줄 ID입니다." : "스케줄이 없습니다. 다시 조회하세요.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.codePoints().allMatch(Character::isWhitespace);
    }

    public void deleteSchedule(ScheduleVo dto) {
        if (socketSystemDao.deleteSchedule(dto) == 0) {
            throw new IllegalStateException("스케줄이 없습니다. 다시 조회하세요.");
        }
    }

    // ── Socket Detail CRUD ────────────────────────────────────

    public List<Map<String, Object>> selectSkList(String loopGrp) {
        Map<String, Object> param = new HashMap<>();
        param.put("LOOP_GRP", loopGrp);
        param.put("ROWS", 9999);
        param.put("BEGIN_ROW", 0);
        return socketSystemDao.selectSkList(param);
    }

    public void mergeSocket(Map<String, Object> dto) {
        socketSystemDao.mergeSocket(dto);
    }

    public void deleteSocket(List<Map<String, Object>> list) {
        socketSystemDao.deleteSocket(list);
    }

    public List<SocketMsgBodyVo> selectMsgBodyList(String dto){
        List<SocketMsgBodyVo> msgList =  socketSystemDao.selectMsgBodyList(dto);
        for (SocketMsgBodyVo body : msgList) {
             body.setMsgDt(socketSystemDao.selectMsgBodyDtList(body.getMsgId()));
//             logger.info("selectMsgBodyList ::  body ={}, size={}",body.getMsgId(),body.getMsgBodyList().size());
        }
        return msgList;
    }

}
