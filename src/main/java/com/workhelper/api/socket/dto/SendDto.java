package com.workhelper.api.socket.dto;


import com.workhelper.api.model.SMap;
import io.netty.channel.Channel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@ToString(callSuper = true)
public class SendDto {

    String msgId;
    byte[] totalBytes;
    String parameter;
    SMap<String,Object> data = new SMap<>();
}
