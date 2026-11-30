package com.workhelper.api.socket.vo;


import com.workhelper.api.model.SMap;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
public class SocketPlcAddrVo {

    String pkgId;
    String skId;
    String alias;
    String addr;
    int readCnt;
    int invokeId;
    String dataTy;
    String bzClass;
    String bzMethod;
    byte[] bodyBytes;
    SMap<String,Object> data = new SMap<>();
}
