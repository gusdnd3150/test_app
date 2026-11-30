package com.workhelper.api.socket.vo;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
public class SocketVo { // 채널 obj

    private final String loopGrp;
    private final String skId;
    private final String eventGrp;
    private final String skIp;
    private final int skPort;
    private  String useYn;
    private  String trafficMonitor;
    private  String channelColor;
    private boolean isRunning = false;

    // 생성자: 모든 필드를 초기화 신규 객체는 반드시 생성자를 통해서 or 빌더로 생성해야함
    @Builder
    public SocketVo(
            String loopGrp,
            String skId,
            String eventGrp,
            String skIp,
            int skPort,
            String useYn,
            String trafficMonitor,
            String channelColor
    ) {
        this.loopGrp = loopGrp;
        this.skId = skId;
        this.eventGrp = eventGrp;
        this.skIp = skIp;
        this.skPort = skPort;
        this.useYn = useYn;
        this.trafficMonitor = trafficMonitor;
        this.channelColor = channelColor;
    }


    public void setUseYn(String useYn) {
        this.useYn = useYn;
    }
    public void setIsRunning(boolean isRunning) {
        this.isRunning = isRunning;
    }
    public boolean getIsRunning() {
        return isRunning;
    }
}

