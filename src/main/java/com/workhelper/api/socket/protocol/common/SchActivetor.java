package com.workhelper.api.socket.protocol.common;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.vo.ScheduleVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SchActivetor implements Runnable{

    ScheduleVo sch;

    Logger logger = LoggerFactory.getLogger(SchActivetor.class);

    public SchActivetor(ScheduleVo sch){
        this.sch = sch;
    }

    @Override
    public void run() {
        try {
            //logger.info("SchActivetor action sch info :: SCH_ID={}, BZ_METHOD ={}",sch.getSchId(),sch.getBzMethod());
            SocketMain.actionRegistry.runAction(sch.getBzMethod(), sch);
        }catch (Exception e){
            logger.error("SchActivetor exception :: sch={},{}",sch,e);
        }
    }
}
