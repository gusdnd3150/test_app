package com.workhelper.api.socket.protocol.message.codec.lsMsg;


import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.function.Function;

public class LsXgtPacket {

    // XGT 응답 커맨드 코드 (Little-Endian: wire상 [0x55,0x00] = 0x0055)
    private static final int CMD_READ_RESP  = 0x0055;
    private static final int CMD_WRITE_RESP = 0x0059;

    private static final Map<Integer, Function<byte[], ReciveDto>> parseFrame = new HashMap<>();
    static {
        parseFrame.put(CMD_READ_RESP,  LsXgtPacket::responseReadFrame);  // READ 응답 처리
        parseFrame.put(CMD_WRITE_RESP, LsXgtPacket::responseWriteFrame); // WRITE 응답 처리
    }


    public static ReciveDto getResponseData(byte[] resBytes) {
        // 헤더 20바이트 + 커맨드 2바이트 = 최소 22바이트 필요
        if (resBytes == null || resBytes.length < 22) return null;
        // 커맨드 코드: offset 20~21 (Little-Endian)
        int mid = (resBytes[20] & 0xFF) | ((resBytes[21] & 0xFF) << 8);
        Function<byte[], ReciveDto> func = parseFrame.get(mid);
        if (func != null) {
            return func.apply(resBytes);
        }
        return null;
    }

    // READ 응답 파싱
    // [header 20bytes] [cmd 2] [dataType 2] [reserved 2] [errorCode 2] [blockCnt 2]
    // blockCnt 만큼 반복: [dataLen 2] [data N]
    public static LsResponseDto responseReadFrame(byte[] resBytes) {
        short invokeId  = bytesToShort(resBytes, 14);
        int   errorCode = (resBytes[26] & 0xFF) | ((resBytes[27] & 0xFF) << 8);
        if (errorCode != 0) {
            return new LsResponseDto(invokeId, errorCode);
        }

        // blockCount(2bytes) 이후 단일 블록 파싱 (block = 1 고정)
        if (resBytes.length < 32) {
            return new LsResponseDto(invokeId, -1); // 데이터 길이 부족
        }
        int    dataLen = (resBytes[30] & 0xFF) | ((resBytes[31] & 0xFF) << 8);
        if (resBytes.length < 32 + dataLen) {
            return new LsResponseDto(invokeId, -1); // 데이터 길이 부족
        }
        byte[] data    = Arrays.copyOfRange(resBytes, 32, 32 + dataLen);

        return new LsResponseDto(invokeId, errorCode, data);
    }

    // WRITE 응답 파싱
    // [header 20bytes] [cmd 2] [dataType 2] [reserved 2] [errorCode 2]
    public static LsResponseDto responseWriteFrame(byte[] resBytes) {
        short invokeId  = bytesToShort(resBytes, 14);
        int   errorCode = (resBytes[26] & 0xFF) | ((resBytes[27] & 0xFF) << 8);
        return new LsResponseDto(invokeId, errorCode);
    }

    // 연속읽기 요청 패킷
    public static SendDto readReqFrame(String targetAddr, int invokeId, int length) throws IOException {
        SendDto send = new SendDto();
        short addrLen      = (short) targetAddr.length();
        short reqBodyLength = (short) (12 + addrLen);
        short reqInvokeId  = (short) invokeId;
        short reqLength    = (short) length;
        short blockCnt     = 1;
        try(ByteArrayOutputStream outBuf = new ByteArrayOutputStream()) {
            // 헤더
            outBuf.write("LSIS-XGT".getBytes());
            outBuf.write(new byte[]{0x00, 0x00});
            outBuf.write(new byte[]{0x00, 0x00});
            outBuf.write(new byte[]{0x00});
            outBuf.write(new byte[]{0x33});
            outBuf.write(SocketUtility.toBytesLE(reqInvokeId));
            outBuf.write(SocketUtility.toBytesLE(reqBodyLength));
            outBuf.write(new byte[]{0x00});
            outBuf.write(new byte[]{0x00});
            // 바디
            outBuf.write(new byte[]{0x54, 0x00}); // command (READ)
            outBuf.write(new byte[]{0x14, 0x00}); // data type (BLOCK:연속읽기)
            outBuf.write(new byte[]{0x00, 0x00}); // reserved
            outBuf.write(SocketUtility.toBytesLE(blockCnt));  // block count
            outBuf.write(SocketUtility.toBytesLE(addrLen));   // variable length
            outBuf.write(targetAddr.getBytes());   // variable name
            outBuf.write(SocketUtility.toBytesLE(reqLength)); // request length
            send.setParameter("READ");
            send.setTotalBytes(outBuf.toByteArray());
            return send;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // 연속쓰기 요청 패킷
    public static SendDto writeReqFrame(String targetAddr, int invokeId, byte[] data) throws IOException {
        SendDto send = new SendDto();

        short addrLen       = (short) targetAddr.length();
        short dataLen       = (short) data.length;
        short reqBodyLength = (short) (12 + addrLen + dataLen);
        short reqInvokeId   = (short) invokeId;
        short blockCnt      = 1;
        try (ByteArrayOutputStream outBuf = new ByteArrayOutputStream()){
            // 헤더
            outBuf.write("LSIS-XGT".getBytes());
            outBuf.write(new byte[]{0x00, 0x00});
            outBuf.write(new byte[]{0x00, 0x00});
            outBuf.write(new byte[]{0x00});
            outBuf.write(new byte[]{0x33});
            outBuf.write(SocketUtility.toBytesLE(reqInvokeId));
            outBuf.write(SocketUtility.toBytesLE(reqBodyLength));
            outBuf.write(new byte[]{0x00});
            outBuf.write(new byte[]{0x00});
            // 바디
            outBuf.write(new byte[]{0x58, 0x00}); // command (WRITE)
            outBuf.write(new byte[]{0x14, 0x00}); // data type (BLOCK:연속쓰기)
            outBuf.write(new byte[]{0x00, 0x00}); // reserved
            outBuf.write(SocketUtility.toBytesLE(blockCnt));  // block count
            outBuf.write(SocketUtility.toBytesLE(addrLen));   // variable length
            outBuf.write(targetAddr.getBytes());   // variable name
            outBuf.write(SocketUtility.toBytesLE(dataLen));   // data length
            outBuf.write(data);                    // data
            send.setParameter("WRITE");
            send.setTotalBytes(outBuf.toByteArray());
            return send;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    private static short bytesToShort(byte[] bytes, int offset) {
        return (short) ((bytes[offset] & 0xFF) | ((bytes[offset + 1] & 0xFF) << 8));
    }
}