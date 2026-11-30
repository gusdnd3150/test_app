package com.workhelper.api.socket.protocol.common;

import io.netty.util.AttributeKey;


public class ChannelKeys {

    private ChannelKeys() {
    } // 인스턴스 생성 방지

    public static final AttributeKey<String> CH_PARAM = AttributeKey.valueOf("CH_PARAM");
    public static final AttributeKey<String> SK_ID = AttributeKey.valueOf("SK_ID");
    public static final AttributeKey<String> LOOP_GRP = AttributeKey.valueOf("LOOP_GRP");
    public static final AttributeKey<String> ACTIVE_TIME = AttributeKey.valueOf("ACTIVE_TIME");
    public static final AttributeKey<String> TRAFFIC_MONITOR = AttributeKey.valueOf("TRAFFIC_MONITOR");
    public static final AttributeKey<String> CH_COLOR = AttributeKey.valueOf("CH_COLOR");
    public static final AttributeKey<String> PLC_PARAM = AttributeKey.valueOf("PLC_PARAM");
    public static final AttributeKey<String> LAST_RES_TM = AttributeKey.valueOf("LAST_RES_TM"); // 채널별 마지막 응답,수신 시간
    public static final AttributeKey<String> HTTP_PATH = AttributeKey.valueOf("HTTP_PATH");
    public static final AttributeKey<String> HTTP_REQ = AttributeKey.valueOf("HTTP_REQ"); // 클라이언트 전용 요청 플래그
    public static final AttributeKey<String> HTTP_REQ_IS_BUSY = AttributeKey.valueOf("HTTP_REQ_IS_BUSY"); // 채널별 요청 처리상태

}
