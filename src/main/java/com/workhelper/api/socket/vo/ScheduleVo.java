package com.workhelper.api.socket.vo;


import com.workhelper.api.socket.protocol.common.ScheduleRunner;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;


@Getter
@Setter
@ToString
@Builder
public class ScheduleVo {

    String pkgId;
    String schId;
    String schJobType;
    int schJob;
    String bzMethod;
    String schDesc;
    String useYn;
    String regId;
    String updId;
    ScheduleRunner runner; // 실제 수행할 프로세스
    @Builder.Default
    boolean isRunning = false;

    public boolean getIsRunning() {
        return isRunning;
    }

    public void setIsRunning(boolean isRunning) {
        this.isRunning = isRunning;
    }

}
