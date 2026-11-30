package com.workhelper.api.socket.protocol;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.http.client.HttpEventClientManager;
import com.workhelper.api.socket.protocol.http.server.HttpKeepServerManager;
import com.workhelper.api.socket.protocol.lsFenet.LsPlcClientManager;
import com.workhelper.api.socket.protocol.mitsubishi.McPlcClientManager;
import com.workhelper.api.socket.protocol.mitsubishi.McAsciiPlcClientManager;
import com.workhelper.api.socket.protocol.tcp.TcpClientManager;
import com.workhelper.api.socket.protocol.tcp.TcpEventClientManager;
import com.workhelper.api.socket.protocol.tcp.TcpServerManager;
import com.workhelper.api.socket.protocol.udp.UdpClientManager;
import com.workhelper.api.socket.protocol.udp.UdpServerManager;
import com.workhelper.api.socket.protocol.websk.WebSkClientManager;
import com.workhelper.api.socket.protocol.websk.WebSkServerManager;
import com.workhelper.api.socket.vo.SocketLoopVo;
import io.netty.channel.EventLoopGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The type Protocol.
 */
public class Protocol {


    /**
     * The Logger.
     */
    @JsonIgnore
    Logger logger = LoggerFactory.getLogger(Protocol.class);

    /**
     * The Loop.
     */
    final SocketLoopVo loop;
    /**
     * The Protocol.
     */
    final ProtocolIf protocol;

    /**
     * Instantiates a new Protocol.
     *
     * @param socketLoopVo the socket loop vo
     */
    public Protocol(SocketLoopVo socketLoopVo) {
        ProtocolFactory factory = new ProtocolFactory();
        this.loop = socketLoopVo;

        String skType = this.loop.getSocketTy();
        String connType = this.loop.getConnType();
        String role = this.loop.getEndPointRole();
        String key = skType + "_" + connType + "_" + role; // TCP_KEEP_SERVER 형태
        ProtocolIf protocol = factory.createProtocol(key, this.loop);

        //Function<SocketLoopVo, ProtocolIf> factory = PROTOCOL_FACTORY.get(key);
        if (protocol != null) {
            this.protocol = protocol;
        } else {
            this.protocol = null;
            logger.info("setProtocol [protocol missing] :: {} has no protocol", key);
        }
    }

    /**
     * Gets loop info.
     *
     * @return the loop info
     */
    public SocketLoopVo getLoopInfo() {
        return loop;
    }

    /**
     * Start loop grp.
     */
    public void startLoopGrp() {
        protocol.startLoopGrp();
    }

    /**
     * loop group 을 종료합니다.
     *
     * @return the string
     */
    public String stopLoopGrp() {
        return protocol.stopLoopGrp();
    }


    /**
     * Send event socket.
     *
     * @param sendDto the send dto (only use event socekt)
     */
    public void sendEventSocket(SendDto sendDto) {
        sendEventSocket(null, sendDto);
    }

    /**
     * Send event socket.
     *
     * @param sendDto the send dto (only use event socekt)
     */
    public void sendEventSocket(String skId, SendDto sendDto) {
        protocol.sendMsg(skId, sendDto);
    }

    /**
     * Gets loop grp.
     *
     * @return the loop grp
     */
    public List<EventLoopGroup> getLoopGrp() {
        // 클라이언트는 하나, 서버의 경우 2개의 loop가 반환될 수 있음.
        List<EventLoopGroup> eventLoopGroups = new ArrayList<>(protocol.getEventLoopGroup());
        return eventLoopGroups;
    }

    public ProtocolIf getProtocol() {
        return protocol;
    }

}
