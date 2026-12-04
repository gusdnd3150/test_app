package com.workhelper.api.socket.dto;

import lombok.Getter;

@Getter
public class Snapshot {

    private final String data;
    private final long updDt;

    Snapshot(String data, long updDt) {
        this.data = data;
        this.updDt = updDt;
    }
}
