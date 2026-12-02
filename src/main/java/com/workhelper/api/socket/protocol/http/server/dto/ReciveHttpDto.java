package com.workhelper.api.socket.protocol.http.server.dto;


import com.fasterxml.jackson.databind.JsonNode;
import com.workhelper.api.socket.dto.ReciveDto;
import io.netty.handler.codec.http.FullHttpRequest;
import lombok.*;

@Setter
@Getter
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class ReciveHttpDto extends ReciveDto {
    String method; // GET
    String contentType; // json,form,multipart, application/x-www-form-urlencoded
    String path; //
    String uri; // 쿼리스트링 포함.
    JsonNode json; // 바디부분
    boolean keepAlive;
    FullHttpRequest request;
}
