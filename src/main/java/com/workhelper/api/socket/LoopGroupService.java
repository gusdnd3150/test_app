package com.workhelper.api.socket;

import com.workhelper.api.socket.protocol.Protocol;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.channel.Channel;
import io.netty.channel.EventLoopGroup;
import org.apache.ibatis.session.SqlSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class LoopGroupService {
    private final SqlSession sql;
    private final SocketSystemService sockets;
    private final TransactionTemplate transaction;

    @Autowired
    public LoopGroupService(@Qualifier("skSqlSessionTemplate") SqlSession sql, SocketSystemService sockets, @Qualifier("skTransactionManager") PlatformTransactionManager manager) {
        this.sql = sql;
        this.sockets = sockets;
        this.transaction = new TransactionTemplate(manager);
    }

    public List<Map<String, Object>> list(String pkgId) {
        return sql.selectList("loopGroup.list", pkgId);
    }

    public static Map<String, Object> key(String pkgId, String loopGrp) {
        Map<String, Object> key = new LinkedHashMap<>();
        key.put("PKG_ID", pkgId);
        key.put("LOOP_GRP", loopGrp);
        return key;
    }

    public static String text(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? "" : value.toString();
    }

    public static void requireStopped(String loopGrp) {
        Protocol protocol = SocketMain.protocolMap.get(loopGrp);
        if (protocol == null) return;
        SocketLoopVo loop = protocol.getLoopInfo();
        for (Channel channel : loop.getChannelGroup()) {
            if (channel.isOpen()) throw runningError();
        }
        synchronized (loop.getSocketDtoList()) {
            for (SocketVo socket : loop.getSocketDtoList()) {
                if (socket.getIsRunning()) throw runningError();
            }
        }
        // 채널이 없는 연결/재접속 대기와 종료 진행 중 상태도 차단한다.
        if (protocol.getProtocol() != null) {
            for (EventLoopGroup group : protocol.getLoopGrp()) {
                if (group != null && !group.isTerminated()) throw runningError();
            }
        }
    }

    private static IllegalStateException runningError() {
        return new IllegalStateException("하위 소켓이 구동 또는 종료 처리 중입니다. 루프그룹을 중지한 뒤 수정/삭제하세요.");
    }

    public void save(Map<String, Object> data, boolean create) {
        validate(data);
        synchronized (SocketMain.class) {
            String name = text(data, "LOOP_GRP");
            requireStopped(name);
            transaction.execute(status -> {
                if (create) {
                    int count = sql.selectOne("loopGroup.countName", data);
                    if (count != 0) throw new IllegalArgumentException("이미 존재하는 루프그룹 ID입니다.");
                    sql.insert("loopGroup.insert", data);
                } else {
                    requireSinglePackage(data);
                    if (sql.update("loopGroup.update", data) != 1) {
                        throw new IllegalStateException("수정 대상이 없습니다. 다시 조회하세요.");
                    }
                }
                return null;
            });
            SocketMain.protocolMap.remove(name);
        }
    }

    public void delete(String pkgId, String loopGrp) {
        Map<String, Object> data = key(pkgId, loopGrp);
        synchronized (SocketMain.class) {
            requireStopped(loopGrp);
            transaction.execute(status -> {
                requireSinglePackage(data);
                if (sql.selectOne("loopGroup.find", data) == null) {
                    throw new IllegalStateException("삭제 대상이 없습니다. 다시 조회하세요.");
                }
                sql.delete("loopGroup.deleteSockets", data);
                sql.delete("loopGroup.deleteEvents", data);
                sql.delete("loopGroup.deleteInputs", data);
                if (sql.delete("loopGroup.delete", data) != 1) {
                    throw new IllegalStateException("루프그룹 삭제에 실패했습니다.");
                }
                return null;
            });
            SocketMain.protocolMap.remove(loopGrp);
        }
    }

    private void requireSinglePackage(Map<String, Object> data) {
        int others = sql.selectOne("loopGroup.countOtherPackage", data);
        if (others > 0) {
            throw new IllegalStateException("다른 패키지에 같은 루프그룹 ID가 있어 하위 소켓을 구분할 수 없습니다.");
        }
    }

    public static void validate(Map<String, Object> data) {
        for (String field : Arrays.asList("PKG_ID", "LOOP_GRP", "SOCKET_TY", "CONN_TYPE", "END_POINT_ROLE")) {
            if (text(data, field).trim().isEmpty()) throw new IllegalArgumentException(field + "는 필수입니다.");
        }
        String protocolKey = text(data, "SOCKET_TY") + "_" + text(data, "CONN_TYPE") + "_" + text(data, "END_POINT_ROLE");

        //if (!Protocol.supports(protocolKey)) throw new IllegalArgumentException("지원하지 않는 프로토콜 조합입니다.");

        for (String field : Arrays.asList("USE_YN", "LOG_YN")) {
            if (!Arrays.asList("Y", "N").contains(text(data, field))) throw new IllegalArgumentException(field + "는 Y/N입니다.");
        }
        if (!Arrays.asList("INIT", "EVENT").contains(text(data, "LOAD_TYPE"))) {
            throw new IllegalArgumentException("로드 타입은 INIT/EVENT입니다.");
        }
        for (String field : Arrays.asList("LOOP_THR_CNT", "WK_THR_CNT", "MAX_LENG", "MIN_LENG")) {
            try {
                int value = Integer.parseInt(text(data, field));
                if (value < ("MIN_LENG".equals(field) ? 0 : 1)) throw new NumberFormatException();
                data.put(field, value);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(field + "의 정수 범위를 확인하세요.");
            }
        }
        if ((Integer) data.get("MIN_LENG") > (Integer) data.get("MAX_LENG")) {
            throw new IllegalArgumentException("최소 길이는 최대 길이보다 클 수 없습니다.");
        }
    }

    public void start(String pkgId, String name) {
        synchronized (SocketMain.class) {
            Map<String, Object> data = sql.selectOne("loopGroup.find", key(pkgId, name));
            if (data == null) throw new IllegalStateException("루프그룹이 없습니다.");
            if (!"Y".equals(text(data, "USE_YN"))) throw new IllegalStateException("사용 여부를 Y로 설정하세요.");
            requireStopped(name);
            validate(data);
            SocketLoopVo loop = new SocketLoopVo(pkgId, name, text(data, "END_POINT_ROLE"),
                    text(data, "SOCKET_TY"), text(data, "CONN_TYPE"), text(data, "HD_ID"),
                    (Integer) data.get("LOOP_THR_CNT"), text(data, "DELIMITER"),
                    (Integer) data.get("MAX_LENG"), (Integer) data.get("MIN_LENG"),
                    (Integer) data.get("WK_THR_CNT"), text(data, "HD_TYPE"),
                    text(data, "WEBSK_PATH"), text(data, "LOAD_TYPE"), text(data, "LOG_YN"));
            loop.setSocketDtoList(sockets.selectSocketDt(loop));
            loop.setInMsgList(sockets.selectInList(loop));
            loop.setHeaderList(sockets.selectheaderList(loop));
            loop.setEventList(sockets.selectSocketEvent(loop));
            Protocol protocol = new Protocol(loop);
            SocketMain.protocolMap.put(name, protocol);
            protocol.startLoopGrp();
        }
    }

    public void stop(String name) throws Exception {
        synchronized (SocketMain.class) {
            Protocol protocol = SocketMain.protocolMap.get(name);
            if (protocol == null || protocol.getProtocol() == null) return;
            List<EventLoopGroup> groups = protocol.getLoopGrp();
            String result = protocol.stopLoopGrp();
            if (!"STOPPED".equals(result) && !"STOPPING".equals(result)) {
                throw new IllegalStateException("루프그룹을 중지하지 못했습니다: " + result);
            }
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            for (EventLoopGroup group : groups) {
                if (group != null && !group.terminationFuture().await(Math.max(1, deadline - System.nanoTime()), TimeUnit.NANOSECONDS)) {
                    throw new IllegalStateException("중지가 아직 완료되지 않았습니다. 잠시 후 다시 중지하세요.");
                }
            }
            // 일부 PLC 매니저는 중지 시 새 이벤트 루프를 만들므로 유휴 자원도 종료한다.
            for (EventLoopGroup group : protocol.getLoopGrp()) {
                if (group != null && !group.isTerminated()) group.shutdownGracefully(0, 5, TimeUnit.SECONDS).sync();
            }
            synchronized (protocol.getLoopInfo().getSocketDtoList()) {
                for (SocketVo socket : protocol.getLoopInfo().getSocketDtoList()) socket.setIsRunning(false);
            }
            SocketMain.protocolMap.remove(name, protocol);
        }
    }
}
