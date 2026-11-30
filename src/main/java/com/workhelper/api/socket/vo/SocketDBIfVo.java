package com.workhelper.api.socket.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class SocketDBIfVo {

    private String pkgId;
    private String dbAlias;
    private String dbType;
    private String host;
    private int port;
    private String sid;
    private String username;
    private String password;
    private String keepMode; // DB 연결 유지 플래그 , KEEP:연결유지, EVENT:이벤트성
}
