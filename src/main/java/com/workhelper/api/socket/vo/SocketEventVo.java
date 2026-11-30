package com.workhelper.api.socket.vo;


import com.fasterxml.jackson.annotation.JsonIgnore;
import io.netty.channel.Channel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@ToString
@Getter
@Setter
public class SocketEventVo {

    private String pkgId;
    private String loopGrp;
    private String bzType;
    private String useYn;
    private String bzMethod;
    private int sec;

    @JsonIgnore
    Channel channel;

    public SocketEventVo() {}
    public SocketEventVo(SocketEventVo socketEventVo) {
        this.pkgId = socketEventVo.pkgId;
        this.loopGrp = socketEventVo.loopGrp;
        this.bzType = socketEventVo.bzType;
        this.useYn = socketEventVo.useYn;
        this.bzMethod = socketEventVo.bzMethod;
        this.sec = socketEventVo.sec;
    }

}
