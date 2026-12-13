package com.workhelper.api.socket.vo;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Builder
public class SocketInVo {

    String pkgId
            , inLoopGrp
            ,inMsgId
            ,bzMethod
            ,msgKeyType
            ,msgKeyVal;
    int skInSeq;


    @JsonIgnore
    public Object getMsgVal(){
        try {
            if(msgKeyType.equals("STRING")){
                return msgKeyVal;

            }else if(msgKeyType.equals("LENGTH")){
                return Integer.parseInt(msgKeyVal);

            }else if(msgKeyType.equals("BYTE")){
                return Byte.parseByte(msgKeyVal);
            }

        } catch (Exception e) {
            return "null";
        }
        return null;
    }
}
