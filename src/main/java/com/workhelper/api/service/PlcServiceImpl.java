package com.workhelper.api.service;

import com.workhelper.api.config.IniConfig;
import com.workhelper.api.model.SMap;
import com.workhelper.api.socket.SendHelper;
import com.workhelper.api.socket.dto.CachingDto;
import com.workhelper.api.socket.dto.Snapshot;
import com.workhelper.api.socket.protocol.http.ContentTypes;
import com.workhelper.api.socket.protocol.http.client.dto.RequestHttpDto;
import com.workhelper.api.socket.protocol.http.client.dto.ResponseHttpDto;
import com.workhelper.api.socket.protocol.http.server.dto.ReciveHttpDto;
import com.workhelper.api.utils.RestUtils;
import com.workhelper.api.utils.TrustedProxyMatcher;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;


@Slf4j
@Service
public class PlcServiceImpl implements PlcService {

    Map<String, List<Map<String, String>>> alias;
    String plcIp;
    Set<String> acceptIp;
    Set<String> targetRanges;
    int plcPort;
    TrustedProxyMatcher trustedProxyMatcher;

    Map<String, CachingDto> cachingMap = new ConcurrentHashMap<>(); // 메인 캐싱
    private static final int MAX_PENDING_FLAGS = 3;
    private final Map<String, ArrayBlockingQueue<CachingDto>> pendingFlags = new ConcurrentHashMap<>();// 서브 캐싱
    // 서브 캐시 변경 감지용: key(plcAlias+rangeAlias)별로 마지막에 큐에 넣은 데이터
    private final Map<String, byte[]> lastFlagData = new ConcurrentHashMap<>();


    public PlcServiceImpl(
            @Value("${plc.request.ip}") String plcIp
            ,@Value("${trusted.proxy.cidr}") String trustedProxyCidr
            , @Value("${plc.request.port}") int plcPort
            , @Value("${plc.write.accept.ip}") Set<String> acceptIp
            , @Value("${plc.que.rangealias}") Set<String> targetRanges
    ) throws IOException {
        this.plcIp = plcIp;
        this.plcPort = plcPort;
        this.acceptIp = acceptIp;
        this.targetRanges = targetRanges;
        this.trustedProxyMatcher = new TrustedProxyMatcher(trustedProxyCidr);
        alias = IniConfig.loadFromWorkDir("plc.ini").getRangesByGroup();

        log.info("PlcServiceImpl acceptIp:{}", this.acceptIp);
        log.info("PlcServiceImpl plcIp:{}", this.plcIp);
        log.info("PlcServiceImpl plcPort:{}", this.plcPort);
        log.info("PlcServiceImpl targetRanges:{}", this.targetRanges);
        log.info("PlcServiceImpl trustedProxyCidr:{}", trustedProxyCidr);
        log.info("PlcServiceImpl ini:{} ", alias);
    }

    @Override
    public FullHttpResponse logicRead(ReciveHttpDto request) {
        FullHttpResponse res = null;
        long currentMs = System.currentTimeMillis();
        try {
            InetSocketAddress addr = (InetSocketAddress) request.getChannel().remoteAddress();
            String ip = addr.getAddress().getHostAddress();
            if (trustedProxyMatcher.isTrustedProxy(ip) && request.getRequest().headers().contains("X-Forwarded-For")) {
                ip = request.getRequest().headers().get("X-Forwarded-For").split(",")[0];
            }

            SMap<String, Object> bodys = request.getData();
            String plcAlias = bodys.getString("PLCALIAS");
            String rangeAlias = bodys.getString("RANGEALIAS");
            String pos = bodys.getString("POS");
            String length = bodys.getString("LENGTH");
            String key = plcAlias + rangeAlias + pos + length;

            // 동일한 요청한해 캐싱하여 최근값 보내기
            CachingDto rsltData = cachingMap.get(key);
            byte[] cachingData = null;
            long cachingUpd = 0;
            if (rsltData != null) {
                cachingData = rsltData.snapshot().getData();
                cachingUpd = rsltData.snapshot().getUpdDt();

                // 캐싱 데이터가 업데이트 마지노선을 넘길경우
                if (currentMs - cachingUpd > 1500) {
                    log.info("logicRead  too old cahcing data. send direct : plcalias:{},rangealias{}", plcAlias, rangeAlias);
                    return RestUtils.send(request.getRequest(), plcIp, plcPort);
                }
            }

            String cachingKey = String.join(":",plcAlias,rangeAlias);
            // 캐싱 대상 플래그를  다른 클라이언트로 재전달
            if (targetRanges.contains(cachingKey) && !acceptIp.contains(ip) && rsltData != null) {
                byte[] data = null;
                ArrayBlockingQueue<CachingDto> queue = pendingFlags.get(cachingKey);
                if (queue != null) {
                    synchronized (queue) {
                        CachingDto dto;
                        while ((dto = queue.poll()) != null) {
                            Snapshot snap = dto.snapshot();
                            if (currentMs - snap.getUpdDt() < 1200) {   // 800ms 넘은 변경은 버림
                                data = snap.getData();
                                log.info("logicRead queue send : plcalias:{}, rangealias:{}", plcAlias, rangeAlias);
                                break;
                            }
                        }
                    }
                }
                // 변경 건이 없으면 메인 캐싱 데이터 전송
                if (data == null) {
                    data = cachingData;
                    log.info("logicRead caching send : plcalias:{}, rangealias:{}", plcAlias, rangeAlias);
                }
                res = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.OK, Unpooled.wrappedBuffer(data));
            } else if (rsltData != null) {
                byte[] data = cachingData;
                long updDt = cachingUpd;
                long diff = currentMs - updDt;
                if (diff > 1000) {
                    // 캐싱해둔 데이터 보다 요청이 빠르게들어온 경우
                    log.info("logicRead  direct send : diff:{},plcalias:{},rangealias{}", diff, plcAlias, rangeAlias);
                    res = RestUtils.send(request.getRequest(), plcIp, plcPort);
                } else {
                    log.info("logicRead  caching send : diff:{},plcalias:{},rangealias{}", diff, plcAlias, rangeAlias);
                    res = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.valueOf(200), Unpooled.wrappedBuffer(data));
                }

            } else if (rsltData == null) {

                // 캐싱 대상이 없을 경우 요청 전파
                log.info("logicRead direct send : plcalias:{},rangealias{}", plcAlias, rangeAlias);
                res = RestUtils.send(request.getRequest(), plcIp, plcPort);

            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return res;
    }

