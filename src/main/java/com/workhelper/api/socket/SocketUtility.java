package com.workhelper.api.socket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.vo.SocketHdVo;
import com.workhelper.api.socket.vo.SocketMsgBodyDtVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.BindException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public class SocketUtility {

    private static final ByteOrder DEFAULT_ORDER = ByteOrder.BIG_ENDIAN;
    private static final Logger packetLog = LoggerFactory.getLogger("PACKET");
    static final ObjectMapper mapper = new ObjectMapper();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static Logger logger = LoggerFactory.getLogger(SocketUtility.class);

    public static String lpad(String str, int length, char padChar) {
        if (str == null) str = "";

        // 문자열이 원하는 길이보다 길면 앞에서 길이만큼만 자름
        if (str.length() > length) {
            return str.substring(str.length() - length); // 오른쪽 기준으로 자르기
        }

        // 패딩 추가
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length - str.length(); i++) {
            sb.append(padChar);
        }
        sb.append(str);

        return sb.toString();
    }


    public static String rpad(String str, int length, char padChar) {
        if (str == null) str = "";

        // 문자열이 길면 왼쪽 기준으로 length만큼 자르기
        if (str.length() > length) {
            return str.substring(0, length);
        }

        // 패딩 추가
        StringBuilder sb = new StringBuilder(str);
        for (int i = 0; i < length - str.length(); i++) {
            sb.append(padChar);
        }

        return sb.toString();
    }

    // ===============================
    // 기본 타입 → byte[]
    // ===============================


    public static byte[] toBytes(Object value) {

        if (value == null) {
            return new byte[0];
        }

        if (value instanceof Byte) {
            return new byte[]{(byte) value};

        } else if (value instanceof Short) {
            return toBytes((Short) value);

        } else if (value instanceof Integer) {
            return toBytes((Integer) value);

        } else if (value instanceof Long) {
            return toBytes((Long) value);

        } else if (value instanceof Float) {
            return toBytes((Float) value);

        } else if (value instanceof Double) {
            return toBytes((Double) value);

        } else if (value instanceof String) {
            return ((String) value).getBytes(StandardCharsets.UTF_8);

        } else if (value instanceof byte[]) {
            return (byte[]) value;

        } else {
            throw new IllegalArgumentException(
                    "Unsupported type: " + value.getClass().getName()
            );
        }
    }


    public static byte[] toBytes(short value) {
        return toBytes(value, DEFAULT_ORDER);
    }

    public static byte[] toBytesLE(short value) {
        return toBytes(value, ByteOrder.LITTLE_ENDIAN);
    }

    public static byte[] toBytes(short value, ByteOrder order) {
        return ByteBuffer.allocate(2).order(order).putShort(value).array();
    }

    /**
     * int를 3바이트 Little-Endian으로 변환 (MC 프로토콜 디바이스 번호 등)
     */
    public static byte[] int3LE(int v) {
        return new byte[]{(byte) (v & 0xFF), (byte) ((v >> 8) & 0xFF), (byte) ((v >> 16) & 0xFF)};
    }

    public static byte[] toBytes(int value) {
        return toBytes(value, DEFAULT_ORDER);
    }

    public static byte[] toBytesLE(int value) {
        return toBytes(value, ByteOrder.LITTLE_ENDIAN);
    }

    public static byte[] toBytes(int value, ByteOrder order) {
        return ByteBuffer.allocate(4).order(order).putInt(value).array();
    }

    public static byte[] toBytes(long value) {
        return toBytes(value, DEFAULT_ORDER);
    }

    public static byte[] toBytesLE(long value) {
        return toBytes(value, ByteOrder.LITTLE_ENDIAN);
    }

    public static byte[] toBytes(long value, ByteOrder order) {
        return ByteBuffer.allocate(8).order(order).putLong(value).array();
    }

    public static byte[] toBytes(float value) {
        return toBytes(value, DEFAULT_ORDER);
    }

    public static byte[] toBytesLE(float value) {
        return toBytes(value, ByteOrder.LITTLE_ENDIAN);
    }

    public static byte[] toBytes(float value, ByteOrder order) {
        return ByteBuffer.allocate(4).order(order).putFloat(value).array();
    }

    public static byte[] toBytes(double value) {
        return toBytes(value, DEFAULT_ORDER);
    }

    public static byte[] toBytesLE(double value) {
        return toBytes(value, ByteOrder.LITTLE_ENDIAN);
    }

    public static byte[] toBytes(double value, ByteOrder order) {
        return ByteBuffer.allocate(8).order(order).putDouble(value).array();
    }

    public static byte[] toBytes(byte value) {
        return new byte[]{value};
    }

    public static byte[] toBytes(byte[] value) {
        return value;
    }

    public static byte[] toBytes(String value) {
        return value.getBytes(Charset.defaultCharset());
    }

    public static byte[] toBytes(String value, String charsetName) {
        return value.getBytes(Charset.forName(charsetName));
    }

    public static byte[] toBytes(boolean value) {
        return new byte[]{(byte) (value ? 1 : 0)};
    }


    // ----- lpad(byte, length, pad) -----
    public static byte[] lpad(byte value, int length, byte pad) {
        return lpad(new byte[]{value}, length, pad);
    }

    // ----- lpad(byte[], length, pad) -----
    public static byte[] lpad(byte[] value, int length, byte pad) {
        if (length <= 0) return new byte[0];
        if (value == null) value = new byte[0];

        int srcLen = value.length;
        if (srcLen >= length) return Arrays.copyOf(value, srcLen);

        byte[] out = new byte[length];
        int padLen = length - srcLen;

        Arrays.fill(out, 0, padLen, pad);       // 앞쪽 패딩
        System.arraycopy(value, 0, out, padLen, srcLen);

        return out;
    }

    // ----- rpad(byte, length, pad) -----
    public static byte[] rpad(byte value, int length, byte pad) {
        return rpad(new byte[]{value}, length, pad);
    }

    // ----- rpad(byte[], length, pad) -----
    public static byte[] rpad(byte[] value, int length, byte pad) {
        if (length <= 0) return new byte[0];
        if (value == null) value = new byte[0];

        int srcLen = value.length;
        if (srcLen >= length) return Arrays.copyOf(value, srcLen);

        byte[] out = new byte[length];
        System.arraycopy(value, 0, out, 0, srcLen); // 원본을 앞쪽으로
        Arrays.fill(out, srcLen, length, pad);      // 뒤쪽 패딩

        return out;
    }


    public static byte hexToByte(String hex){
        if (hex.startsWith("0x") || hex.startsWith("0X")) { // 0x00, 0x0A 등
            return (byte) Integer.parseInt(hex.substring(2), 16);
        }
        return 0x00;
    }

    public static void logConnChannel(String loopGrp, String skId, String channelActiveFlag, Channel channelInfo) {
        try {
            packetLog.info("LOOP_GRP:{}, SK_ID:{}, EVENT:{} :: {} ", loopGrp, skId, channelActiveFlag, channelInfo.remoteAddress());
        } catch (Exception e) {
            packetLog.error(e.getMessage());
        }
    }

    public static void logPacket(String loopGrp, String skId, String mid, String inout, byte[] data) {
        logPacket(loopGrp, skId, mid, inout, new String(data, StandardCharsets.UTF_8));
    }

    public static void logPacket(String loopGrp, String skId, String mid, String inout, String data) {
        try {
            if (data == null) {
                packetLog.info("LOOP_GRP:{}, SK_ID:{}, MID:{}, INOUT:{},TOTAL_LEN:{}, STR_BYTES:{}"
                        , loopGrp, skId, mid, inout, "", "");
            } else {
                packetLog.info("LOOP_GRP:{}, SK_ID:{}, MID:{}, INOUT:{},TOTAL_LEN:{}, STR_BYTES:{}"
                        , loopGrp, skId, mid, inout, data.length(), data);
            }
        } catch (Exception e) {
            packetLog.error(e.getMessage());
        }
    }


    public static void addAllSafe(List<Object> target, List<Object> items) {
        synchronized (target) {
            target.addAll(items);
        }
    }

    public static void addSafe(List<Object> target, Object items) {
        synchronized (target) {
            target.add(items);
        }
    }

    // 가변길이 이후 잔여 필드 길이를 구함
    private static int calcTailFixedLen(List<SocketMsgBodyDtVo> bodyInfo, int startIdx) {
        int sum = 0;
        for (int j = startIdx; j < bodyInfo.size(); j++) {
            SocketMsgBodyDtVo dt = bodyInfo.get(j);
            String t = dt.getValType();
            // 뒤에 VARIABLE_*가 또 나오면 계산 불가 → 프로토콜 스펙 문제
            if ("VARIABLE_STR".equals(t) || "VARIABLE_BYTES".equals(t)) {
                throw new IllegalStateException("Multiple VARIABLE_* fields are not supported without a length/delimiter. tailIndex=" + j);
            }
            sum += dt.getValLen();
        }
        return sum;
    }

    // 해더의 데이터 파싱 및 MID 부분만 별도로 추출
    public static void convertHeader(List<SocketHdVo> headerList, ByteBuf buf, ReciveDto reciveData, SMap<String, Object> dataMap) {
        for (SocketHdVo header : headerList) {
            String dtId = header.getDtId();
            String dtType = header.getDtType();
            int dtLen = header.getDtLen();
            String msgIdRelYn = header.getMsgIdRelYn();

            if ("STRING".equals(dtType)) {
                byte[] str = new byte[dtLen];
                buf.readBytes(str);
                String value = SocketUtility.rpad(new String(str, StandardCharsets.UTF_8), dtLen, ' ');
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("INT".equals(dtType)) {
                int value = buf.readInt();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }

            } else if ("INT_LE".equals(dtType)) {
                int value = buf.readIntLE();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }

            } else if ("SHORT".equals(dtType)) {
                short value = buf.readShort();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("SHORT_LE".equals(dtType)) {
                short value = buf.readShortLE();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("FLOAT".equals(dtType)) {
                float value = buf.readFloat();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("FLOAT_LE".equals(dtType)) {
                float value = buf.readFloatLE();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("DOUBLE".equals(dtType)) {
                double value = buf.readDouble();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("DOUBLE_LE".equals(dtType)) {
                double value = buf.readDoubleLE();
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("BYTE".equals(dtType)) {
                byte[] key = new byte[1];
                buf.readBytes(key);
                byte value = key[0];
                dataMap.put(dtId, value);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(value);
                    reciveData.setMsgKeyType(dtType);
                }
            } else if ("BYTES".equals(dtType)) {
                byte[] key = new byte[dtLen];
                buf.readBytes(key);
                dataMap.put(dtId, key);
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    reciveData.setMsgKeyVal(key);
                    reciveData.setMsgKeyType(dtType);
                }
            }
        }
    }

    public static void convertBody(List<SocketMsgBodyDtVo> bodyInfo, ByteBuf buf, SMap<String, Object> dataMap) {
        convertBody(bodyInfo, buf, dataMap, false);
    }

    public static void convertBody(List<SocketMsgBodyDtVo> bodyInfo, byte[] bytes, SMap<String, Object> dataMap) {
        ByteBuf buf = Unpooled.wrappedBuffer(bytes); // fix 해서 사용할 경우 문제 없음
        convertBody(bodyInfo, buf, dataMap, false);
        buf.release();
    }

    public static void convertBody(List<SocketMsgBodyDtVo> bodyInfo, ByteBuf buf, SMap<String, Object> dataMap, boolean isPlc) {

        for (int i = 0; i < bodyInfo.size(); i++) {
            SocketMsgBodyDtVo msgDt = bodyInfo.get(i);
            String valId = msgDt.getValId();
            String valType = msgDt.getValType();
            String msgId = msgDt.getMsgId();
            int valLen = msgDt.getValLen();

            if (isPlc || buf.readableBytes() == 0) {
                // PLC 에러발생시 원래 포맷보다 길이가 다르게 들어올 수가 있기 때문에 일단 pass
                // 비즈니스 영역에서 에러 핸들
                logger.info("convertBody bytes length is not enough to parse data :: msgId={}, valId={}, valType={}, valLen={}", msgId, valId, valType, valLen);
                break;
            }

            if ("STRING".equals(valType)) {
                byte[] str = new byte[valLen];
                buf.readBytes(str);
                String value = SocketUtility.rpad(new String(str, StandardCharsets.UTF_8), valLen, ' ');
                dataMap.put(valId, value);
            } else if ("INT".equals(valType)) {
                dataMap.put(valId, buf.readInt());
            } else if ("INT_LE".equals(valType)) {
                dataMap.put(valId, buf.readIntLE());
            } else if ("SHORT".equals(valType)) {
                dataMap.put(valId, buf.readShort());
            } else if ("SHORT_LE".equals(valType)) {
                dataMap.put(valId, buf.readShortLE());
            } else if ("FLOAT".equals(valType)) {
                dataMap.put(valId, buf.readFloat());
            } else if ("FLOAT_LE".equals(valType)) {
                dataMap.put(valId, buf.readFloatLE());
            } else if ("DOUBLE".equals(valType)) {
                dataMap.put(valId, buf.readDouble());
            } else if ("DOUBLE_LE".equals(valType)) {
                dataMap.put(valId, buf.readDoubleLE());
            } else if ("BYTE".equals(valType)) {
                byte[] key = new byte[1];
                buf.readBytes(key);
                byte value = key[0];
                dataMap.put(valId, value);
            } else if ("BYTES".equals(valType)) {
                byte[] key = new byte[valLen];
                buf.readBytes(key);
                dataMap.put(valId, key);
            } else if ("VARIABLE_STR".equals(valType)) {
                int tailFixedLen = calcTailFixedLen(bodyInfo, i + 1);
                int varLen = buf.readableBytes() - tailFixedLen;
                byte[] str = new byte[varLen];
                buf.readBytes(str);
                String value = new String(str, StandardCharsets.UTF_8);
                dataMap.put(valId, value);
            } else if ("VARIABLE_BYTES".equals(valType)) {
                int tailFixedLen = calcTailFixedLen(bodyInfo, i + 1);
                int varLen = buf.readableBytes() - tailFixedLen;
                byte[] bs = new byte[varLen];
                buf.readBytes(bs);
                dataMap.put(valId, bs);
            }
        }
    }


    public static void convertBody(List<SocketMsgBodyDtVo> bodyInfo,
                                   JsonNode readJson,
                                   SMap<String, Object> dataMap) {

        for (SocketMsgBodyDtVo msgDt : bodyInfo) {
            String valId = msgDt.getValId();
            String valType = msgDt.getValType();
            JsonNode node = readJson.get(valId);

            if (node == null || node.isNull()) {
                dataMap.put(valId, null);
                continue;
            }

            switch (valType) {

                case "STRING":
                    dataMap.put(valId, node.asText());
                    break;

                case "INT":
                    dataMap.put(valId, node.asInt());
                    break;

                case "LONG":
                    dataMap.put(valId, node.asLong());
                    break;

                case "DOUBLE":
                    dataMap.put(valId, node.asDouble());
                    break;

                case "BOOLEAN":
                    dataMap.put(valId, node.asBoolean());
                    break;

                case "ARRAY":
                    dataMap.put(valId, node); // 필요시 List로 변환
                    break;

                case "OBJECT":
                    dataMap.put(valId, node); // 또는 Map으로 변환 가능
                    break;

//                case "JSON_TO_MAP":// 전체프레임 SMap으로 컨버팅
//                    convertAllJson(readJson,dataMap);
//                    return;
                default:
                    // 알 수 없는 타입 → 문자열 fallback
                    dataMap.put(valId, node.asText());
                    break;
            }
        }
    }


    public static void convertAllJson(JsonNode readJson, SMap<String, Object> dataMap) {

        Iterator<Map.Entry<String, JsonNode>> fields = readJson.fields();

        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();

            String key = entry.getKey();
            JsonNode node = entry.getValue();

            if (node == null || node.isNull()) {
                dataMap.put(key, null);
            } else if (node.isTextual()) {
                dataMap.put(key, node.asText());
            } else if (node.isInt()) {
                dataMap.put(key, node.asInt());
            } else if (node.isLong()) {
                dataMap.put(key, node.asLong());
            } else if (node.isDouble() || node.isFloat() || node.isBigDecimal()) {
                dataMap.put(key, node.asDouble());
            } else if (node.isBoolean()) {
                dataMap.put(key, node.asBoolean());
            } else if (node.isArray() || node.isObject()) {
                dataMap.put(key, node); // 그대로 넣거나 변환
            } else {
                dataMap.put(key, node.asText()); // fallback
            }
        }
    }

    public static ObjectNode generateJsonObj() {
        return mapper.createObjectNode();
    }

    public static void convertAllJsonToNode(
            SMap<String, Object> dataMap,
            ObjectNode writeJson
    ) {

        for (Map.Entry<String, Object> entry : dataMap.entrySet()) {

            String key = entry.getKey();
            Object value = entry.getValue();

            if (value == null) {
                writeJson.putNull(key);

            } else if (value instanceof String) {
                writeJson.put(key, (String) value);

            } else if (value instanceof Integer) {
                writeJson.put(key, (Integer) value);

            } else if (value instanceof Long) {
                writeJson.put(key, (Long) value);

            } else if (value instanceof Double) {
                writeJson.put(key, (Double) value);

            } else if (value instanceof Float) {
                writeJson.put(key, ((Float) value).doubleValue());

            } else if (value instanceof Boolean) {
                writeJson.put(key, (Boolean) value);

            } else if (value instanceof Short) {
                writeJson.put(key, ((Short) value).intValue());

            } else if (value instanceof Byte) {
                writeJson.put(key, ((Byte) value).intValue());

            } else if (value instanceof byte[]) {
                writeJson.put(key, (byte[]) value); // Base64 변환

            } else if (value instanceof Map || value instanceof List) {
                writeJson.set(key, mapper.valueToTree(value));

            } else if (value instanceof JsonNode) {
                writeJson.set(key, (JsonNode) value);

            } else {
                // fallback
                writeJson.put(key, value.toString());
            }
        }
    }

    // 전송해더의 데이터 쓰기와 MID 부분을 최우선처리
    public static void writeHeader(List<SocketHdVo> headerList, ByteBuf buf, SocketMsgBodyVo bodyInfo, SMap<String, Object> dataMap, int headerLength) {
        int totalBodyLen = getVariableBodyLen(bodyInfo.getMsgBodyList(), dataMap);

        for (SocketHdVo header : headerList) {
            String dtId = header.getDtId();
            String dtType = header.getDtType();
            int dtLen = header.getDtLen();
            String msgLengRelYn = header.getMsgLenRelYn();
            String msgIdRelYn = header.getMsgIdRelYn();
            String msgBodyLenRelYn = header.getMsgBodyLenRelYn();
            String defaultVal = header.getDefaultValue();

            if ("STRING".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    String mid = bodyInfo.getMsgKeyVal();
                    buf.writeBytes(SocketUtility.rpad(mid, dtLen, ' ').getBytes());
                } else if (msgLengRelYn != null && msgLengRelYn.equals("Y")) {
                    String strLeng = SocketUtility.lpad(totalBodyLen + headerLength + "", dtLen, '0');
                    buf.writeBytes(strLeng.getBytes(StandardCharsets.UTF_8));
                } else if (msgBodyLenRelYn != null && msgBodyLenRelYn.equals("Y")) {
                    String strLeng = SocketUtility.lpad(totalBodyLen + "", dtLen, '0');
                    buf.writeBytes(strLeng.getBytes(StandardCharsets.UTF_8));
                } else {
                    String data = dataMap.getString(dtId);
                    if (data == null) {
                        data = defaultVal;
                    }
                    buf.writeBytes(SocketUtility.lpad(data, dtLen, ' ').getBytes(StandardCharsets.UTF_8));
                }
            } else if ("INT".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    int mid = (int) bodyInfo.getMsgRealKeyValue();
                    buf.writeInt(mid);
                } else if (msgLengRelYn != null && msgLengRelYn.equals("Y")) {
                    int length = totalBodyLen + headerLength;
                    buf.writeInt(length);
                } else if (msgBodyLenRelYn != null && msgBodyLenRelYn.equals("Y")) {
                    int length = totalBodyLen;
                    buf.writeInt(length);
                } else {
                    if (dataMap.get(dtId) == null) {
                        String data = (defaultVal != null && !defaultVal.isEmpty()) ? defaultVal : "0";
                        buf.writeInt(Integer.parseInt(data));
                    } else {
                        buf.writeInt(dataMap.getInt(dtId));
                    }
                }
            } else if ("INT_LE".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    int mid = (int) bodyInfo.getMsgRealKeyValue();
                    buf.writeIntLE(mid);
                } else if (msgLengRelYn != null && msgLengRelYn.equals("Y")) {
                    int length = totalBodyLen + headerLength;
                    buf.writeIntLE(length);
                } else if (msgBodyLenRelYn != null && msgBodyLenRelYn.equals("Y")) {
                    int length = totalBodyLen;
                    buf.writeIntLE(length);
                } else {
                    if (dataMap.get(dtId) == null) {
                        String data = (defaultVal != null && !defaultVal.isEmpty()) ? defaultVal : "0";
                        buf.writeIntLE(Integer.parseInt(data));
                    } else {
                        buf.writeIntLE(dataMap.getInt(dtId));
                    }
                }
            } else if ("SHORT".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    short mid = (short) bodyInfo.getMsgRealKeyValue();
                    buf.writeShort(mid);
                } else if (msgLengRelYn != null && msgLengRelYn.equals("Y")) {
                    short length = (short) ((short) totalBodyLen + headerLength);
                    buf.writeShort(length);
                } else if (msgBodyLenRelYn != null && msgBodyLenRelYn.equals("Y")) {
                    short length = (short) totalBodyLen;
                    buf.writeShort(length);
                } else {
                    if (dataMap.get(dtId) == null) {
                        String data = (defaultVal != null && !defaultVal.isEmpty()) ? defaultVal : "0";
                        buf.writeShort(Short.parseShort(data));
                    } else {
                        buf.writeShort(dataMap.getShort(dtId));
                    }
                }
            } else if ("SHORT_LE".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    short mid = (short) bodyInfo.getMsgRealKeyValue();
                    buf.writeShortLE(mid);
                } else if (msgLengRelYn != null && msgLengRelYn.equals("Y")) {
                    short length = (short) (totalBodyLen + headerLength);
                    buf.writeShortLE(length);
                } else if (msgBodyLenRelYn != null && msgBodyLenRelYn.equals("Y")) {
                    short length = (short) (totalBodyLen);
                    buf.writeShortLE(length);
                } else {
                    if (dataMap.get(dtId) == null) {
                        String data = (defaultVal != null && !defaultVal.isEmpty()) ? defaultVal : "0";
                        buf.writeShortLE(Short.parseShort(data));
                    } else {
                        buf.writeShortLE(dataMap.getShort(dtId));
                    }
                }
            } else if ("DOUBLE".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    double mid = (double) bodyInfo.getMsgRealKeyValue();
                    buf.writeDouble(mid);
                } else if (msgLengRelYn != null && msgLengRelYn.equals("Y")) {
                    int length = totalBodyLen + headerLength;
                    buf.writeDouble(length);
                } else if (msgBodyLenRelYn != null && msgBodyLenRelYn.equals("Y")) {
                    int length = totalBodyLen;
                    buf.writeDouble(length);
                } else {
                    if (dataMap.get(dtId) == null) {
                        String data = (defaultVal != null && !defaultVal.isEmpty()) ? defaultVal : "0.0";
                        buf.writeDouble(Double.parseDouble(data));
                    } else {
                        buf.writeDouble(dataMap.getDouble(dtId));
                    }
                }
            } else if ("DOUBLE_LE".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    double mid = (double) bodyInfo.getMsgRealKeyValue();
                    buf.writeDoubleLE(mid);
                } else if (msgLengRelYn != null && msgLengRelYn.equals("Y")) {
                    int length = totalBodyLen + headerLength;
                    buf.writeDoubleLE(length);
                } else if (msgBodyLenRelYn != null && msgBodyLenRelYn.equals("Y")) {
                    int length = totalBodyLen;
                    buf.writeDoubleLE(length);
                } else {
                    if (dataMap.get(dtId) == null) {
                        String data = (defaultVal != null && !defaultVal.isEmpty()) ? defaultVal : "0.0";
                        buf.writeDoubleLE(Double.parseDouble(data));
                    } else {
                        buf.writeDoubleLE(dataMap.getDouble(dtId));
                    }
                }
            } else if ("BYTE".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    byte mid = (byte) bodyInfo.getMsgRealKeyValue();
                    buf.writeBytes(SocketUtility.lpad(mid, dtLen, (byte) 0x00));
                } else {
                    if (dataMap.get(dtId) == null) {
                        String data = (defaultVal != null && !defaultVal.isEmpty()) ? defaultVal : "0x00";
                        buf.writeBytes(SocketUtility.lpad(hexToByte(data), dtLen, (byte) 0x00));
                    } else {
                        buf.writeBytes(SocketUtility.lpad(dataMap.getByte(dtId), dtLen, (byte) 0x00));
                    }
                }
            } else if ("BYTES".equals(dtType)) {
                if (msgIdRelYn != null && msgIdRelYn.equals("Y")) {
                    byte[] mid = (byte[]) bodyInfo.getMsgRealKeyValue();
                    buf.writeBytes(mid);
                } else {
                    if (dataMap.get(dtId) == null) {
                        if (defaultVal != null && !defaultVal.isEmpty()) {
                            String[] parts = defaultVal.split("\\s+"); // 공백 기준 split
                            byte[] bytes = new byte[parts.length];
                            for (int i = 0; i < parts.length; i++) {
                                bytes[i] = hexToByte(parts[i]);
                            }
                            buf.writeBytes(bytes);
                        } else {
                            buf.writeBytes(SocketUtility.lpad(null, dtLen, (byte) 0x00));
                        }
                    } else {
                        buf.writeBytes(SocketUtility.lpad(dataMap.getBytes(dtId), dtLen, (byte) 0x00));
                    }
                }
            }
        }
    }

    // 가변길이를 포함해서 구하기 위함
    public static int getVariableBodyLen(List<SocketMsgBodyDtVo> bodyInfo, SMap<String, Object> dataMap) {
        int sum = 0;
        for (SocketMsgBodyDtVo msgDt : bodyInfo) {
            String valId = msgDt.getValId();
            String valType = msgDt.getValType();
            int valLen = msgDt.getValLen();

            if ("VARIABLE_STR".equals(valType)) {
                sum += dataMap.getString(valId).length();
                continue;
            } else if ("VARIABLE_BYTES".equals(valType)) {
                sum += dataMap.getBytes(valId).length;
                continue;
            }
            sum += valLen;
        }
        return sum;
    }


    // 비즈니스레벨에서 패킷을 파싱합니다.
    public static SMap<String, Object> convertMsgBytes(String msgId, byte[] totalBytes) {
        SocketMsgBodyVo bodyInfo = getMessageInfo("MSG_ID", msgId);
        if (null == bodyInfo) {
            return null;
        }
        ByteBuf buf = Unpooled.buffer();
        buf.writeBytes(totalBytes);
        SMap<String, Object> returnMap = new SMap<>();
        try {
            convertBody(bodyInfo.getMsgBodyList(), buf, returnMap);
        } catch (Exception e) {
            logger.error("convertMsgBytes exception :: msgId={}, totalBytes={}  , e={}", msgId, totalBytes, e);
        } finally {
            buf.release();
        }

        return returnMap;
    }

    // 비즈니스 레벨에서 바디필드 바이트를 생성합니다.
    public static byte[] generateMsgBytes(String msgId, SMap<String, Object> dataMap) {
        if ((msgId == null || msgId.isEmpty()) || (dataMap == null)) return null;
        SocketMsgBodyVo bodyInfo = getMessageInfo("MSG_ID", msgId);
        if (null == bodyInfo) {
            return null;
        }
        ByteBuf buf = Unpooled.buffer();
        byte[] sendBytes = null;
        try {
            writeBody(bodyInfo.getMsgBodyList(), buf, dataMap);
            sendBytes = new byte[buf.readableBytes()];
            buf.readBytes(sendBytes);
        } catch (Exception e) {
            logger.error("generateMsgBytes exception :: msgId={},dataMap={}, e={}", msgId, dataMap, e);
        } finally {
            buf.release();
        }

        return sendBytes;
    }

    public static void writeBody(List<SocketMsgBodyDtVo> bodyInfo, ByteBuf buf, SMap<String, Object> dataMap) {
        for (SocketMsgBodyDtVo msgDt : bodyInfo) {
            String valId = msgDt.getValId();
            String valType = msgDt.getValType();
            String defaultValue = msgDt.getDefaultValue();
            int valLen = msgDt.getValLen();

            // dataMap 에서 값을 먼저 확인
            Object rawValue = dataMap.get(valId);

            if ("STRING".equals(valType)) {
                String val = (rawValue != null) ? dataMap.getString(valId) : (defaultValue != null ? defaultValue : "");
                buf.writeBytes(SocketUtility.rpad(val, valLen, ' ').getBytes());
            } else if ("INT".equals(valType)) {
                int val = (rawValue != null) ? dataMap.getInt(valId) : (defaultValue != null && !defaultValue.isEmpty() ? Integer.parseInt(defaultValue) : 0);
                buf.writeInt(val);
            } else if ("INT_LE".equals(valType)) {
                int val = (rawValue != null) ? dataMap.getInt(valId) : (defaultValue != null && !defaultValue.isEmpty() ? Integer.parseInt(defaultValue) : 0);
                buf.writeIntLE(val);
            } else if ("SHORT".equals(valType)) {
                short val = (rawValue != null) ? dataMap.getShort(valId) : (defaultValue != null && !defaultValue.isEmpty() ? Short.parseShort(defaultValue) : 0);
                buf.writeShort(val);
            } else if ("SHORT_LE".equals(valType)) {
                short val = (rawValue != null) ? dataMap.getShort(valId) : (defaultValue != null && !defaultValue.isEmpty() ? Short.parseShort(defaultValue) : 0);
                buf.writeShortLE(val);
            } else if ("FLOAT".equals(valType)) {
                float val = (rawValue != null) ? dataMap.getFloat(valId) : (float) (defaultValue != null && !defaultValue.isEmpty() ? Float.parseFloat(defaultValue) : 0.0);
                buf.writeFloat(val);
            } else if ("FLOAT_LE".equals(valType)) {
                float val = (rawValue != null) ? dataMap.getFloat(valId) : (float) (defaultValue != null && !defaultValue.isEmpty() ? Float.parseFloat(defaultValue) : 0.0);
                buf.writeFloatLE(val);
            } else if ("DOUBLE".equals(valType)) {
                double val = (rawValue != null) ? dataMap.getDouble(valId) : (defaultValue != null && !defaultValue.isEmpty() ? Double.parseDouble(defaultValue) : 0.0);
                buf.writeDouble(val);
            } else if ("DOUBLE_LE".equals(valType)) {
                double val = (rawValue != null) ? dataMap.getDouble(valId) : (defaultValue != null && !defaultValue.isEmpty() ? Double.parseDouble(defaultValue) : 0.0);
                buf.writeDoubleLE(val);
            } else if ("BYTE".equals(valType)) {
                byte val = (rawValue != null) ? dataMap.getByte(valId) : (defaultValue != null && !defaultValue.isEmpty() ? hexToByte(defaultValue) : (byte) 0x00);
                buf.writeBytes(SocketUtility.lpad(val, valLen, (byte) 0x00));
            } else if ("BYTES".equals(valType)) {
                byte[] vals = (byte[]) rawValue;
                if (vals == null && defaultValue != null && !defaultValue.isEmpty()) {
                    String[] parts = defaultValue.split("\\s+"); // 공백 기준 split
                    byte[] data = new byte[valLen];
                    for (int i = 0; i < valLen; i++) {
                        data[i] = hexToByte(parts[i]);
                    }
                    vals = data;
                }
                buf.writeBytes(SocketUtility.lpad(vals, valLen, (byte) 0x00));
            } else if ("VARIABLE_STR".equals(valType)) {
                String val = (rawValue != null) ? dataMap.getString(valId) : (defaultValue != null ? defaultValue : "");
                buf.writeBytes(val.getBytes());
            } else if ("VARIABLE_BYTES".equals(valType)) {
                byte[] vals = (byte[]) rawValue;
                if (vals == null && defaultValue != null && !defaultValue.isEmpty()) {
                    String[] parts = defaultValue.split("\\s+"); // 공백 기준 split
                    byte[] data = new byte[parts.length];
                    for (int i = 0; i < parts.length; i++) {
                        data[i] = hexToByte(parts[i]);
                    }
                    vals = data;
                }
                buf.writeBytes(vals);
            }
        }
    }

    public static void writeBodyJson(
            List<SocketMsgBodyDtVo> bodyInfo,
            ObjectNode buf,
            SMap<String, Object> dataMap) {

        for (SocketMsgBodyDtVo msgDt : bodyInfo) {

            String valId = msgDt.getValId();
            String valType = msgDt.getValType();
            String defaultValue = msgDt.getDefaultValue();
            int valLen = msgDt.getValLen();

            Object rawValue = dataMap.get(valId);

            switch (valType) {

                case "STRING": {
                    String val = (rawValue != null)
                            ? dataMap.getString(valId)
                            : (defaultValue != null ? defaultValue : "");
                    buf.put(valId, val);
                    break;
                }

                case "INT":
                case "INT_LE": {
                    int val = (rawValue != null)
                            ? dataMap.getInt(valId)
                            : (defaultValue != null && !defaultValue.isEmpty()
                            ? Integer.parseInt(defaultValue) : 0);
                    buf.put(valId, val);
                    break;
                }

                case "SHORT":
                case "SHORT_LE": {
                    int val = (rawValue != null)
                            ? dataMap.getShort(valId)
                            : (defaultValue != null && !defaultValue.isEmpty()
                            ? Short.parseShort(defaultValue) : 0);
                    buf.put(valId, val);
                    break;
                }

                case "DOUBLE":
                case "DOUBLE_LE": {
                    double val = (rawValue != null)
                            ? dataMap.getDouble(valId)
                            : (defaultValue != null && !defaultValue.isEmpty()
                            ? Double.parseDouble(defaultValue) : 0.0);
                    buf.put(valId, val);
                    break;
                }

                case "BOOLEAN": {
                    boolean val = (rawValue != null)
                            ? dataMap.getBoolean(valId)
                            : (defaultValue != null && !defaultValue.isEmpty()
                            ? Boolean.parseBoolean(defaultValue) : false);
                    buf.put(valId, val);
                    break;
                }

                case "BYTE": {
                    int val = (rawValue != null)
                            ? dataMap.getByte(valId)
                            : (defaultValue != null && !defaultValue.isEmpty()
                            ? hexToByte(defaultValue) : 0);
                    buf.put(valId, val);
                    break;
                }

                case "BYTES": {
                    byte[] vals = (byte[]) rawValue;

                    if (vals == null && defaultValue != null && !defaultValue.isEmpty()) {
                        String[] parts = defaultValue.split("\\s+");
                        byte[] data = new byte[parts.length];
                        for (int i = 0; i < parts.length; i++) {
                            data[i] = hexToByte(parts[i]);
                        }
                        vals = data;
                    }

                    if (vals != null) {
                        buf.put(valId, vals); // Base64 자동 변환
                    } else {
                        buf.putNull(valId);
                    }
                    break;
                }

                case "MAP_TO_JSON": {
                    convertAllJsonToNode(dataMap, buf);
                    return;
                }
                default:
                    buf.putNull(valId);
                    break;
            }
        }
    }


    public static SocketMsgBodyVo getMessageInfo(ReciveDto reciveData) {
        return getMessageInfo(reciveData.getMsgKeyType(), reciveData.getMsgKeyVal());
    }


    public static SocketMsgBodyVo getMessageInfo(String msgKeyType, Object msgKeyVal) {
        if (msgKeyType == null || msgKeyVal == null) {
            return null;
        }
        for (SocketMsgBodyVo message : SocketMain.messeageList) {

            if (msgKeyType.equals("MSG_ID") && message.getMsgId().equals(msgKeyVal)) {
                return message;
            } else if (message.getMsgKeyType().equals("STRING") && ("STRING".equals(msgKeyType))) {
                if (message.getMsgRealKeyValue().equals(msgKeyVal)) {
                    return message;
                }
            }else if (message.getMsgKeyType().equals("LOGIC") && ("LOGIC".equals(msgKeyType))) {
                if (message.getMsgRealKeyValue().equals(msgKeyVal)) {
                    return message;
                }
            } else if (message.getMsgKeyType().equals("GET") && ("GET".equals(msgKeyType))) {
                if (message.getMsgRealKeyValue().equals(msgKeyVal)) {
                    return message;
                }
            } else if (message.getMsgKeyType().equals("POST") && ("POST".equals(msgKeyType))) {
                if (message.getMsgRealKeyValue().equals(msgKeyVal)) {
                    return message;
                }
            } else if (message.getMsgKeyType().equals("BYTE") && ("BYTE".equals(msgKeyType))) {
                byte messageVal = (byte) message.getMsgRealKeyValue();
                byte target = (byte) msgKeyVal;
                if (messageVal == target) {
                    return message;
                }
            } else if (message.getMsgKeyType().equals("BYTES") && ("BYTES".equals(msgKeyType))) {
                byte[] messageVal = (byte[]) message.getMsgRealKeyValue();
                byte[] target = (byte[]) msgKeyVal;
                if (Arrays.equals(messageVal, target)) {
                    return message;
                }
            } else if (message.getMsgKeyType().equals("INT") && ("INT".equals(msgKeyType))
                    || message.getMsgKeyType().equals("INT_LE") && ("INT_LE".equals(msgKeyType))) {
                int messageVal = (int) message.getMsgRealKeyValue();
                int target = (int) msgKeyVal;
                if (messageVal == target) {
                    return message;
                }
            } else if (message.getMsgKeyType().equals("SHORT") && ("SHORT".equals(msgKeyType))
                    || message.getMsgKeyType().equals("SHORT_LE") && ("SHORT_LE".equals(msgKeyType))) {
                short messageVal = (short) message.getMsgRealKeyValue();
                short target = (short) msgKeyVal;
                if (messageVal == target) {
                    return message;
                }
            } else if (message.getMsgKeyType().equals("DOUBLE") && ("DOUBLE".equals(msgKeyType))
                    || message.getMsgKeyType().equals("DOUBLE_LE") && ("DOUBLE_LE".equals(msgKeyType))) {
                double messageVal = (double) message.getMsgRealKeyValue();
                double target = (double) msgKeyVal;
                if (messageVal == target) {
                    return message;
                }
            } else if ((message.getMsgKeyType().equals("LENGTH") && "LENGTH".equals(msgKeyType))
                    || (message.getMsgKeyType().equals("LENGTH_PLC") && "LENGTH_PLC".equals(msgKeyType))) {
                int messageVal = (int) message.getMsgRealKeyValue();
                int target = (int) msgKeyVal;
                if (messageVal == target) {
                    return message;
                }
            }

        }
        return null;
    }


    // 현재시점 기준 특정시간간 갭
    public static Duration compareDt(LocalDateTime oldt) {
        return compareDt(LocalDateTime.now(), oldt);
    }

    // 특정시점 기준 갭
    public static Duration compareDt(LocalDateTime newt, LocalDateTime oldt) {
        Duration duration = Duration.between(oldt, newt); // 시작, 끝
        //duration.toDays();
        //duration.toHours();
        //duration.toMillis();
        //duration.toMinutes();
        return duration;
    }

    public static String getCurrentTime() {
        return LocalDateTime.now().format(FORMATTER);
    }


    // String result = format(    "VIN={0}, JOB={1}, STATUS={2}",    "KMH123456",    123,    "OK");
    public static String formatMessage(String template, Object... params) {
        String result = template;
        for (int i = 0; i < params.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(params[i]));
        }

        return result;
    }

    public static String bytesToDecimalString(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(b & 0xFF).append(" ");
        }
        return sb.toString();
    }

    // 기본 바이트에 추가 바이트를 더한다
    public static byte[] addExtraBytes(byte[] data, byte[] extra) {
        byte[] result = Arrays.copyOf(data, data.length + extra.length);
        System.arraycopy(extra, 0, result, data.length, extra.length);
        return result;
    }

    public static byte[] addExtraBytes(byte[] data, byte extra) {
        return addExtraBytes(data, new byte[]{extra});
    }

    /*
     * @param value 검사할 byte
     * @param pos 비트 위치 (0~7)
     * @param direction from LEFT 또는 RIGHT
     * @return 해당 비트가 1이면 true
     */
    public static boolean isBitSet(byte value, int pos, String direction) {
        if (pos < 0 || pos > 7) {
            throw new IllegalArgumentException("pos must be between 0 and 7");
        }
        int bitPos;
        if ("L".equalsIgnoreCase(direction)) {
            bitPos = 7 - pos;
        } else if ("R".equalsIgnoreCase(direction)) {
            bitPos = pos;
        } else {
            throw new IllegalArgumentException("Invalid direction: " + direction);
        }
        return ((value & 0xFF) & (1 << bitPos)) != 0;
    }

    // L 기본
    public static boolean isBitSet(byte value, int pos) {
        return isBitSet(value, pos, "L");
    }


    public static StringBuffer callRestApi(String strUrl, String requestMethod, String contentType, SMap<String, Object> params) throws Exception {
        if (params == null || params.isEmpty()) {
            return null;
        }
        StringJoiner form = new StringJoiner("&");
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (entry.getValue() != null) {
                form.add(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8.name())
                        + "=" + entry.getValue());
            }
        }
        return callRestApi(strUrl, requestMethod, contentType, form.toString());
    }

    public static StringBuffer callRestApi(String strUrl, String requestMethod, String contentType, String requestParam) throws Exception {
        try {
            URL url = new URL(strUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(requestMethod);
            connection.setConnectTimeout(199);
            connection.setReadTimeout(199);
            connection.setRequestProperty("content-type", contentType);
            connection.setDoOutput(true);

            BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(connection.getOutputStream()));
            //logger.info("callRestApi requestParam ={}",requestParam);
            bw.write(requestParam);
            bw.flush();
            bw.close();

            StringBuffer stringBuffer = new StringBuffer();
            String inputLine;
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            while ((inputLine = bufferedReader.readLine()) != null) {
                stringBuffer.append(inputLine);
            }
            bufferedReader.close();
            connection.disconnect();
            return stringBuffer;
        } catch (BindException e) {
            logger.error("callRestApi BindException:: {}",e);
        } catch (Exception e) {
            logger.error("callRestApi Exception:: {}",e);
        }
        return null;
    }


}
