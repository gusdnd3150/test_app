package com.workhelper.api.socket.protocol.http.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.http.client.dto.RequestHttpDto;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import com.workhelper.api.socket.vo.SocketVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.pool.FixedChannelPool;
import io.netty.handler.codec.MessageToMessageEncoder;
import io.netty.handler.codec.http.*;
import io.netty.handler.codec.http.multipart.HttpPostRequestEncoder;
import io.netty.handler.codec.http.multipart.MemoryFileUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class HttpClientEncoder extends MessageToMessageEncoder<RequestHttpDto> {

    private final ObjectMapper mapper = new ObjectMapper();
    Logger logger = LoggerFactory.getLogger(HttpClientEncoder.class);
    final SocketLoopVo loop;
    static String FILE_KEY_PREFIX = "files";

    public HttpClientEncoder(SocketLoopVo loop) {
        this.loop = loop;
    }

    @Override
    protected void encode(ChannelHandlerContext ctx, RequestHttpDto sendDtoDto, List<Object> list) throws Exception {
        Channel ch = ctx.channel();
        String skId = ctx.channel().attr(ChannelKeys.SK_ID).get();
        try {
            InetSocketAddress remote = (InetSocketAddress) ctx.channel().remoteAddress();
            if (sendDtoDto.getParameter() != null && !sendDtoDto.getParameter().equals("")) {
                ch.attr(ChannelKeys.CH_PARAM).set(sendDtoDto.getParameter());
            }

            ch.attr(ChannelKeys.HTTP_REQ).set(sendDtoDto.getMsgId()); // 해당 정보로 응답데이터 구분
            FullHttpRequest request = null;
            if (sendDtoDto.getRequest() != null) {
                request = sendDtoDto.getRequest(); // 다이렉트 메시지
            } else {
                request = sendHttpRequest(ctx.channel(), sendDtoDto);
            }

            list.add(request);

            if ("Y".equals(this.loop.getLogYn())) {
                String body = request.content().toString(StandardCharsets.UTF_8);
                String logs = SocketUtility.formatMessage("HTTP REQUEST [METHOD={0}, URI={1}, HEADERS={2}, BODY={3}]",request.method(),request.uri(),request.headers(),body);
                logger.info("encode {}:{} parameter={}, msgId={} target={}:{}",
                        loop.getLoopGrp(), skId, sendDtoDto.getParameter(), sendDtoDto.getMsgId(), remote.getHostString(), remote.getPort());
                SocketUtility.logPacket(loop.getLoopGrp(), skId, sendDtoDto.getMsgId(), "OUT", logs);
            }

        } catch (Exception e) {
            ch.close();
            logger.error("encode exception :: {}",e);
        }
    }


    /**
     * SendDto → FullHttpRequest 변환 후 전송
     * <p>
     * SendDto.data 예약 키:
     * HTTP_METHOD  : "GET" | "POST" | "PUT" | "DELETE"  (기본 POST)
     * CONTENT_TYPE : "json" | "form" | "multipart"      (기본 json)
     * FILE:필드명  : Map { filename, contentType, bytes } — multipart 전송 시 파일
     * <p>
     * GET  → 나머지 data 키를 URL 쿼리스트링으로 추가, body 없음
     * POST json        → totalBytes 를 body 로 전송
     * POST form        → 나머지 data 키를 application/x-www-form-urlencoded 로 전송
     * POST multipart   → 나머지 data 키는 텍스트 필드, FILE:* 키는 파일 파트로 전송 -- 준비중
     */
    public FullHttpRequest sendHttpRequest(Channel channel, RequestHttpDto sendDto) throws Exception {
        String contentType = sendDto.getContentType().toLowerCase();
        SocketMsgBodyVo body = SocketUtility.getMessageInfo("MSG_ID",sendDto.getMsgId());

        HttpMethod method = HttpMethod.valueOf(body.getMsgKeyType()); // GET,POST ...
        String basePath = body.getMsgKeyVal(); // URL,  '/api/test' 형식
        FullHttpRequest request = null;

        InetSocketAddress remote = (InetSocketAddress) channel.remoteAddress();
        String host = remote.getHostString();
        if (remote.getPort() != 80 && remote.getPort() != 443) {
            host += ":" + remote.getPort();
        }

        if (HttpMethod.GET.equals(method)) {
            request = sendGet( host, basePath, sendDto);
        } else if ("form".equals(contentType)) {
            request = sendForm( host, basePath, method, sendDto);
        } else {
            // 기본:POST JSON (totalBytes → body)
            request = sendJson( host, basePath, method, sendDto);
        }

        return request;
    }


    /**
     * GET — 나머지 data 키를 쿼리스트링으로 추가
     */
    private FullHttpRequest sendGet(String host, String basePath, RequestHttpDto send) {
        StringBuilder sb = new StringBuilder(basePath);
        boolean first = true;
        for (Map.Entry<String, Object> e : send.getData().entrySet()) {
            if (send.getMethod().equals(e.getKey()) || send.getContentType().equals(e.getKey())) continue;
            sb.append(first ? "?" : "&");
            sb.append(e.getKey()).append("=").append(e.getValue());
            first = false;
        }
        FullHttpRequest request = new DefaultFullHttpRequest(
                HttpVersion.HTTP_1_1, HttpMethod.GET, sb.toString(), Unpooled.EMPTY_BUFFER);
        request.headers().set(HttpHeaderNames.HOST, host);
        request.headers().set(HttpHeaderNames.CONTENT_LENGTH, 0);
        request.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.KEEP_ALIVE);
        return request;
    }

    /**
     * POST application/x-www-form-urlencoded
     */
    private FullHttpRequest sendForm( String host, String basePath, HttpMethod method, RequestHttpDto send) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Object> e : send.getData().entrySet()) {
            if (send.getMethod().equals(e.getKey()) || send.getContentType().equals(e.getKey())) continue;
            if (sb.length() > 0) sb.append("&");
            sb.append(e.getKey()).append("=").append(e.getValue());
        }
        byte[] body = sb.toString().getBytes(StandardCharsets.UTF_8);
        FullHttpRequest request = new DefaultFullHttpRequest(
                HttpVersion.HTTP_1_1, method, basePath, Unpooled.wrappedBuffer(body));
        request.headers().set(HttpHeaderNames.HOST, host);
        request.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/x-www-form-urlencoded; charset=UTF-8");
        request.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, body.length);
        request.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.KEEP_ALIVE);
        return request;
    }


    /**
     * POST application/json — data 맵 직렬화 → body
     */
    private FullHttpRequest sendJson( String host, String basePath, HttpMethod method, RequestHttpDto send) throws Exception {
        byte[] body = mapper.writeValueAsBytes(send.getData());
        FullHttpRequest request = new DefaultFullHttpRequest(
                HttpVersion.HTTP_1_1, method, basePath, Unpooled.wrappedBuffer(body));
        request.headers().set(HttpHeaderNames.HOST, host);
        request.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=UTF-8");
        request.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, body.length);
        request.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.KEEP_ALIVE);
        return request;
    }
}
