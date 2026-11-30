package com.workhelper.api.socket.protocol.message.codec.mcMsg;

import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Mitsubishi MELSEC MC 프로토콜 3E 프레임 (ASCII 모드) 패킷 처리
 *
 * 요청 프레임 구조 (모든 값은 ASCII 문자열):
 * [Subheader 4]["5000"][Network# 2]["00"][PC# 2]["FF"][IO# 4]["03FF"][Station# 2]["00"]
 * [DataLen 4]["0018"][Timer 4]["0004"][Command 4]["0401"][Subcommand 4]["0000"]
 * [DeviceNum 6]["000064"][DeviceCode 2]["D*"][PointCount 4]["0003"]
 *
 * 응답 프레임 구조:
 * [Subheader 4]["D000"][Network# 2][PC# 2][IO# 4][Station# 2][DataLen 4][EndCode 4]["0000"][Data n*4]
 *
 * 헤더 고정 크기: 4+2+2+4+2+4 = 18 chars (bytes)
 * DataLen: EndCode(4) + 데이터(n*4) 포함 길이
 */
public class McAsciiPacket {

    // 3E ASCII 서브헤더
    private static final String REQ_SUBHEADER = "5000";
    private static final String RES_SUBHEADER = "D000";

    // 고정 헤더 필드 (자국 통신)
    private static final String FIXED_ROUTE = "00"    // 네트워크 번호
                                            + "FF"    // PC 번호
                                            + "03FF"  // I/O 번호
                                            + "00";   // 국번

    // 커맨드 코드
    private static final String CMD_READ  = "0401";
    private static final String CMD_WRITE = "1401";

    // 디바이스 코드 (ASCII 모드 2자리)
    private static final Map<String, String> DEVICE_CODE = new HashMap<>();
    static {
        DEVICE_CODE.put("D",  "D*"); // 데이터 레지스터
        DEVICE_CODE.put("M",  "M*"); // 내부 릴레이
        DEVICE_CODE.put("X",  "X*"); // 입력 릴레이
        DEVICE_CODE.put("Y",  "Y*"); // 출력 릴레이
        DEVICE_CODE.put("W",  "W*"); // 링크 레지스터
        DEVICE_CODE.put("L",  "L*"); // 래치 릴레이
        DEVICE_CODE.put("R",  "R*"); // 파일 레지스터
        DEVICE_CODE.put("ZR", "ZR"); // 파일 레지스터 ZR
    }

    /**
     * 응답 프레임 파싱
     * 헤더 18 bytes: [Subheader 4][Network 2][PC 2][IO 4][Station 2][DataLen 4]
     * 이후: [EndCode 4][Data n*4]
     */
    public static ReciveDto getResponseData(byte[] resBytes) {
        if (resBytes == null || resBytes.length < 22) return null; // 헤더18 + EndCode4 최소
        String header = new String(resBytes, 0, 4);
        if (!RES_SUBHEADER.equals(header)) return null;

        int dataLen = Integer.parseInt(new String(resBytes, 14, 4), 16);
        int endCode = Integer.parseInt(new String(resBytes, 18, 4), 16);

        if (endCode != 0) {
            return new McResponseDto(endCode);
        }

        // DataLen 에서 EndCode 4chars를 뺀 나머지가 실제 데이터
        int payloadLen = dataLen - 4;
        if (payloadLen < 0 || resBytes.length < 22 + payloadLen) {
            return new McResponseDto(-1);
        }

        byte[] data = Arrays.copyOfRange(resBytes, 22, 22 + payloadLen);
        return new McResponseDto(endCode, data);
    }

    /**
     * 연속읽기 요청 프레임 (워드 단위)
     * addr 형식: "D100", "M200", "ZR1000" 등
     */
    public static SendDto readReqFrame(String addr, int readCnt) {
        SendDto send = new SendDto();
        DeviceAddr dev = parseAddr(addr);

        // DataLen = Timer(4)+Command(4)+Subcommand(4)+DeviceNum(6)+DeviceCode(2)+PointCount(4) = 24 = 0x18
        String dataLen    = String.format("%04X", 24);
        String deviceNum  = String.format("%06X", dev.number);
        String pointCount = String.format("%04X", readCnt);

        String frame = REQ_SUBHEADER
                + FIXED_ROUTE
                + dataLen
                + "0004"       // 모니터링 타이머: 250ms * 4 = 1초
                + CMD_READ
                + "0000"       // 서브커맨드: 워드 단위
                + dev.code
                + deviceNum
                + pointCount;

        send.setParameter("READ");
        send.setTotalBytes(frame.getBytes());
        return send;
    }

    /**
     * 연속쓰기 요청 프레임 (워드 단위)
     * data: 바이너리 바이트 배열 (2바이트 = 1워드)
     */
    public static SendDto writeReqFrame(String addr, byte[] data) {
        SendDto send = new SendDto();
        DeviceAddr dev = parseAddr(addr);

        int wordCnt = data.length / 2;

        // 워드 데이터를 ASCII hex 문자열로 변환 (각 워드 = 4자리 ASCII)
        StringBuilder dataAscii = new StringBuilder();
        for (int i = 0; i < data.length - 1; i += 2) {
            int word = ((data[i] & 0xFF)) | ((data[i + 1] & 0xFF) << 8); // Little-Endian
            dataAscii.append(String.format("%04X", word));
        }

        // DataLen = Timer(4)+Command(4)+Subcommand(4)+DeviceNum(6)+DeviceCode(2)+WordCount(4)+Data(wordCnt*4)
        int dataLenVal = 24 + wordCnt * 4;
        String dataLen   = String.format("%04X", dataLenVal);
        String deviceNum = String.format("%06X", dev.number);
        String wordCount = String.format("%04X", wordCnt);

        String frame = REQ_SUBHEADER
                + FIXED_ROUTE
                + dataLen
                + "0004"       // 모니터링 타이머
                + CMD_WRITE
                + "0000"       // 서브커맨드: 워드 단위
                + dev.code
                + deviceNum
                + wordCount
                + dataAscii.toString();

        send.setParameter("WRITE");
        send.setTotalBytes(frame.getBytes());
        return send;
    }

    /**
     * "D100" → DeviceAddr{code="D*", number=100}
     * "ZR1000" → DeviceAddr{code="ZR", number=1000}
     */
    private static DeviceAddr parseAddr(String addr) {
        if (addr.length() > 2) {
            String twoChar = addr.substring(0, 2).toUpperCase();
            if (DEVICE_CODE.containsKey(twoChar)) {
                return new DeviceAddr(DEVICE_CODE.get(twoChar), Integer.parseInt(addr.substring(2)));
            }
        }
        String devType = addr.substring(0, 1).toUpperCase();
        int    number  = Integer.parseInt(addr.substring(1));
        String code    = DEVICE_CODE.getOrDefault(devType, "D*");
        return new DeviceAddr(code, number);
    }

    private static class DeviceAddr {
        final String code;
        final int    number;
        DeviceAddr(String code, int number) { this.code = code; this.number = number; }
    }
}