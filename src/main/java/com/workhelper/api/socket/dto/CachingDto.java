package com.workhelper.api.socket.dto;
import lombok.Getter;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;


@Getter
public final class CachingDto {

    private volatile Snapshot current;

    public CachingDto(String data) {
        setData(data);
    }

    public void setData(String data) {
        current = new Snapshot(data, System.currentTimeMillis());
    }

    public Snapshot snapshot() {
        return current;
    }
    // Map<String,CachingDto> key로 해당 데이터의 변화를 보장하기위함
//    private final Map<String, CachingDto> cache = new ConcrrentHashMap<>();
//
//      저장시
//    cachingMap.compute(key, (k, dto) -> {
//                if (dto == null) {
//                    return new CachingDto(readData);
//                }
//                dto.setData(readData);
//                return dto;
//            });
}