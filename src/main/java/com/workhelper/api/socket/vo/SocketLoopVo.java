package com.workhelper.api.socket.vo;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import io.netty.channel.Channel;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.group.DefaultChannelGroup;
import io.netty.util.concurrent.GlobalEventExecutor;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Getter
@ToString
public class SocketLoopVo {

    final String pkgId;
    final String loopGrp;
    final String endPointRole; // server,client
    final String socketTy; // tcp,udp
    final String connType; // keep,event ...
    final String hdId;
    final String hdType;
    final int loopThrCnt; // I/O 처리 스래드
    final int wkThrCnt;  // 비즈니스 처리 스레드
    final String delimiter;
    final int maxLeng;
    final int minLeng;
    final String webskPath;
    final String loadType;
    String logYn;

    private ChannelGroup channelGroup;

    List<SocketVo> socketDtoList = Collections.synchronizedList(new ArrayList<>());
    List<SocketInVo> inMsgList = new CopyOnWriteArrayList<>();
    List<SocketHdVo> headerList = new CopyOnWriteArrayList<>();
    List<SocketEventVo> eventList =new CopyOnWriteArrayList<>();

    @JsonIgnore
    Logger logger = LoggerFactory.getLogger(SocketLoopVo.class);

    // 모든 필드를 생성자에서만 세팅
    @Builder
    public SocketLoopVo(
            String pkgId,
            String loopGrp,
            String endPointRole,
            String socketTy,
            String connType,
            String hdId,
            int loopThrCnt,
            String delimiter,
            int maxLeng,
            int minLeng,
            int wkThrCnt,
             String hdType,
             String webskPath,
             String loadType,
             String logYn
    ) {
        this.pkgId = pkgId;
        this.loopGrp = loopGrp;
        this.endPointRole = endPointRole;
        this.socketTy = socketTy;
        this.connType = connType;
        this.hdId = hdId;
        this.loopThrCnt = loopThrCnt;
        this.delimiter = delimiter;
        this.maxLeng = maxLeng;
        this.minLeng = minLeng;
        this.wkThrCnt = wkThrCnt;
        this.hdType = hdType;
        this.webskPath = webskPath;
        this.loadType = loadType;
        this.logYn = logYn;
        this.channelGroup = new DefaultChannelGroup(this.loopGrp, GlobalEventExecutor.INSTANCE,true);
    }

    public void setChildChannel(Channel ch){
        try {
            String connectTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            ch.attr(ChannelKeys.ACTIVE_TIME).set(connectTime);
            channelGroup.add(ch);
            //logger.info("setChildChannel  :: LOOP_GRP={} total connection size={}",this.loopGrp,this.channelGroup.size());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void removeChannel(Channel ch){
        try{
            channelGroup.remove(ch);
        } catch (Exception e) {
            logger.error("removeChannel  :: LOOP_GRP={} exception={}",this.loopGrp,e);
        }
    }

    public void createChannelGroup(){
        this.channelGroup = new DefaultChannelGroup(this.loopGrp, GlobalEventExecutor.INSTANCE,true);
    }

    public String getChannelSkId(Channel channel){
        try {
            return channel.attr(ChannelKeys.SK_ID).get();
        }catch (Exception e) {
            logger.error("getChannelSkId exception :: LOOP_GRP:{}, {}",this.loopGrp,channel);
        }
        return "";
    }

    public List<Channel> getChlidChannel(String skId){
        List<Channel> chList = new ArrayList<>();
        try{
            for (Channel ch : new ArrayList<>(channelGroup)){ // 스냅샷 처리
                String chSkId = getChannelSkId(ch);
                if (chSkId != null && chSkId.equals(skId)) {
                    chList.add(ch);
                }
            }
        } catch (Exception e) {
            logger.error("getChlidChannel exception :: LOOP_GRP:{}, {}",this.loopGrp,e);
        }
        return chList;
    }

    public ChannelGroup getChannelGroup() {
        return channelGroup;
    }

    public SocketEventVo getEvent(String eventType) {
        return eventList.stream()
                .filter(event -> event.getBzType().equals(eventType))
                .findFirst()
                .map(SocketEventVo::new) //복사본
                .orElse(null);
    }

    public synchronized void setLogYn(String  logYn){
        this.logYn = logYn;
    }

    public void setSkUseYn(String skId ,String  Yn){
        synchronized(this.socketDtoList){
            for (SocketVo socketVo : this.socketDtoList) {
                if (skId.equals(socketVo.getSkId())) {
                    socketVo.setUseYn(Yn);
                    break;
                }
            }
        }
    }

    public void setSocketDtoList(List<SocketVo> socketDtoList){
        synchronized (this.socketDtoList) {
            this.socketDtoList.clear();
            this.socketDtoList.addAll(socketDtoList);
        }
    }

    public void setInMsgList(List<SocketInVo> inMsgList){
        this.inMsgList = new CopyOnWriteArrayList<>(inMsgList);
    }

    public void setHeaderList(List<SocketHdVo> headerList){
        this.headerList = new CopyOnWriteArrayList<>(headerList);;
    }

    public void setEventList(List<SocketEventVo> eventList){
        this.eventList = new CopyOnWriteArrayList<>(eventList);
    }

    public SocketVo getSocketVo(String skId){
        return socketDtoList.stream()
                .filter(socketVo -> skId.equals(socketVo.getSkId()))
                .findFirst()
                .orElse(null);
    }

    public void addSocketVo(SocketVo socketVo){
        synchronized (this.socketDtoList) {
            this.socketDtoList.add(socketVo);
        }
    }
}
