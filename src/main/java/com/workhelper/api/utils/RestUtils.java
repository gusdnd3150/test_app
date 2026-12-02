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
            log.info("callRestApi Exception::" + e);
        } catch (Exception e) {
            log.error("RestUtility callRestApi Exception::", e);
        }
        return null;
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
            CloseableHttpClient client = HttpClients.custom()
                    .disableAutomaticRetries()
                    .disableRedirectHandling()
                    .disableContentCompression()
                    .disableCookieManagement()
                    .build();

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
                status = HttpResponseStatus.valueOf(
                        statusLine.getStatusCode(), statusLine.getReasonPhrase());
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
