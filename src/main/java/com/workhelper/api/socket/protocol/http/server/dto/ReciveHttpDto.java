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
    String contentType; // json,form,multipart
    String path; //
    JsonNode json;
    boolean keepAlive;
}
