package com.workhelper.api.socket.vo;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class SocketMsgBodyDtVo {

    String msgId;
    int msgDtOrd;
    String msgDtValId;
    String msgDtDesc;
    String valId;
    String valType;
    String defaultValue;
    int valLen;
}
