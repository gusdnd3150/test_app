package com.workhelper.api.socket;

import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.dto.WritePlcDto;
import com.workhelper.api.socket.protocol.Protocol;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import com.workhelper.api.socket.vo.SocketPlcAddrVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class SendHelper {

    static Logger logger = LoggerFactory.getLogger(SendHelper.class);

    // 루프 그룹 전체에게 byte[] 전송
    public static void sendLoopWithBytes(String loopGrp, byte[] bytes) {
        try {
            Protocol protocol = SocketMain.protocolMap.get(loopGrp);
            if (protocol != null) {
                SocketLoopVo loop = protocol.getLoopInfo();
                SendDto send = new SendDto();
                send.setTotalBytes(bytes);

                if (loop.getConnType().equals("KEEP")) {
                    loop.getChannelGroup().writeAndFlush(send);
                } else if (loop.getConnType().equals("EVENT")) {
                    protocol.sendEventSocket(send);
                }
            } else {
                logger.error("sendLoopWithBytes exception :: loopGrp={} not found", loopGrp);
            }
        } catch (Exception e) {
            logger.error("sendLoopWithBytes exception :: loopGrp={}, {}", loopGrp, e.getMessage(), e);
        }
    }

    // 루프 그룹 전체에게 MSG 전송
    public static void sendLoopWithMsgId(String loopGrp, String msgId, SMap data) {
        try {
            SendDto send = new SendDto();
            send.setData(data);
            sendLoopWithMsgId(loopGrp, msgId, send);
        } catch (Exception e) {
            logger.error("sendLoopWithMsgId exception :: loopGrp={}, msgId={}, {}", loopGrp, msgId, e.getMessage(), e);
        }
    }
    // 루프 그룹 전체에게 MSG 전송
    public static void sendLoopWithMsgId(String loopGrp, String msgId, SendDto send) {
        try {
            Protocol protocol = SocketMain.protocolMap.get(loopGrp);
            if (protocol != null) {
                SocketLoopVo loop = protocol.getLoopInfo();
                send.setMsgId(msgId);
                if (loop.getConnType().equals("KEEP")) {
                    loop.getChannelGroup().writeAndFlush(send);
                } else if (loop.getConnType().equals("EVENT")) {
                    protocol.sendEventSocket(send);
                }
            } else {
                logger.error("sendLoopWithMsgId exception :: loopGrp={} not found", loopGrp);
            }
        } catch (Exception e) {
            logger.error("sendLoopWithMsgId exception :: loopGrp={}, msgId={}, {}", loopGrp, msgId, e.getMessage(), e);
        }
    }

    // 루프 그룹 특정 소켓에게 MSG 전송
    public static void sendLoopSkWithMsgId(String loopGrp, String skId, String msgId, SMap data) {
        try {
            SendDto send = new SendDto();
            send.setData(data);
            sendLoopSkWithMsgId(loopGrp, skId, msgId, send);
        } catch (Exception e) {
            logger.error("sendLoopSkWithMsgId exception :: loopGrp={}, skId={}, msgId={}, {}", loopGrp, skId, msgId, e.getMessage(), e);
        }
    }

    // 루프 그룹 특정 소켓에게 MSG 전송
    public static void sendLoopSkWithMsgId(String loopGrp, String skId, String msgId, SendDto send) {
        try {
            Protocol protocol = SocketMain.protocolMap.get(loopGrp);
            if (protocol != null) {
                SocketLoopVo loop = protocol.getLoopInfo();
                send.setMsgId(msgId);
                if (loop.getConnType().equals("KEEP")) {
                    List<Channel> ch = loop.getChlidChannel(skId);
                    for (Channel channel : ch) {
                        channel.writeAndFlush(send);
                    }
                } else if (loop.getConnType().equals("EVENT")) {
                    protocol.sendEventSocket(skId, send);
                }
            } else {
                logger.error("sendLoopSkWithMsgId exception :: loopGrp={} not found", loopGrp);
            }
        } catch (Exception e) {
            logger.error("sendLoopSkWithMsgId exception :: loopGrp={}, skId={}, msgId={}, {}", loopGrp, skId, msgId, e.getMessage(), e);
        }
    }

    // 루프 그룹 특정 소켓에게 byte[] 전송
    public static void sendLoopSkWithBytes(String loopGrp, String skId, byte[] bytes) {
        try {
            Protocol protocol = SocketMain.protocolMap.get(loopGrp);
            if (protocol != null) {
                SocketLoopVo loop = protocol.getLoopInfo();
                SendDto send = new SendDto();
                send.setTotalBytes(bytes);
                if (loop.getConnType().equals("KEEP")) {
                    List<Channel> ch = loop.getChlidChannel(skId);
                    for (Channel channel : ch) {
                        channel.writeAndFlush(send);
                    }
                } else if (loop.getConnType().equals("EVENT")) {
                    protocol.sendEventSocket(skId, send);
                }
            } else {
                logger.error("sendLoopSkWithBytes exception :: loopGrp={} not found", loopGrp);
            }
        } catch (Exception e) {
            logger.error("sendLoopSkWithBytes exception :: loopGrp={}, skId={}, {}", loopGrp, skId, e.getMessage(), e);
        }
    }

    // 채널로 byte[] 전송
    public static void sendChannelWithBytes(Channel ch, byte[] bytes) {
        try {

            SendDto send = new SendDto();
            send.setTotalBytes(bytes);
            ch.writeAndFlush(send);

        } catch (Exception e) {
            logger.error("sendChannelWithBytes exception isActive={}, isOpen={}, isWritable={}", ch.isActive(), ch.isOpen(), ch.isWritable());
            logger.error("sendChannelWithBytes exception :: {}", e);
        }
    }

    // 채널로 MSG 전송
    public static void sendChannelWithMsg(Channel ch, String msgId, SMap data) {
        SendDto send = new SendDto();
        send.setData(data);
        sendChannelWithMsg(ch,msgId,send);
    }
    // 채널로 MSG 전송
    public static void sendChannelWithMsg(Channel ch, String msgId, SendDto send) {
        try {
            send.setMsgId(msgId);
            ch.writeAndFlush(send);
        } catch (Exception e) {
            logger.error("sendChannelWithMsg exception isActive={}, isOpen={}, isWritable={}", ch.isActive(), ch.isOpen(), ch.isWritable());
            logger.error("sendChannelWithMsg exception :: {}", e);
        }
    }


    // PLC 한정 전송 : plc는 채널별로 read,write 포함 전부 큐잉전송
    public static void sendPlcSkAliasWithMsgId(String skId, String plcAlias, String msgId, SMap data) {
        ByteBuf buf = null;
        try {
            SocketMsgBodyVo body = SocketUtility.getMessageInfo("MSG_ID", msgId);
            if (body == null) {
                logger.info("sendPlcSkAliasWithMsgId :: null msgId={}", msgId);
                return;
            }

            SocketPlcAddrVo readInfo = SocketMain.plcReadMap.get(skId).stream().filter(item -> item.getAlias().equals(plcAlias)).findFirst().get();
            if (readInfo == null) {
                logger.info("sendPlcSkAliasWithMsgId :: null PLC Read Addr {}", plcAlias);
                return;
            }

            WritePlcDto plcDto = new WritePlcDto();
            plcDto.setAlias(plcAlias);
            plcDto.setAddr(readInfo.getAddr());
            plcDto.setMsgId(msgId);

            buf = Unpooled.buffer(body.getTotalBodyLengh());
            SocketUtility.writeBody(body.getMsgBodyList(), buf, data);
            plcDto.setTotalBytes(buf.array());

            ConcurrentLinkedQueue<WritePlcDto> que = SocketMain.plcWriteMap.get(skId);

            if (null != que && !que.isEmpty()) {
                que.add(plcDto);
            } else {
                que = new ConcurrentLinkedQueue<>();
                que.add(plcDto);
                SocketMain.plcWriteMap.put(skId, que);
            }
        } catch (Exception e) {
            logger.error("sendPlcSkAliasWithMsgId exception :: {}", e);
        } finally {
            if (buf != null) {
                buf.release();
            }
        }
    }

    public static void sendPlcSkAliasWithMsgId(String loopGrp, String skId, String msgId, WritePlcDto send) {
        try {
            Protocol protocol = SocketMain.protocolMap.get(loopGrp);
            if (protocol != null) {
                SocketLoopVo loop = protocol.getLoopInfo();
                send.setMsgId(msgId);
                List<Channel> ch = loop.getChlidChannel(skId);
                for (Channel channel : ch) {
                    channel.writeAndFlush(send);
                }
            } else {
                logger.error("sendPlcSkAliasWithMsgId exception :: loopGrp={} not found", loopGrp);
            }
        } catch (Exception e) {
            logger.error("sendPlcSkAliasWithMsgId exception :: loopGrp={}, skId={}, msgId={}, {}", loopGrp, skId, msgId, e.getMessage(), e);
        }
    }

    // HTTP server 프로토콜 전용  응답 전송 함수
    // HTTP 의 경우 루프단위 응답은 불가, 서버로 들어온 요청들 한해 채널 단위의 전송만 허용
    // HTTP의 경우 SK_BODY,SK_BODY_DT 에 추가해서 사용하지 않음. SK_IN 테이블 IN_MSG_ID 에 GET:/test/api 형식으로 URL만 등록하여 사용 BODY는 자유형
    public static void sendHttpServerResponse(Channel ch, ResponseHttpDto send) {
        try {
            if (ch.isActive() && ch.isOpen() && ch.isWritable()) {
                ch.writeAndFlush(send);
            } else {
                String skId = ch.attr(ChannelKeys.SK_ID).get();
                logger.info("sendHttpServerResponse fail!! :: skId={} isActive={}, isOpen={}, isWritable={}",
                        skId, ch.isActive(), ch.isOpen(), ch.isWritable());
            }
        } catch (Exception e) {
            logger.error("sendHttpServerResponse exception :: {}", e.getMessage(), e);
        }
    }

    /**
     * SendHttpDto → FullHttpRequest 변환 후 전송
     *
     * SendHttpDto.data 예약 키:
     *   HTTP_METHOD  : "GET" | "POST" | "PUT" | "DELETE"  (기본 POST)
     *   CONTENT_TYPE : "json" | "form" | "multipart"      (기본 json)
     *   FILE:필드명  : Map { filename, contentType, bytes } — multipart 전송 시 파일
     *
     * GET  → 나머지 data 키를 URL 쿼리스트링으로 추가, body 없음
     * POST json        → totalBytes 를 body 로 전송
     * POST form        → 나머지 data 키를 application/x-www-form-urlencoded 로 전송
     * POST multipart   → 나머지 data 키는 텍스트 필드, FILE:* 키는 파일 파트로 전송
     *  HTTP의 경우 SK_BODY,SK_BODY_DT 에 추가해서 사용하지 않음. SK_IN 테이블 IN_MSG_ID 에 GET:/test/api 형식으로 URL만 등록하여 사용 BODY는 자유형
     */
    // HTTP client 프로토콜 전용 요청 전송처리 EVENT 처리
//    public static void sendHttpClientRequest(String loopGrp, String reqUrl, ResponseHttpDto send) {
//        sendHttpClientRequest(loopGrp, null, reqUrl, send);
//    }
    // MSG_ID 가 곧 url.  GET:/api/test
//    public static void sendHttpClientRequest(String loopGrp, String skId, String reqUrl, ResponseHttpDto send) {
//        try {
//            Protocol protocol = SocketMain.protocolMap.get(loopGrp);
//            if (protocol != null) {
//                String[] msg = reqUrl.split(":");
//                send.setMethod(msg[0]); // GET
//                send.setMsgId(msg[1]); // test/api 형식의 url이 곧 메시지 아이디
//                protocol.sendEventSocket(skId, send);
//            } else {
//                logger.error("clientSendRequest exception :: loopGrp={} not found", loopGrp);
//            }
//        } catch (Exception e) {
//            logger.error("clientSendRequest exception :: loopGrp={}, skId={}, reqUrl={}, {}", loopGrp, skId, reqUrl, e.getMessage(), e);
//        }
//    }
}
