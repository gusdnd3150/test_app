package com.workhelper.api.socket.dto;

import lombok.Getter;

@Getter
public class Snapshot {

    private final byte[] data;
    private final long updDt;

    Snapshot(byte[] data, long updDt) {
        this.data = data;
        this.updDt = updDt;
    }
}
