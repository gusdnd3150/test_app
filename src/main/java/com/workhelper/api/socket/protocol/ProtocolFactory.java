package com.workhelper.api.socket.protocol;

import com.workhelper.api.socket.protocol.http.client.HttpEventClientManager;
import com.workhelper.api.socket.protocol.http.server.HttpKeepServerManager;
import com.workhelper.api.socket.protocol.lsFenet.LsPlcClientManager;
import com.workhelper.api.socket.protocol.mitsubishi.McAsciiPlcClientManager;
import com.workhelper.api.socket.protocol.mitsubishi.McPlcClientManager;
import com.workhelper.api.socket.protocol.tcp.TcpClientManager;
import com.workhelper.api.socket.protocol.tcp.TcpEventClientManager;
import com.workhelper.api.socket.protocol.tcp.TcpServerManager;
import com.workhelper.api.socket.protocol.udp.UdpClientManager;
import com.workhelper.api.socket.protocol.udp.UdpServerManager;
import com.workhelper.api.socket.protocol.websk.WebSkClientManager;
import com.workhelper.api.socket.protocol.websk.WebSkServerManager;
import com.workhelper.api.socket.vo.SocketLoopVo;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class ProtocolFactory {
    private final Map<String, Function<SocketLoopVo, ProtocolIf>> PROTOCOL_FACTORY = new HashMap<>();

    public ProtocolFactory() {
        PROTOCOL_FACTORY.put("TCP_KEEP_SERVER", TcpServerManager::new);
        PROTOCOL_FACTORY.put("TCP_KEEP_CLIENT", TcpClientManager::new);
        PROTOCOL_FACTORY.put("TCP_EVENT_CLIENT", TcpEventClientManager::new);
        PROTOCOL_FACTORY.put("UDP_KEEP_SERVER", UdpServerManager::new);
        PROTOCOL_FACTORY.put("UDP_KEEP_CLIENT", UdpClientManager::new);
        PROTOCOL_FACTORY.put("WEB_SOCKET_KEEP_SERVER", WebSkServerManager::new);
        PROTOCOL_FACTORY.put("WEB_SOCKET_KEEP_CLIENT", WebSkClientManager::new);
        PROTOCOL_FACTORY.put("HTTP_KEEP_SERVER", HttpKeepServerManager::new);
        PROTOCOL_FACTORY.put("HTTP_EVENT_CLIENT", HttpEventClientManager::new);
        PROTOCOL_FACTORY.put("HTTP_KEEP_GRPC_SERVER", HttpEventClientManager::new);
        // 아래는 추가 작업필요
        PROTOCOL_FACTORY.put("LS_PLC_KEEP_CLIENT", LsPlcClientManager::new); // LS XGT 프로토콜 처리
        PROTOCOL_FACTORY.put("MC_PLC_KEEP_CLIENT", McPlcClientManager::new);      // Mitsubishi MC 바이너리 모드 3E Frame word * 2
        PROTOCOL_FACTORY.put("MC_PLC_ASCII_KEEP_CLIENT", McAsciiPlcClientManager::new); // Mitsubishi MC ASCII 모드 3E Frame, word * 4
    }

    public ProtocolIf createProtocol(String protocol, SocketLoopVo loop) {
        return PROTOCOL_FACTORY.get(protocol).apply(loop);
    }
}
