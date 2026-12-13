package com.workhelper.api.socket.vo;


import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Setter
@Getter
@ToString
@Builder
public class SocketHdVo {

    String hdId;
    String hdType;
    String hdName;
    int dtOrd;
    String dtId;
    String dtType;
    int dtLen;
    String dtName;
    String msgLenRelYn;
    String msgIdRelYn;
    String msgBodyLenRelYn;
    String defaultValue;
    String hasMid; // 해더에 MID가 없으면 아래 정보를 활용하여 패킷구분
    int midPos;
    int midLen;
    String midType;
}
