package com.workhelper.api.socket.protocol.http.client.dto;


import com.workhelper.api.socket.dto.SendDto;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.HttpResponseStatus;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@ToString(callSuper = true)
public class RequestHttpDto extends SendDto {
    String method="GET"; // 기본은 GET
    String contentType="json"; // json , form
    FullHttpRequest request;
}
