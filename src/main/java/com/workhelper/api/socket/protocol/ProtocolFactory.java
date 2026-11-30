package com.workhelper.api.socket.protocol;

import com.workhelper.api.socket.protocol.http.client.HttpEventClientManager;
import com.workhelper.api.socket.protocol.http.server.HttpKeepServerManager;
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
    }

    public ProtocolIf createProtocol(String protocol, SocketLoopVo loop) {
        return PROTOCOL_FACTORY.get(protocol).apply(loop);
    }
}
