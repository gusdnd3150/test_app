package com.workhelper.api.socket.protocol.mitsubishi.conf;

import com.workhelper.api.socket.SocketMain;
import com.workhelper.api.socket.SocketUtility;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.dto.SendDto;
import com.workhelper.api.socket.dto.WritePlcDto;
import com.workhelper.api.socket.protocol.message.codec.mcMsg.McPacket;
import com.workhelper.api.socket.protocol.message.codec.mcMsg.McResponseDto;
import com.workhelper.api.socket.protocol.common.ChannelKeys;
import com.workhelper.api.socket.protocol.common.ChannelTraffic;
import com.workhelper.api.socket.vo.SocketLoopVo;
import com.workhelper.api.socket.vo.SocketPlcAddrVo;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class McPlcHandler extends ChannelInboundHandlerAdapter {

    SocketLoopVo dto;
    Logger logger = LoggerFactory.getLogger(McPlcHandler.class);

    // Netty I/O 스레드는 채널당 단일 스레드이므로 ArrayDeque로 충분
    private final Deque<SocketPlcAddrVo> requestQueue = new ArrayDeque<>();

    public McPlcHandler(SocketLoopVo dto) {
        this.dto = dto;
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        logger.error("exceptionCaught :: {}", cause.getMessage(), cause);
        ctx.close();
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        ReciveDto recive = (ReciveDto) msg;
        Channel ch = ctx.channel();

        String reqFlag = ch.attr(ChannelKeys.CH_PARAM).get();
        if ("READ".equals(reqFlag)) {
            storedPlcDataInMemory(ch, recive);
        }
        request(ch);
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        dto.removeChannel(ch);

        if (dto.getLogYn().equals("Y")) {
            SocketUtility.logConnChannel(dto.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"CLOSE",ch);
        }

        if (ch.attr(ChannelKeys.TRAFFIC_MONITOR).get().equals("Y")) {
            SocketMain.trafficMap.remove(ch);
        }

        String skId = ch.attr(ChannelKeys.SK_ID).get();
        if (skId != null) {
            SocketMain.plcWriteMap.remove(skId);
        }

        requestQueue.clear();

        logger.info("channelInactive :: {}", dto);
        ch.close();
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        Channel ch = ctx.channel();
        dto.setChildChannel(ch);

        if (dto.getLogYn().equals("Y")) {
            SocketUtility.logConnChannel(dto.getLoopGrp(),ch.attr(ChannelKeys.SK_ID).get(),"ACTIVE",ch);
        }
        if (ch.attr(ChannelKeys.TRAFFIC_MONITOR).get().equals("Y")) {
            SocketMain.trafficMap.put(ch, new ChannelTraffic());
        }

        request(ch);
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            IdleStateEvent event = (IdleStateEvent) evt;
            if (event.state() == IdleState.READER_IDLE) {
                logger.warn("READER_IDLE 감지 - 채널 종료 후 재연결 시도 :: skId={}",
                        ctx.channel().attr(ChannelKeys.SK_ID).get());
                ctx.close();
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    public void request(Channel ch) throws Exception {
        String skId = ch.attr(ChannelKeys.SK_ID).get();

        // WRITE 우선 처리
        ConcurrentLinkedQueue<WritePlcDto> writeQue = SocketMain.plcWriteMap.get(skId);
        WritePlcDto write = (writeQue != null) ? writeQue.poll() : null;
        if (write != null) {
            SendDto writeSend = McPacket.writeReqFrame(write.getAddr(), write.getTotalBytes());
            ch.attr(ChannelKeys.PLC_PARAM).set(write.getAlias());
            ch.writeAndFlush(writeSend);
            return;
        }

        // READ 큐가 비었으면 주소 목록으로 재채움 (순환 읽기)
        if (requestQueue.isEmpty()) {
            List<SocketPlcAddrVo> read = SocketMain.plcReadMap.get(skId);
            if (read != null) {
                requestQueue.addAll(read);
            }
        }

        try {
            SocketPlcAddrVo req = requestQueue.poll();
            if (req != null) {
                SendDto readSend = McPacket.readReqFrame(req.getAddr(), req.getReadCnt());
                ch.attr(ChannelKeys.PLC_PARAM).set(req.getAlias());
                ch.writeAndFlush(readSend);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void storedPlcDataInMemory(Channel ch, ReciveDto recive) {
        McResponseDto res = (McResponseDto) recive;
        if (res.getEndCode() != 0) {
            logger.warn("PLC 응답 오류 :: alias={}, endCode=0x{}, msg={}",
                    ch.attr(ChannelKeys.PLC_PARAM).get(),
                    Integer.toHexString(res.getEndCode()),
                    res.getErrorMessage());
            return;
        }

        String alias = ch.attr(ChannelKeys.PLC_PARAM).get();
        String skId  = ch.attr(ChannelKeys.SK_ID).get();
        List<SocketPlcAddrVo> list = SocketMain.plcReadMap.get(skId);
        for (SocketPlcAddrVo plcMap : list) {
            if (alias.equals(plcMap.getAlias())) {
                if (!Arrays.equals(plcMap.getBodyBytes(), recive.getTotalBytes())) {
                    plcMap.setData(recive.getData());
                    plcMap.setBodyBytes(recive.getTotalBytes());
                    logger.info("storedPlcDataInMemory :: skId={}, alias={}, address={},readCount={}, data={}, totalBytes={}"
                            ,plcMap.getSkId(), plcMap.getAlias(),plcMap.getAddr(),plcMap.getReadCnt(),plcMap.getData(),plcMap.getBodyBytes());
                }
                break;
            }
        }
    }
}