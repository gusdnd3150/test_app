package com.workhelper.api.socket.protocol.message.codec.lsMsg;

import com.workhelper.api.socket.dto.ReciveDto;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString(callSuper = true)
public class LsResponseDto extends ReciveDto {

     final short invokeId;
     final int   errorCode;
     final boolean success;

    public LsResponseDto(short invokeId, int errorCode, byte[] data) {
        this.invokeId   = invokeId;
        this.errorCode  = errorCode;
        this.success    = (errorCode == 0);
        super.setTotalBytes(data);
        super.setMsgKeyType("LENGTH_PLC");
        super.setMsgLength(data.length);
        super.setMsgKeyVal(data.length);
    }

    /** 에러 응답용 생성자 */
    public LsResponseDto(short invokeId, int errorCode) {
        this.invokeId   = invokeId;
        this.errorCode  = errorCode;
        this.success    = (errorCode == 0);
    }
}
