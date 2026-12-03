package com.workhelper.api.socket.protocol.http.client.dto;


import com.fasterxml.jackson.databind.JsonNode;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.http.ContentTypes;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpResponseStatus;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@ToString(callSuper = true)
public class ResponseHttpDto extends ReciveDto {
    String method;
    int responseCode;
    ContentTypes contentType;
    JsonNode json;
    FullHttpResponse response;
}
