package com.workhelper.api.socket.protocol.message.codec.mcMsg;

import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Mitsubishi MELSEC MC 프로토콜 3E 프레임 (바이너리 모드) 패킷 처리
 *
 * 요청 프레임 구조:
 * [Subheader 2][Network# 1][PC# 1][IO# 2][Station# 1][DataLen 2][Timer 2][Command 2][Subcommand 2][Data...]
 *  50 00         00           FF     FF 03   00           xx xx     xx xx   xx xx      xx xx
 *
 * 응답 프레임 구조:
 * [Subheader 2][Network# 1][PC# 1][IO# 2][Station# 1][DataLen 2][EndCode 2][Data...]
 *  D0 00         00           FF     FF 03   00           xx xx    00 00
 */
public class McPacket {

    // 3E 프레임 서브헤더
    private static final byte[] REQ_SUBHEADER = {0x50, 0x00};
    private static final int    RES_SUBHEADER  = 0xD0;

    // 고정 헤더 필드 (자국 통신)
    private static final byte[] FIXED_ROUTE = {
        0x00,              // 네트워크 번호: 자국
        (byte) 0xFF,       // PC 번호: 자국
        (byte) 0xFF, 0x03, // 요청선 I/O 번호: 자국 CPU
        0x00               // 국번: 자국
    };

    // 커맨드 코드
    private static final int CMD_READ  = 0x0401; // 배치 읽기
    private static final int CMD_WRITE = 0x1401; // 배치 쓰기

    // 디바이스 코드 (바이너리 모드)
    private static final Map<String, Integer> DEVICE_CODE = new HashMap<>();
    static {
        DEVICE_CODE.put("D",  0xA8); // 데이터 레지스터
        DEVICE_CODE.put("M",  0xB4); // 내부 릴레이
        DEVICE_CODE.put("X",  0x9C); // 입력 릴레이
        DEVICE_CODE.put("Y",  0x9D); // 출력 릴레이
        DEVICE_CODE.put("W",  0xB5); // 링크 레지스터
        DEVICE_CODE.put("L",  0xB6); // 래치 릴레이
        DEVICE_CODE.put("R",  0xAF); // 파일 레지스터
        DEVICE_CODE.put("ZR", 0xB0); // 파일 레지스터 ZR
    }

    /**
     * 응답 프레임 파싱
     * 헤더 9바이트: [Subheader 2][Network 1][PC 1][IO 2][Station 1][DataLen 2]
     * 이후:         [EndCode 2][Data...]
     */
    public static ReciveDto getResponseData(byte[] resBytes) {
        if (resBytes == null || resBytes.length < 11) return null;
        if ((resBytes[0] & 0xFF) != RES_SUBHEADER || resBytes[1] != 0x00) return null;

        int dataLen = (resBytes[7] & 0xFF) | ((resBytes[8] & 0xFF) << 8);
        int endCode = (resBytes[9] & 0xFF) | ((resBytes[10] & 0xFF) << 8);

        if (endCode != 0) {
            return new McResponseDto(endCode);
        }

        // DataLen 에서 EndCode 2바이트를 뺀 나머지가 실제 데이터
        int payloadLen = dataLen - 2;
        if (payloadLen < 0 || resBytes.length < 11 + payloadLen) {
            return new McResponseDto(-1);
        }

        byte[] data = Arrays.copyOfRange(resBytes, 11, 11 + payloadLen);
        return new McResponseDto(endCode, data);
    }

    /**
     * 연속읽기 요청 프레임 (워드 단위)
     * addr 형식: "D100", "M200", "ZR1000" 등
     */
    public static SendDto readReqFrame(String addr, int readCnt) throws Exception {
        SendDto send = new SendDto();
        DeviceAddr dev = parseAddr(addr);

        // 데이터 길이 = 타이머(2) + 커맨드(2) + 서브커맨드(2) + 디바이스번호(3) + 디바이스코드(1) + 점수(2) = 12
        short dataLen = 12;

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            out.write(REQ_SUBHEADER);
            out.write(FIXED_ROUTE);
            out.write(SocketUtility.toBytesLE(dataLen));
            out.write(SocketUtility.toBytesLE((short) 0x0004));        // 모니터링 타이머: 400ms
            out.write(SocketUtility.toBytesLE((short) CMD_READ));
            out.write(SocketUtility.toBytesLE((short) 0x0000));        // 서브커맨드: 워드 단위
            out.write(SocketUtility.int3LE(dev.number));             // 선두 디바이스 번호 (3바이트 LE)
            out.write((byte) dev.code);                // 디바이스 코드
            out.write(SocketUtility.toBytesLE((short) readCnt));       // 읽을 워드 수
            send.setParameter("READ");
            send.setTotalBytes(out.toByteArray());
            return send;
        }
    }

    /**
     * 연속쓰기 요청 프레임 (워드 단위)
     */
    public static SendDto writeReqFrame(String addr, byte[] data) throws Exception {
        SendDto send = new SendDto();
        DeviceAddr dev = parseAddr(addr);
        short wordCnt = (short) (data.length / 2);

        // 데이터 길이 = 타이머(2) + 커맨드(2) + 서브커맨드(2) + 디바이스번호(3) + 디바이스코드(1) + 점수(2) + 데이터(N)
        short dataLen = (short) (12 + data.length);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            out.write(REQ_SUBHEADER);
            out.write(FIXED_ROUTE);
            out.write(SocketUtility.toBytesLE((short) dataLen));
            out.write(SocketUtility.toBytesLE((short) 0x0004));        // 모니터링 타이머
            out.write(SocketUtility.toBytesLE((short) CMD_WRITE));
            out.write(SocketUtility.toBytesLE((short) 0x0000));        // 서브커맨드: 워드 단위
            out.write(SocketUtility.int3LE(dev.number));
            out.write((byte) dev.code);
            out.write(SocketUtility.toBytesLE((short) wordCnt));
            out.write(data);
            send.setParameter("WRITE");
            send.setTotalBytes(out.toByteArray());
            return send;
        }
    }

    /**
     * "D100" → DeviceAddr{code=0xA8, number=100}
     * "ZR1000" → DeviceAddr{code=0xB0, number=1000}
     */
    private static DeviceAddr parseAddr(String addr) {
        // 2글자 디바이스 코드 먼저 확인 (ZR 등)
        if (addr.length() > 2) {
            String twoChar = addr.substring(0, 2).toUpperCase();
            if (DEVICE_CODE.containsKey(twoChar)) {
                return new DeviceAddr(DEVICE_CODE.get(twoChar), Integer.parseInt(addr.substring(2)));
            }
        }
        String devType = addr.substring(0, 1).toUpperCase();
        int    number  = Integer.parseInt(addr.substring(1));
        int    code    = DEVICE_CODE.getOrDefault(devType, 0xA8); // 기본값: D 레지스터
        return new DeviceAddr(code, number);
    }

    private static class DeviceAddr {
        final int code;
        final int number;
        DeviceAddr(int code, int number) { this.code = code; this.number = number; }
    }

}