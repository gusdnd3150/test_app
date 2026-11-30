package com.workhelper.api.socket.protocol.http.client.dto;

import io.netty.channel.Channel;

public class PooledConnection {

    private final Channel channel;

    /**
     * 현재 비즈니스 요청 처리 중인지
     */
    private boolean busy;

    public PooledConnection(Channel channel) {
        this.channel = channel;
    }

    public Channel getChannel() {
        return channel;
    }

    public boolean isBusy() {
        return busy;
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
    }
}
