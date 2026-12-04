package com.workhelper.api.socket.protocol.http.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.http.ContentTypes;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.socket.protocol.message.codec.MessageIf;
import com.workhelper.api.socket.vo.SocketInVo;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketMsgBodyVo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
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

import java.nio.charset.StandardCharsets;
import java.util.*;

public class HttpClientDecoder extends MessageToMessageDecoder<FullHttpResponse> {

    private final ObjectMapper mapper = new ObjectMapper();
    Logger logger = LoggerFactory.getLogger(HttpClientDecoder.class);
    final SocketLoopVo loop;

    public HttpClientDecoder(SocketLoopVo loop) {
        this.loop = loop;
    }


    @Override
    protected void decode(ChannelHandlerContext ctx, FullHttpResponse fullHttpResponse, List<Object> list) throws Exception {

        FullHttpResponse response = fullHttpResponse;
        String skId = ctx.channel().attr(ChannelKeys.SK_ID).get();
        try {
            FullHttpResponse resCopy = response.copy();
            String msgId = ctx.channel().attr(ChannelKeys.HTTP_REQ).get();
            String param = ctx.channel().attr(ChannelKeys.CH_PARAM).get();
            ByteBuf content = response.content();
            byte[] bytes = new byte[content.readableBytes()];
            content.readBytes(bytes);

            SocketMsgBodyVo bodyInfo = SocketUtility.getMessageInfo("MSG_ID", msgId);
            if (bodyInfo == null) {
                logger.info("LOOP_GRP:{}, decode msgId:{} are not found",this.loop.getLoopGrp(), msgId);
                throw new Exception("msgId:" + msgId + " are not found");
            }

            // charset 제거 (ex. application/json;charset=UTF-8)
             String contentType = response.headers().get(HttpHeaderNames.CONTENT_TYPE, "");
             int idx = contentType.indexOf(';');
             if (idx >= 0) {
                 contentType = contentType.substring(0, idx).trim();
             }
           //  logger.info("decode [alias] :: tt={}",contentType);
             ContentTypes type = ContentTypes.fromValue(contentType);

            int statusCode= response.status().code();
            ResponseHttpDto reciveDto = new ResponseHttpDto();
            reciveDto.setContentType(type);
            reciveDto.setSkId(skId);
            reciveDto.setResponseCode(statusCode);
            reciveDto.setMsgId(bodyInfo.getMsgId());
            reciveDto.setTotalBytes(bytes);
            reciveDto.setParameter(param);
            reciveDto.setResponse(resCopy);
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
            parseResponseData(bytes,type, reciveDto);

            if ("Y".equals(this.loop.getLogYn())) {
                String logs = SocketUtility.formatMessage("HTTP RESPONSE [ URL={0} , CONTENT_TYPE={1}, STATUS={2}, HEADERS={3}, TOTALBYTES={4}]",
                        bodyInfo.getMsgKeyVal(),type,statusCode,response.headers(),new String(bytes));
                logger.info("decode data:{}",logs);
                SocketUtility.logPacket(loop.getLoopGrp(), skId, msgId, " IN", logs);
            }

            list.add(reciveDto);
        } catch (Exception e) {
            logger.info("decode exception :: {}", e);
        }finally {
            HttpPoolLease.releaseOnce(ctx.channel());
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
    private void parseResponseData(byte[] content , ContentTypes contentType, ResponseHttpDto reciveDto) throws Exception {

        if(contentType == null){
            return;
        }
        String contentTyStr = contentType.getValue();

        if (contentTyStr.contains("json")) {
            reciveDto.setJson(mapper.readTree(content));

        } else if (contentTyStr.contains("xml")) {
            String xml = new String(content,StandardCharsets.UTF_8);
            reciveDto.getData().put("XML",xml);

        } else if (contentTyStr.startsWith("text/")) {

            String text = new String(content,StandardCharsets.UTF_8);
            reciveDto.getData().put("TEXT",text);

        } else if (contentTyStr.startsWith("image/")) {
            reciveDto.getData().put("IMAGE",content);
        } else if ("application/pdf".equals(contentType)) {
            reciveDto.getData().put("PDF",content);

        } else {
            // application/octet-stream 등 기타는 통 바이트 꺼내서 직접 처리할것
            // reciveDto.getTotalBytes()  << 컨트롤러에서 직접 처리
        }
    }

}
