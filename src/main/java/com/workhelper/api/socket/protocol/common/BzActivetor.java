package com.workhelper.api.socket.protocol.common;

import com.workhelper.api.config.AppContextProvider;
import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.vo.SocketEventVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

public class BzActivetor implements Runnable{

    SocketEventVo event;

    Logger logger = LoggerFactory.getLogger(BzActivetor.class);

    public BzActivetor(SocketEventVo event){
        this.event = event;
    }

    @Override
    public void run() {
        try {
            logger.info("BzActivetor action event info :: LOOP_GRP={}, BZ_METHOD ={}",event.getLoopGrp(),event.getBzMethod());
            SocketMain.actionRegistry.runAction(event.getBzMethod(), event);
        }catch (Exception e){
            logger.error("BzActivetor exception :: event={},{}",event,e);
        }
    }
}
