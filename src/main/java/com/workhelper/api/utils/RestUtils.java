package com.workhelper.api.utils;

import com.workhelper.api.model.SMap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.http.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.Header;
import org.apache.http.HttpEntity;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.client.methods.RequestBuilder;
import org.apache.http.entity.ByteArrayEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.util.EntityUtils;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

@Slf4j
public class RestUtils {

    private static final int TIMEOUT_MS = 199;

    private static final Set<String> SKIP_HEADERS = new HashSet<>(Arrays.asList(
            "host", "content-length", "transfer-encoding", "connection",
            "keep-alive", "proxy-connection", "te", "trailer", "upgrade",
            "proxy-authenticate", "proxy-authorization", "expect"
    ));

    private final ExecutorService worker = Executors.newFixedThreadPool(100);

    // PlcMiddleware 중계용 공유 클라이언트: 요청마다 만들면 닫히지 않은 풀에 소켓이 쌓이므로 하나만 둔다.
    private static final PoolingHttpClientConnectionManager CONN_MANAGER;
    private static final CloseableHttpClient CLIENT;

    static {
        CONN_MANAGER = new PoolingHttpClientConnectionManager();
        CONN_MANAGER.setMaxTotal(200);
        CONN_MANAGER.setDefaultMaxPerRoute(100);          // 대상이 PlcMiddleware 하나뿐이라 route 한도를 크게
        CONN_MANAGER.setValidateAfterInactivity(1000);    // 1초 이상 쉰 연결은 재사용 전 끊김 여부 확인
        CLIENT = HttpClients.custom()
                .setConnectionManager(CONN_MANAGER)
                .evictExpiredConnections()
                .evictIdleConnections(30, TimeUnit.SECONDS) // 30초 이상 놀고 있는 연결 정리
                .disableAutomaticRetries()
                .disableRedirectHandling()
                .disableContentCompression()
                .disableCookieManagement()
                .build();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                CLIENT.close();
            } catch (IOException ignored) {
            }
        }, "RestUtils-client-close"));
    }




    // RANGEALIAS=ASPL_CD&POS=0&LENGTH=1&ASYNC=TRUE&PLCALIAS=LINE_PLC&COMMAND=READ&SIG_TY=LINE&MAPP_CD=LINE_ASPL_CD 형식의 문자열 파싱.
    public static Map<String, String> parseFormBody(String body)
            throws UnsupportedEncodingException {

        Map<String, String> params = new LinkedHashMap<>();
        if (body == null || body.isEmpty()) {
            return params;
        }
        for (String field : body.split("&")) {
            if (field.isEmpty()) {
                continue;
            }
            String[] pair = field.split("=", 2);
            String key = URLDecoder.decode(pair[0], "UTF-8");
            String value = pair.length == 2
                    ? URLDecoder.decode(pair[1], "UTF-8")
                    : "";
            if (params.containsKey(key)) {
                throw new IllegalArgumentException("Duplicate form parameter: " + key);
            }

            params.put(key, value);
        }
        return params;
    }

    /**
     * Takes ownership of copyRequest and releases it before returning.
     * This method blocks. Call it from a worker thread, outside the Netty event loop.
     */
    public static FullHttpResponse send(FullHttpRequest copyRequest, String targetUrl, int targetPort) throws IOException, URISyntaxException {
        Objects.requireNonNull(copyRequest, "copyRequest");
        try {
            CloseableHttpClient client = CLIENT;

            if (targetUrl == null || targetUrl.isEmpty() || targetPort < 1 || targetPort > 65535) {
                throw new IllegalArgumentException("Invalid target IP or port");
            }

            String requestTarget = copyRequest.uri();
//            if (!requestTarget.startsWith("/") || requestTarget.indexOf('#') >= 0) {
//                throw new IllegalArgumentException("Expected a path and optional query");
//            }

            URI origin = new URI("http", null, targetUrl, targetPort, null, null, null);
            URI target = URI.create(origin.toASCIIString() + requestTarget);
            RequestBuilder outgoing = RequestBuilder.create(copyRequest.method().name())
                    .setUri(target)
                    .setConfig(RequestConfig.custom()
                            .setConnectTimeout(TIMEOUT_MS)
                            .setConnectionRequestTimeout(TIMEOUT_MS)
                            .setSocketTimeout(TIMEOUT_MS)
                            .setNormalizeUri(false)
                            .build());

            Set<String> skipHeaders = new HashSet<>(SKIP_HEADERS);
            for (String value : copyRequest.headers().getAll("Connection")) {
                for (String name : value.split(",")) {
                    skipHeaders.add(name.trim().toLowerCase(Locale.ROOT));
                }
            }

            copyRequest.headers().forEach(header -> {
                if (!skipHeaders.contains(header.getKey().toLowerCase(Locale.ROOT))) {
                    outgoing.addHeader(header.getKey(), header.getValue());
                }
            });

            ByteBuf content = copyRequest.content();
            int bodyLength = content.readableBytes();

            if (bodyLength > 0 || HttpMethod.POST.equals(copyRequest.method())) {
                byte[] body = new byte[bodyLength];
                content.getBytes(content.readerIndex(), body);
                outgoing.setEntity(new ByteArrayEntity(body));
            }

            HttpUriRequest outbound = outgoing.build();
            byte[] responseBody;
            Header[] responseHeaders;
            HttpResponseStatus status;
            boolean headRequest = HttpMethod.HEAD.equals(copyRequest.method());
            try (CloseableHttpResponse upstream = client.execute(outbound)) {
                org.apache.http.StatusLine statusLine = upstream.getStatusLine();
                status = HttpResponseStatus.valueOf(statusLine.getStatusCode(), statusLine.getReasonPhrase());
                responseHeaders = upstream.getAllHeaders();
                int code = status.code();
                boolean noBody = headRequest || code < 200 || code == 204
                        || code == 205 || code == 304;
                HttpEntity entity = upstream.getEntity();
                responseBody = noBody || entity == null
                        ? new byte[0] : EntityUtils.toByteArray(entity);
            }

            Set<String> skipResponseHeaders = new HashSet<>(SKIP_HEADERS);
            skipResponseHeaders.remove("content-length");
            for (Header header : responseHeaders) {
                if ("Connection".equalsIgnoreCase(header.getName())) {
                    for (String name : header.getValue().split(",")) {
                        skipResponseHeaders.add(name.trim().toLowerCase(Locale.ROOT));
                    }
                }
            }

            FullHttpResponse response = new DefaultFullHttpResponse(copyRequest.protocolVersion(), status, Unpooled.wrappedBuffer(responseBody));
            boolean returned = false;
            try {
                int code = status.code();
                for (Header header : responseHeaders) {
                    String name = header.getName().toLowerCase(Locale.ROOT);
                    boolean preserveLength = code >= 200 && code != 204 && code != 205
                            && (headRequest || code == 304)
                            && HttpHeaderNames.CONTENT_LENGTH.contentEquals(name)
                            && !skipResponseHeaders.contains("content-length");
                    if (HttpHeaderNames.CONTENT_LENGTH.contentEquals(name)
                            ? preserveLength : !skipResponseHeaders.contains(name)) {
                        response.headers().add(name, header.getValue());
                    }
                }

                if (code == 205 || (code >= 200 && code != 204 && code != 304 && !headRequest)) {
                    HttpUtil.setContentLength(response, responseBody.length);
                }
                HttpUtil.setKeepAlive(response, HttpUtil.isKeepAlive(copyRequest));
                returned = true;
                return response;
            } finally {
                if (!returned) {
                    response.release();
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            // 디코더에서 해지할 예정
            // copyRequest.release();
        }
    }

}
