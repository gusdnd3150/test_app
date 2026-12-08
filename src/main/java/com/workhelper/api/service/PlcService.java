package com.workhelper.api.service;

import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import io.netty.handler.codec.http.FullHttpResponse;

public interface PlcService {

    public FullHttpResponse logicRead(ReciveHttpDto dto);
    public FullHttpResponse logicWrite(ReciveHttpDto dto);
    public void mainCaching(ResponseHttpDto dto);
    public void subCaching(ResponseHttpDto dto);

    public void scheduleRequest();
}
