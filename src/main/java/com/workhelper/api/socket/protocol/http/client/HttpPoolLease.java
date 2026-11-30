package com.workhelper.api.socket.protocol.http.client;

import io.netty.channel.Channel;
import io.netty.channel.pool.FixedChannelPool;
import io.netty.util.AttributeKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/** Returns each acquired channel to its original pool exactly once. */
final class HttpPoolLease {

    private static final Logger logger = LoggerFactory.getLogger(HttpPoolLease.class);
    private static final AttributeKey<HttpPoolLease> CURRENT =
            AttributeKey.valueOf(HttpPoolLease.class, "current");

    private final Channel channel;
    private final FixedChannelPool pool;
    private final AtomicBoolean released = new AtomicBoolean();

    private HttpPoolLease(Channel channel, FixedChannelPool pool) {
        this.channel = channel;
        this.pool = pool;
    }

    static HttpPoolLease acquired(Channel channel, FixedChannelPool pool) {
        HttpPoolLease lease = new HttpPoolLease(channel, pool);
        channel.attr(CURRENT).set(lease);
        return lease;
    }

    static void releaseOnce(Channel channel) {
        HttpPoolLease lease = channel.attr(CURRENT).get();
        if (lease != null) {
            lease.release(false);
        }
    }

    static void closeAndRelease(Channel channel) {
        HttpPoolLease lease = channel.attr(CURRENT).get();
        if (lease != null) {
            lease.closeAndRelease();
        } else {
            channel.close();
        }
    }

    void closeAndRelease() {
        release(true);
    }

    private void release(boolean close) {
        if (!released.compareAndSet(false, true)) {
            return;
        }
        channel.attr(CURRENT).compareAndSet(this, null);
        if (close) {
            // Do not return a connection with a potentially incomplete request.
            channel.close().addListener(future -> returnToPool());
        } else {
            returnToPool();
        }
    }

    private void returnToPool() {
        pool.release(channel).addListener(future -> {
            if (!future.isSuccess()) {
                logger.error("HTTP channel release fail :: channel={}", channel.id(), future.cause());
                channel.close();
            }
        });
    }
}