    @Override
    public FullHttpResponse logicWrite(ReciveHttpDto request) {
        FullHttpResponse res = null;
        try {
            InetSocketAddress addr = (InetSocketAddress) request.getChannel().remoteAddress();
            String ip = addr.getAddress().getHostAddress();
            if (trustedProxyMatcher.isTrustedProxy(ip) && request.getRequest().headers().contains("X-Forwarded-For")) {
                ip = request.getRequest().headers().get("X-Forwarded-For").split(",")[0];
            }

            // 특정 ip 한해 요청 허용
            // 쓰기 요청을 했다는 것은 read 요청을 보낼거라는 것 이전 캐시 플래그 데이터를 다른 클라이언트로 뿌릴 예정
            if (acceptIp.contains(ip)) {
                log.info("logicWrite accept direct send : plcalias:{},rangealias{}");
                res = RestUtils.send(request.getRequest(), plcIp, plcPort);
            } else {
                // 그외는 ok 처리만 반환
                log.info("logicWrite virtual send : plcalias:{},rangealias{}");
                res = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.valueOf(200), Unpooled.wrappedBuffer("[DONE]".getBytes()));
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return res;
    }

    @Override
    public void mainCaching(ResponseHttpDto request) {
        String params = request.getParameter();
        String[] alias = params.split("/");
        String plcAlias = alias[0];
        String rangeAlias = alias[1];
        String pos = alias[2];
        String length = alias[3];
        String key = plcAlias + rangeAlias + pos + length;
        // 메인 처리 전용 캐싱
        cachingMap.compute(key, (k, dto) -> {
            if (dto == null) {
                return new CachingDto(request.getTotalBytes());
            }
            dto.setData(request.getTotalBytes());
            return dto;
        });
    }


    @Override
    public void subCaching(ResponseHttpDto request) {
        String[] alias = request.getParameter().split("/");
        String plcAlias = alias[0];
        String rangeAlias = alias[1];
        String pos = alias[2];
        String length = alias[3];
        String key = plcAlias + rangeAlias + pos + length;

        String cachingKey = String.join(":",plcAlias,rangeAlias);
        if (!targetRanges.contains(cachingKey)) {
            return;
        }

        byte[] incomingData = request.getTotalBytes();
        ArrayBlockingQueue<CachingDto> queue = pendingFlags.computeIfAbsent(cachingKey, k -> new ArrayBlockingQueue<>(MAX_PENDING_FLAGS));

        synchronized (queue) {
            // 직전에 넣은 데이터와 같으면 저장하지 않음
            if (Arrays.equals(lastFlagData.get(key), incomingData)) {
                return;
            }
            lastFlagData.put(key, incomingData.clone());

            CachingDto incoming = new CachingDto(incomingData);
            if (!queue.offer(incoming)) {
                queue.poll();          // 가득 차면 가장 오래된 변경 1건 제거
                queue.offer(incoming);
            }
            log.info("subCaching flag changed : plcalias:{}, rangealias:{}", plcAlias, rangeAlias);
        }
    }

    @Override
    public void scheduleRequest() {
        try {
            for (Map.Entry<String, List<Map<String, String>>> stringListEntry : alias.entrySet()) {
                String plcalias = stringListEntry.getKey();
                List<Map<String, String>> ranges = stringListEntry.getValue();
                for (int i = 0; i < ranges.size(); i++) {
                    Map<String, String> rangeMap = ranges.get(i);
                    SMap<String, Object> sendMap = new SMap<>();
                    //log.info("PLCALIAS:{}, RANG:{}",plcalias,rangeMap);
                    RequestHttpDto send = new RequestHttpDto();
                    String rangeAlias = rangeMap.get("RANGEALIAS").toString();
                    String pos = rangeMap.get("POS").toString();
                    String length = rangeMap.get("LENGTH").toString();
                    String parmas = String.join("/", plcalias, rangeAlias, pos, length);
                    send.setContentTy(ContentTypes.FORM);
                    sendMap.put("ASYNC", "TRUE");
                    sendMap.put("PLCALIAS", plcalias);
                    sendMap.put("RANGEALIAS", rangeAlias);
                    sendMap.put("COMMAND", "READ");
                    sendMap.put("POS", pos);
                    sendMap.put("LENGTH", length);
                    send.setData(sendMap);
                    send.setParameter(parmas);
                    SendHelper.sendLoopSkWithMsgId("REQ_CLIENT", "REQ_CLIENT", "PLC_RQUEST", send);
                }
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
