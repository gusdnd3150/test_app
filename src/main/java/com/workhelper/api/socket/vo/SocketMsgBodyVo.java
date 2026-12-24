package com.workhelper.api.socket.vo;


import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Getter
@Setter
@ToString
@Builder
public class SocketMsgBodyVo {

    String msgId, msgKeyType, msgKeyVal, msgDesc, msgKeyLength;

    @Builder.Default
    List<SocketMsgBodyDtVo> msgBodyList = new CopyOnWriteArrayList<>();

    public void setMsgDt(List<SocketMsgBodyDtVo> msgBodyList) {
        this.msgBodyList = msgBodyList;
    }

    public int getTotalBodyLengh() {
        return msgBodyList.stream().mapToInt(value -> value.getValLen()).sum();
    }


    public Object getMsgRealKeyValue() {
        if (msgKeyVal == null || msgKeyType == null) {
            return null;
        }
        String type = msgKeyType;
        String value = msgKeyVal;

        try {
            switch (type) {

                case "STRING":
                case "GET":
                case "POST":
                case "PUT":
                case "DELETE":
                    return value;

                case "INT":
                case "INT_LE":
                case "LENGTH":
                case "LENGTH_PLC":
                    return Integer.parseInt(value);

                case "SHORT":
                case "SHORT_LE":
                    return Short.parseShort(value);

                case "DOUBLE":
                case "DOUBLE_LE":
                    return Double.parseDouble(value);

                case "BYTE":
                    return (byte) Integer.parseInt(value.substring(2), 16);

                case "BYTES":
                    String[] parts = value.split("\\s+"); // 공백 기준 split
                    byte[] bytes = new byte[parts.length];

                    for (int i = 0; i < parts.length; i++) {
                        String part = parts[i].replace("0x", "");  // "0x" 제거
                        bytes[i] = (byte) Integer.parseInt(part, 16); // 16진수 파싱
                    }
                    return bytes;

                case "LONG":
                    return Long.parseLong(value);

                case "FLOAT":
                case "FLOAT_LE":
                    return Float.parseFloat(value);

                default:
                    return value; // 기본은 STRING 처리
            }

        } catch (Exception e) {
            // 파싱 실패 시 예외 대신 원본 문자열을 반환
            return value;
        }
    }


}
