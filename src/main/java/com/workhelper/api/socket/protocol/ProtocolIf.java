package com.workhelper.api.socket.protocol;

import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.channel.EventLoopGroup;

import java.util.List;

public interface ProtocolIf {

    // 루프 소켓 전체 시작
    public void startLoopGrp();

    // 루프 소켓 전체 스탑
    public String stopLoopGrp();

    // 이벤트 소켓의 전송 처리
    public void sendMsg(SendDto sendDto);
    public void sendMsg(String skId, SendDto sendDto);

    // 이벤트 루프 취득
    public List<EventLoopGroup> getEventLoopGroup();

    // todo 삭제예정
    public SocketVo getSocketVo(String skId);

    // 루프 그룹에 신규 하위 소켓을 추가 (즉시 시작x)
    public boolean addSocket(SocketVo socket);

    // 특정 소켓 시작
    public boolean startTargetSocket(String skId);

    // 특정 소켓 종료
    public boolean stopTargetSocket(String skId) throws Exception;
}
