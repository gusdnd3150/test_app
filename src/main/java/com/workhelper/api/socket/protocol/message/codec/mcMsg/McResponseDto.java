package com.workhelper.api.socket.protocol.message.codec.mcMsg;

import com.workhelper.api.socket.dto.ReciveDto;
import lombok.Getter;
import lombok.ToString;

import java.util.HashMap;
import java.util.Map;

@Getter
@ToString(callSuper = true)
public class McResponseDto extends ReciveDto {

    final int     endCode;
    final boolean success;
    final String  errorMessage;

    // MC 프로토콜 3E 프레임 에러코드 (MELSEC Communication Manual 기준)
    private static final Map<Integer, String> ERROR_MAP = new HashMap<>();
    static {
        ERROR_MAP.put(0x0000, "정상");
        ERROR_MAP.put(0xC050, "지정 디바이스에 접근 불가");
        ERROR_MAP.put(0xC051, "서브커맨드가 올바르지 않음");
        ERROR_MAP.put(0xC052, "디바이스 점수가 범위 외");
        ERROR_MAP.put(0xC053, "지정 디바이스 사용 불가");
        ERROR_MAP.put(0xC054, "요청 데이터 길이 초과");
        ERROR_MAP.put(0xC055, "데이터 길이 불일치");
        ERROR_MAP.put(0xC056, "요청 데이터 길이 오류");
        ERROR_MAP.put(0xC057, "ASCII/Binary 불일치");
        ERROR_MAP.put(0xC058, "서브커맨드 오류");
        ERROR_MAP.put(0xC059, "커맨드 오류");
        ERROR_MAP.put(0xC05A, "CPU 처리 중 (Busy)");
        ERROR_MAP.put(0xC05B, "CPU 처리 중 (Busy)");
        ERROR_MAP.put(0xC05C, "데이터 길이 오류");
        ERROR_MAP.put(0xC05D, "디바이스 오류");
        ERROR_MAP.put(0xC05E, "요청 범위 오류");
        ERROR_MAP.put(0xC05F, "요청 범위 오류");
        ERROR_MAP.put(0xC060, "요청 범위 초과");
        ERROR_MAP.put(0xC061, "대상 오류");
        ERROR_MAP.put(0x4000, "예약 국번 없음");
        ERROR_MAP.put(0xC200, "링크 오류");
        ERROR_MAP.put(  -1,   "응답 데이터 길이 부족 (내부 오류)");
    }

    public McResponseDto(int endCode, byte[] data) {
        this.endCode      = endCode;
        this.success      = (endCode == 0);
        this.errorMessage = ERROR_MAP.getOrDefault(endCode, "알 수 없는 오류 (0x" + Integer.toHexString(endCode) + ")");
        super.setTotalBytes(data);
        super.setMsgKeyType("LENGTH_PLC");
        super.setMsgLength(data.length);
        super.setMsgKeyVal(data.length);
    }

    /** 에러 응답용 생성자 */
    public McResponseDto(int endCode) {
        this.endCode      = endCode;
        this.success      = (endCode == 0);
        this.errorMessage = ERROR_MAP.getOrDefault(endCode, "알 수 없는 오류 (0x" + Integer.toHexString(endCode) + ")");
    }
}