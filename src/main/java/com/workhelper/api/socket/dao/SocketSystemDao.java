package com.workhelper.api.socket.dao;

import com.workhelper.api.socket.vo.*;
import org.apache.ibatis.session.SqlSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class SocketSystemDao {

    @Autowired
    @Qualifier("skSqlSessionTemplate")
    SqlSession sqlSession;

    public List<SocketLoopVo> selectSocket(String pkgId){
        return sqlSession.selectList("socketSystem.selectSocket", pkgId);
    }
    public List<SocketLoopVo> selectInitSocket(String pkgId){
        return sqlSession.selectList("socketSystem.selectInitSocket", pkgId);
    }
    public List<SocketVo> selectSocketDt(SocketLoopVo dto){
        return sqlSession.selectList("socketSystem.selectSocketDt", dto);
    }
    public List<SocketEventVo> selectSocketEvent(SocketLoopVo dto){
        return sqlSession.selectList("socketSystem.selectSocketEvent", dto);
    }
    public List<SocketInVo> selectInList(SocketLoopVo dto){
        return sqlSession.selectList("socketSystem.selectInList", dto);
    }
    public List<SocketMsgBodyVo> selectMsgBodyList(String dto){
        return sqlSession.selectList("socketSystem.selectMsgBodyList", dto);
    }
    public List<SocketMsgBodyDtVo> selectMsgBodyDtList(String dto){
        return sqlSession.selectList("socketSystem.selectMsgBodyDtList", dto);
    }
    public List<SocketHdVo> selectheaderList(SocketLoopVo dto){
        return sqlSession.selectList("socketSystem.selectheaderList", dto);
    }
    public List<SocketPlcAddrVo> selectPlcAddr(String pkgId){
        return sqlSession.selectList("socketSystem.selectPlcAddr", pkgId);
    }

    public List<ScheduleVo> selectScheduleList(String dto){
        return sqlSession.selectList("socketSystem.selectScheduleList", dto);
    }

    public List<ScheduleVo> selectScheduleAdminList(String pkgId) {
        return sqlSession.selectList("socketSystem.selectScheduleAdminList", pkgId);
    }

    public List<SysConfVo> selectConf(){
        return sqlSession.selectList("socketSystem.selectConf");
    }

    public int insertSchedule(ScheduleVo dto) {
        return sqlSession.insert("socketSystem.insertSchedule", dto);
    }

    public int updateSchedule(ScheduleVo dto) {
        return sqlSession.update("socketSystem.updateSchedule", dto);
    }

    public int deleteSchedule(ScheduleVo dto) {
        return sqlSession.delete("socketSystem.deleteSchedule", dto);
    }

    // ── Socket Detail CRUD ────────────────────────────────────

    public List<Map<String, Object>> selectSkList(Map<String, Object> param) {
        return sqlSession.selectList("socket.selectSk", param);
    }

    public int mergeSocket(Map<String, Object> dto) {
        return sqlSession.update("socket.mergeSocket", dto);
    }

    public int deleteSocket(List<Map<String, Object>> list) {
        return sqlSession.delete("socket.deleteSocket", list);
    }

}
