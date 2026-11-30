package com.workhelper.api.socket.protocol.common;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class ChannelTraffic {

    private final AtomicInteger bytesRead = new AtomicInteger(0);
    private final AtomicInteger bytesWritten = new AtomicInteger(0);

    public void addRead(int length) {
        bytesRead.addAndGet(length);
    }

    public void addWritten(int length) {
        bytesWritten.addAndGet(length);
    }

    public long getBytesRead() {
        return bytesRead.get();
    }

    public long getBytesWritten() {
        return bytesWritten.get();
    }

    public void reset() {
        bytesRead.set(0);
        bytesWritten.set(0);
    }
}

