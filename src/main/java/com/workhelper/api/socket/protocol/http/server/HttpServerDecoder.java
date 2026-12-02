package com.workhelper.api.socket.protocol.http.server;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.vo.SocketInVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageDecoder;
import io.netty.handler.codec.http.*;
import io.netty.handler.codec.http.multipart.Attribute;
import io.netty.handler.codec.http.multipart.FileUpload;
import io.netty.handler.codec.http.multipart.HttpPostRequestDecoder;
import io.netty.handler.codec.http.multipart.InterfaceHttpData;
import io.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HttpServerDecoder extends MessageToMessageDecoder<FullHttpRequest> {

    private final ObjectMapper mapper = new ObjectMapper();
    Logger logger = LoggerFactory.getLogger(HttpServerDecoder.class);
    final SocketLoopVo loop;


    public HttpServerDecoder(SocketLoopVo loop) {
        this.loop = loop;
    }


    @Override
    protected void decode(ChannelHandlerContext ctx, FullHttpRequest fullHttpResponse, List<Object> list) throws Exception {
//          GET form 데이터 처리 (parseRequestData)
//          GET /api/data?name=kim          → URL 쿼리파라미터 파싱 (QueryStringDecoder)
//          GET /api/data + body form data  → HttpPostRequestDecoder 로 바디 form 도 파싱
//          POST application/x-www-form-urlencoded → form 파싱
//          POST multipart/form-data        → multipart 파싱
//          POST application/json 등        → 파싱 없이 totalBytes 에만 보존
//
//          bzMethod 매핑 우선순위 (resolveBzMethod)
//          1. MSG_ID — method 포함 (가장 정확)
//          2. 빈 inMsgId — 와일드카드 fallback
        boolean directRes = false; // 즉시응답
        FullHttpRequest request = fullHttpResponse;
//        logger.info("sadasdd ::: {}",request);
        boolean keepAlive = HttpUtil.isKeepAlive(request);

        try {
            FullHttpRequest copyRequest = request.copy();
            String skId = ctx.channel().attr(ChannelKeys.SK_ID).get();
            String trafficMonitor = ctx.channel().attr(ChannelKeys.TRAFFIC_MONITOR).get();
            String httpMethod = request.method().name(); // GET, POST, PUT, DELETE ...
            String rawUri = request.uri();
            String contentType = request.headers().get(HttpHeaderNames.CONTENT_TYPE, "");
            // URI 경로 추출 (/api/data?q=1 → api/data)
            String msgId = null;
            String path = rawUri.startsWith("/") ? rawUri.substring(1) : rawUri;
            int queryIdx = path.indexOf("?");
            if (queryIdx > 0) path = path.substring(0, queryIdx);
            String msgKeyVal = "/" + path;

            ReciveHttpDto reciveDto = new ReciveHttpDto();
            // method/content-type 에 따라 파라미터 파싱
            parseRequestData(request, rawUri, reciveDto); // request 초기화 부분 포함.
//            ByteBuf content = request.content();
//            byte[] bytes = new byte[content.readableBytes()];
//            content.readBytes(bytes);

            SocketMsgBodyVo bodyInfo = SocketUtility.getMessageInfo(httpMethod, msgKeyVal);
            if (bodyInfo == null) {
                throw new Exception(SocketUtility.formatMessage("HttpServerDecoder url:{0} are not found", msgKeyVal));
            }
            reciveDto.setMethod(httpMethod);
            reciveDto.setContentType(contentType);
            reciveDto.setPath(msgKeyVal);
            reciveDto.setSkId(skId);
            reciveDto.setUri(rawUri);
            reciveDto.setMsgId(bodyInfo.getMsgId());
            reciveDto.setKeepAlive(keepAlive);
            reciveDto.setRequest(copyRequest);
            for (SocketInVo in : this.loop.getInMsgList()) {
                if (in.getInMsgId() != null && in.getInMsgId().equals(reciveDto.getMsgId())) {
                    reciveDto.setBzMethod(in.getBzMethod());
                    break;
                }
            }
            if (reciveDto.getBzMethod() == null) {
                for (SocketInVo in : this.loop.getInMsgList()) {
                    if (in.getInMsgId() == null || in.getInMsgId().isEmpty()) {
                        reciveDto.setBzMethod(in.getBzMethod());
                        break;
                    }
                }
            }
            // method/content-type 에 따라 파라미터 파싱
            //parseRequestData(request, rawUri, reciveDto);

            list.add(reciveDto);

            if ("Y".equals(loop.getLogYn())) {
                logger.info("channelRead {}:{} method={} path={} data={}",
                        loop.getLoopGrp(), skId, httpMethod, msgKeyVal, reciveDto.getData());
                SocketUtility.logPacket(loop.getLoopGrp(), skId, msgId, " IN", reciveDto.getTotalBytes());
            }
        } catch (Exception e) {
            ObjectNode node = mapper.createObjectNode();
            node.put("result", "fail");
            node.put("message", e.getMessage());
            sendResponse(node.toString(), ctx.channel(), HttpResponseStatus.INTERNAL_SERVER_ERROR, keepAlive);
            request.release();
        }
    }


    public void sendResponse(String message, Channel ch, HttpResponseStatus stat, boolean keepalive) {
        FullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, stat, Unpooled.copiedBuffer(message, CharsetUtil.UTF_8));
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json; charset=UTF-8");
        response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, response.content().readableBytes());

        if (keepalive) {
            HttpUtil.setKeepAlive(response, true);
//            ch.writeAndFlush(response);
            // 킵모드를 사용하지만 일부 요청에서 채널을 재사용하지않고 보내기 때문에 일단 끊음.
            ch.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
        } else {
            ch.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
        }
    }

    /**
     * HTTP method / Content-Type 에 따라 파라미터를 ReciveHttpDto.data 에 파싱
     * <p>
     * GET  : URL 쿼리파라미터 + 바디에 form 데이터가 있으면 함께 파싱
     * POST application/x-www-form-urlencoded : form 데이터 파싱
     * POST multipart/form-data               : multipart form 파싱
     * 그 외 (application/json 등)            : raw bytes 만 totalBytes 에 보존
     */
    private void parseRequestData(FullHttpRequest request, String rawUri, ReciveHttpDto reciveDto) throws Exception {
        HttpMethod method = request.method();
        String contentType = request.headers().get(HttpHeaderNames.CONTENT_TYPE, "");

        // URL 쿼리파라미터 — GET/POST 모두 항상 파싱
        QueryStringDecoder queryDecoder = new QueryStringDecoder(rawUri);
        for (Map.Entry<String, List<String>> entry : queryDecoder.parameters().entrySet()) {
            reciveDto.getData().put(entry.getKey(), entry.getValue().size() == 1
                    ? entry.getValue().get(0)
                    : entry.getValue());
        }

        if (request.content().readableBytes() == 0) {
            return;
        }

        // form 데이터 파싱 대상:
        //   - GET/POST 에 form body 가 있는 경우 (application/x-www-form-urlencoded, multipart/form-data)
        if (contentType.contains("application/json")) {

            ByteBuf content = request.content();
            byte[] bytes = new byte[content.readableBytes()];
            content.readBytes(bytes);

            String json = new String(bytes,StandardCharsets.UTF_8);
            JsonNode root = mapper.readTree(json);
            reciveDto.setJson(root);
            reciveDto.setTotalBytes(bytes);

        }else if (contentType.contains("application/x-www-form-urlencoded")) {
            ByteBuf content = request.content();
            byte[] bytes = new byte[content.readableBytes()];
            content.readBytes(bytes);
            reciveDto.setTotalBytes(bytes);
            String strBytes = new String(bytes,StandardCharsets.UTF_8);
            if (strBytes != null && !strBytes.isEmpty()) {
                for (String field : strBytes.split("&")) {
                    if (field.isEmpty()) {
                        continue;
                    }
                    String[] pair = field.split("=", 2);
                    String key = URLDecoder.decode(pair[0], "UTF-8");
                    String value = pair.length == 2 ? pair[1]: "";
                    reciveDto.getData().put(key,value);
                }
            }
        }else if (contentType.contains("multipart/form-data")) {
            HttpPostRequestDecoder formDecoder = null;
            try {
                formDecoder = new HttpPostRequestDecoder(request);
                for (InterfaceHttpData data : formDecoder.getBodyHttpDatas()) {
                    if (data.getHttpDataType() == InterfaceHttpData.HttpDataType.Attribute) {
                        // 일반 텍스트 필드
                        Attribute attr = (Attribute) data;
                        reciveDto.getData().put(attr.getName(), attr.getValue());

                    } else if (data.getHttpDataType() == InterfaceHttpData.HttpDataType.FileUpload) {
                        // 파일 필드 — 파일명/타입/바이트를 맵으로 묶어서 저장
                        // 여러 파일이면 "FILE:파일필드명_0", "FILE:파일필드명_1" ... 으로 구분
                        FileUpload fileUpload = (FileUpload) data;
                        if (fileUpload.isCompleted()) {
                            // 컨트롤러에서 파일 꺼내기
//                                  Map<String, Object> file = (Map<String, Object>) reciveDto.getData().get("FILE:avatar");
//                                  byte[]  fileBytes    = (byte[]) file.get("bytes");
//                                  String  fileName     = (String) file.get("filename");
//                                  String  contentType  = (String) file.get("contentType");
                            Map<String, Object> fileInfo = new LinkedHashMap<>();
                            fileInfo.put("filename", fileUpload.getFilename());
                            fileInfo.put("contentType", fileUpload.getContentType());
                            fileInfo.put("bytes", fileUpload.get()); // byte[]

                            String fileKey = "FILE:" + fileUpload.getName();
                            // 같은 필드명으로 여러 파일이 오면 리스트로 합산
                            Object existing = reciveDto.getData().get(fileKey);
                            if (existing == null) {
                                reciveDto.getData().put(fileKey, fileInfo);
                            } else if (existing instanceof List) {
                                ((java.util.List<Object>) existing).add(fileInfo);
                            } else {
                                List<Object> list = new ArrayList<>();
                                list.add(existing);
                                list.add(fileInfo);
                                reciveDto.getData().put(fileKey, list);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                logger.warn("parseRequestData form decode fail :: {}", e.getMessage());
            } finally {
                if (formDecoder != null) formDecoder.destroy();
            }
        }

        // 잔여 버퍼 초기화
        if(request.content().readableBytes() > 0){
            ByteBuf content = request.content();
            byte[] bytes = new byte[content.readableBytes()];
            content.readBytes(bytes);
            logger.info("parseRequestData unsolved data bytes ={}",new String(bytes));
        }

    }

}
