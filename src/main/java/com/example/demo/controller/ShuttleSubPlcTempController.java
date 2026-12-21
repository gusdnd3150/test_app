package com.example.demo.controller;

import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import com.example.demo.dto.SMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


/**
 * as-is ALLINE PLC 프로그램(LIVE_FILE_ALLINE_PLC) 중 셔틀_서브PLC1~6 (AL_SUB1~6) 대체 컨트롤러
 * PlcTempController 와 같은 방식: 미들웨어 REST READ/WRITE → Core 메소드 직접 호출
 *
 * as-is NewALPLC, SVC_ID 2,3,4,5,9,10 (PROC_CD AL01~AL06). 6대 모두 주소·처리 동일, IP / PROC_CD 만 다름
 *    AL_SUB1 AL01 10.167.10.54 / AL_SUB2 AL02 10.167.10.55 / AL_SUB3 AL03 10.167.10.58
 *    AL_SUB4 AL04 10.167.10.65 / AL_SUB5 AL05 10.167.10.74 / AL_SUB6 AL06 10.167.10.73
 *
 *  - TIME_SYNC : 매 주기 yyyyMMddHHmmss + "0" + 요일 쓰기                         (R6060~R6067)
 *  - LIVE      : 0 이면 "01" 쓰기                                                (R6070)
 *  - DONE_SIG  : 작업완료 "01" → "00" 쓰기 → AlPlcController.reciveProcPlcOk       (R6160)
 *  - RSLT_FLAG : 결과 생성 1 → 결과 읽기 → "00" 쓰기 → AlPlcController.reciveProcPlcRslt (R6110, REVERSE N)
 *      RSLT_DATA (R6100~R6158, 59워드 한 번에) + TOOL_ID (R6018)
 *  - BODY_WRITE : Core BodyNo → sendSubPlcBody 로 PLC 쓰기 (Commit 4자 + BodyNo 12자)  (R6050~R6057)
 *      Core AlPlcController.reciveMainPlcInSig 의 sendHandler.sendData("TCPS_AL_0x", "PROC_PLC_SEND_BODY", sendMap) 대신 호출
 *
 * 유틸(REST 호출, 워드↔문자 변환)은 TempUtils
 * Core 이식 시: package teia.spas.core.controller, SMap/TempUtils import 변경, 주석 처리된 @Autowired / Core 호출 해제
 * @author Administrator
 *
 */
@Component
public class ShuttleSubPlcTempController {
	private static final Logger logger = LoggerFactory.getLogger(ShuttleSubPlcTempController.class);

//	@Autowired AlPlcController alPlcController;

	static final int SUB_CNT = 6;

	// 스케줄러는 서브별로 각각 관리 (sub 묶음의 SUB_SCH / SUB_STATUS_SCH, as-is 도 PLC·기능별 스레드)

	int writeRetry = 5; // as-is BodyNo 전송 재시도 (NewALPLC.cs:561-580, 최초 1회 + 재시도 4회)
	SMap<String,Object> writeMap = new SMap<>();

	// 서브 PLC 별 묶음 : PLCALIAS, PROC_CD, SUB_SCH, SUB_STATUS_SCH, TIME_SYNC, LIVE, DONE_SIG, RSLT_FLAG, RSLT_DATA, TOOL_ID, BODY_WRITE
	List<SMap<String,Object>> subList = new ArrayList<>();

	// RSLT_DATA (R6100~R6158) 안의 항목 위치 (as-is GRP 2 주소, OFFSET = 주소 - R6100 워드)
	List<SMap<String,Object>> rsltFieldList = new ArrayList<>();

	public ShuttleSubPlcTempController(){

		for (int no = 1; no <= SUB_CNT; no++) {
			String alias = "AL_SUB" + no;
			SMap<String,Object> sub = new SMap<>();
			sub.put("PLCALIAS", alias);
			sub.put("PROC_CD", "AL0" + no);
			sub.put("SUB_SCH", new ScheduledThreadPoolExecutor(1));        // 체결결과·작업완료 (풀 고정을 위해)
			sub.put("SUB_STATUS_SCH", new ScheduledThreadPoolExecutor(1)); // 시간동기화·생존 (풀 고정을 위해)

			sub.put("TIME_SYNC", range(alias, "TIME_SYNC", "TIME_SYNC", null, "Y", 8)); // R6060~R6067
			sub.put("LIVE", range(alias, "LIVE", "LIVE", null, "Y", 1));               // R6070
			sub.put("DONE_SIG", range(alias, "DONE_SIG", "AL_SIG", null, "Y", 1));     // R6160 작업완료
			sub.put("RSLT_FLAG", range(alias, "RSLT_FLAG", "AL_SIG", null, "N", 1));   // R6110 PC Data Read OK (as-is REVERSE_DATA=N)
			sub.put("RSLT_DATA", range(alias, "RSLT_DATA", "RSLT", null, "Y", 59));    // R6100~R6158 결과 (as-is GRP 2)
			sub.put("TOOL_ID", range(alias, "TOOL_ID", "RSLT", "TOOL_ID_PLC", "Y", 1)); // R6018 Toolid (as-is 설정값 그대로 R6018)
			sub.put("BODY_WRITE", range(alias, "BODY_WRITE", "SEQ", null, "Y", 8));    // R6050~R6057 Commit(4) + BodyNo(12)
			subList.add(sub);
		}

		// RSLT_DATA 항목 (as-is ORD_ID 순, R6110 은 RSLT_FLAG 로 따로 읽음)
		rsltFieldList.add(field("DP_CMT_S", 0, 2));       // R6100 Commit번호
		rsltFieldList.add(field("BODY_NO_00", 2, 6));     // R6102 BodyNo
		rsltFieldList.add(field("PLC_MODE", 9, 1));       // R6109 PLC모드 (as-is ONE_ZERO → Core PLC_MODE)
		rsltFieldList.add(field("PROC_PLC_RSLT", 11, 1)); // R6111 종합판정결과
		rsltFieldList.add(field("OCCR_DTM", 12, 7));      // R6112 종합판정일시
		for (int t = 1; t <= 4; t++) {
			rsltFieldList.add(field("PROC_PLC_RSLT_0" + t, 19 + (t - 1) * 10, 10)); // R6119/R6129/R6139/R6149 TOOL 체결결과 20자
		}

		// 라이트 파라미터 공통처리
		writeMap.put("PLCALIAS", "");
		writeMap.put("RANGEALIAS", "");
		writeMap.put("VALUEARRAY", "");
		writeMap.put("POS", 0); // 고정
		writeMap.put("COMMAND", "WRITE"); // 고정
		writeMap.put("ASYNC", "TRUE"); // 고정

		for (SMap<String, Object> sub : subList) {
			ScheduledThreadPoolExecutor subStatusSch = (ScheduledThreadPoolExecutor) sub.get("SUB_STATUS_SCH");
			subStatusSch.scheduleWithFixedDelay(()->{
				readAlSubPlcStatus(sub);
			},5000,1000,TimeUnit.MILLISECONDS); // as-is 1500ms 주기

			ScheduledThreadPoolExecutor subSch = (ScheduledThreadPoolExecutor) sub.get("SUB_SCH");
			subSch.scheduleWithFixedDelay(()->{
				readAlSubPlcData(sub);
			},5000,1000,TimeUnit.MILLISECONDS); // as-is 1500ms 주기
		}
	}

	/** RANGE 파라미터 생성 (READ 기본값, WRITE 는 writePlc 에서 writeMap 사용) */
	private SMap<String,Object> range(String plcAlias, String rangeAlias, String sigTy, String mappCd, String reverse, int length) {
		SMap<String,Object> r = new SMap<>();
		r.put("PLCALIAS", plcAlias);
		r.put("RANGEALIAS", rangeAlias);
		r.put("COMMAND", "READ");
		r.put("SIG_TY", sigTy);
		if(mappCd != null) {
			r.put("MAPP_CD", mappCd);
		}
		r.put("REVERSE", reverse);
		r.put("POS", 0);
		r.put("LENGTH", length);
		r.put("ASYNC", "TRUE");
		return r;
	}


	/** RSLT_DATA 안의 항목 (OFFSET: 시작 워드, LENGTH: 워드 수) */
	private SMap<String,Object> field(String mappCd, int offset, int length) {
		SMap<String,Object> f = new SMap<>();
		f.put("MAPP_CD", mappCd);
		f.put("OFFSET", offset);
		f.put("LENGTH", length);
		return f;
	}


	/**
	 * 셔틀_서브PLC (as-is NewALPLC, NOPW 2개)
	 * 시간동기화 → 생존
	 */
	@SuppressWarnings("unchecked")
	public SMap<String,Object> readAlSubPlcStatus(SMap<String,Object> sub){
		try {
			writeTimeSync((SMap<String,Object>) sub.get("TIME_SYNC"));
			checkLive((SMap<String,Object>) sub.get("LIVE"));
		} catch (Exception e) {
			logger.error("readAlSubPlcStatus {} schedule exception :: {}",sub.getString("PLCALIAS"),e);
		}
		return null;
	}


	/**
	 * 셔틀_서브PLC (as-is NewALPLC, PRTW 2개)
	 * 체결결과 → 작업완료신호
	 */
	@SuppressWarnings("unchecked")
	public SMap<String,Object> readAlSubPlcData(SMap<String,Object> sub){
		try {
			readAlSubToolResult(sub);
		} catch (Exception e) {
			logger.error("readAlSubToolResult {} exception :: {}",sub.getString("PLCALIAS"),e);
		}
		try {
			readAlSubDoneSignal((SMap<String,Object>) sub.get("DONE_SIG"), sub.getString("PROC_CD"));
		} catch (Exception e) {
			logger.error("readAlSubDoneSignal {} exception :: {}",sub.getString("PLCALIAS"),e);
		}
		return null;
	}


	/**
	 * 체결결과: RSLT_FLAG == 1 → RSLT_DATA·TOOL_ID 읽기 → RSLT_FLAG "00" 쓰기 → Core 호출
	 * as-is GetToolDataResult / SendToToolData (NewALPLC.cs:57-181), ALPlcToolDataResult.GetDictionary
	 *  - RSLT_FLAG 는 as-is REVERSE_DATA=N, int.Parse == 1 일 때만
	 *  - 결과 값 변환이 실패하면(PLC모드 숫자 아님) as-is 는 "00" 도 쓰지 않고 전송도 안 함 → 다음 주기 재시도
	 */
	@SuppressWarnings("unchecked")
	public void readAlSubToolResult(SMap<String,Object> sub) throws Exception {
		SMap<String,Object> chk = (SMap<String,Object>) sub.get("RSLT_FLAG");
		byte[] chkBt = readPlc(chk);
		if(chkBt == null) {
			return;
		}
		if(TempUtils.parseIntAsIs(TempUtils.wordToAscii(chkBt, 0, 1, TempUtils.isReverse(chk))) != 1) {
			return;
		}
		logger.info("readAlSubToolResult {} 새 결과 데이터 생성됨",sub.getString("PLCALIAS"));

		// 결과 읽기 (as-is readMultiDataWord 1회, 하나라도 실패하면 처리 안 함)
		SMap<String,Object> data = (SMap<String,Object>) sub.get("RSLT_DATA");
		SMap<String,Object> toolId = (SMap<String,Object>) sub.get("TOOL_ID");
		byte[] dataBt = readPlc(data);
		byte[] toolIdBt = dataBt == null ? null : readPlc(toolId);
		if(dataBt == null || toolIdBt == null) {
			logger.error("readAlSubToolResult {} 결과 읽기 실패 RSLT_DATA:{}, TOOL_ID:{}",sub.getString("PLCALIAS"),dataBt != null,toolIdBt != null);
			return;
		}
		SMap<String,Object> raw = new SMap<>();
		for (SMap<String, Object> f : rsltFieldList) {
			raw.put(f.getString("MAPP_CD"), TempUtils.wordToAscii(dataBt, f.getInt("OFFSET"), f.getInt("LENGTH"), TempUtils.isReverse(data)));
		}
		raw.put("TOOL_ID_PLC", TempUtils.wordToAscii(toolIdBt, 0, 1, TempUtils.isReverse(toolId)));

		// as-is ALPlcToolDataResult.GetDictionary 와 같은 값 변환
		int plcMode = TempUtils.parseIntAsIs(raw.getString("PLC_MODE"));
		if(plcMode < 0) { // as-is int.Parse 예외 → "00" 쓰기 전에 중단
			logger.error("readAlSubToolResult {} PLC모드 숫자 아님 [{}] - 처리 안 함",sub.getString("PLCALIAS"),raw.getString("PLC_MODE"));
			return;
		}
		SMap<String,Object> map = new SMap<>();
		map.put("TOOL_ID_PLC", raw.getString("TOOL_ID_PLC"));
		map.put("PLC_MODE", String.valueOf(plcMode)); // as-is ONE_ZERO = int.Parse(R6109)
		map.put("DP_CMT_S", raw.getString("DP_CMT_S"));
		map.put("BODY_NO_00", raw.getString("BODY_NO_00").substring(0, 10) + "  "); // Substring(0,10).PadRight(12)
		map.put("PROC_PLC_RSLT", raw.getString("PROC_PLC_RSLT").replace('\0', ' ').trim());
		map.put("OCCR_DTM", raw.getString("OCCR_DTM").replace(' ', '0').trim());
		for (int t = 1; t <= 4; t++) {
			map.put("PROC_PLC_RSLT_0" + t, raw.getString("PROC_PLC_RSLT_0" + t).replace('\0', ' ').trim());
		}
		logger.info("readAlSubToolResult {} PLC 결과 :: {}",sub.getString("PLCALIAS"),map);

		writePlc(chk, TempUtils.asciiToWord("00", 1, TempUtils.isReverse(chk))); // 읽기완료 - as-is 1회 전송 (NewALPLC.cs:101-102)

		logger.info("reciveProcPlcRslt :: {}",map);
		try {
			//alPlcController.reciveProcPlcRslt(map);
		} catch (Exception e) {
			logger.error("reciveProcPlcRslt exception :: {}",e);
		}
	}


	/**
	 * 작업완료신호 "01" → 신호 "00" 쓰기 → Core 호출
	 * as-is GetSignal / SendToSignal (NewALPLC.cs:183-363), SIG_TYPE ToolCompleteSig (R*006160)
	 * as-is PROC_PLC_OK : PROC_CD, ONE_ZERO=int.Parse("01")="1", OCCR_DTM (일시 주소 없음 → PC 현재시각)
	 */
	public void readAlSubDoneSignal(SMap<String,Object> sig, String procCd) throws Exception {
		byte[] sigBt = readPlc(sig);
		if(sigBt == null) {
			return;
		}
		String sigStr = TempUtils.wordToAscii(sigBt, 0, 1, TempUtils.isReverse(sig));
		if(!"01".equals(sigStr)) { // as-is ONE_ZERO.Equals("01") (문자열 비교)
			return;
		}
		String occrDtm = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
		logger.info("readAlSubDoneSignal {} 작업완료신호 수신 sig:{}, OCCR_DTM:{}",sig.getString("PLCALIAS"),sigStr,occrDtm);

		writePlc(sig, TempUtils.asciiToWord("00", 1, TempUtils.isReverse(sig))); // 신호 클리어 - as-is 1회 전송 (NewALPLC.cs:253-258)

		SMap<String,Object> map = new SMap<>();
		map.put("PROC_CD", procCd);       // AL01~AL06
		map.put("IN_BODY_FLAG", "1");     // as-is ONE_ZERO 자리 (int.Parse("01") = "1")
		map.put("OCCR_DTM", occrDtm);
		logger.info("reciveProcPlcOk :: {}",map);
		try {
			//alPlcController.reciveProcPlcOk(map);
		} catch (Exception e) {
			logger.error("reciveProcPlcOk exception :: {}",e);
		}
	}


	/**
	 * Core → 서브PLC BodyNo 쓰기 (as-is GetBodyNoData / SendToBodyNo, NewALPLC.cs:491-589)
	 * Core AlPlcController.reciveMainPlcInSig 의 sendHandler.sendData("TCPS_AL_0x", "PROC_PLC_SEND_BODY", sendMap) 대신 호출
	 * sendMap : PROC_CD (AL01~AL06), DP_CMT_S, BODY_NO_00
	 *  - DP_CMT_S : 전문 4자, trim 후 4자 공백 채움 (4자 초과면 as-is 는 뒤 4자)
	 *  - BODY_NO_00 : 전문 12자, trim 후 12자 공백 채움
	 *  - Commit(4) + BodyNo(12) = 16자 → BODY_WRITE (R6050~R6057) 한 번에 쓰기, 실패 시 300ms 간격 최대 5회 (as-is 동일)
	 */
	public boolean sendSubPlcBody(SMap<String,Object> sendMap) {
		try {
			String procCd = sendMap.getString("PROC_CD");
			SMap<String,Object> sub = null;
			for (SMap<String, Object> s : subList) {
				if(s.getString("PROC_CD").equals(procCd)) {
					sub = s;
					break;
				}
			}
			if(sub == null) {
				logger.error("sendSubPlcBody PROC_CD 없음 :: {}",procCd);
				return false;
			}
			String cmt = fixMsg(sendMap.getString("DP_CMT_S"), 4);
			if(cmt.length() > 4) {
				cmt = cmt.substring(cmt.length() - 4);
			}
			String body = fixMsg(sendMap.getString("BODY_NO_00"), 12);
			String text = cmt + body;

			@SuppressWarnings("unchecked")
			SMap<String,Object> bodySend = (SMap<String,Object>) sub.get("BODY_WRITE");
			logger.info("sendSubPlcBody {} = [{}]",bodySend.getString("PLCALIAS"),text);
			if(!writePlc(bodySend, TempUtils.asciiToWord(text, bodySend.getInt("LENGTH"), TempUtils.isReverse(bodySend)))) {
				logger.error("sendSubPlcBody {} 최종 실패",bodySend.getString("PLCALIAS"));
				return false;
			}
			return true;
		} catch (Exception e) {
			logger.error("sendSubPlcBody exception :: {}",e);
			return false;
		}
	}

	/** as-is 전문 수신과 같게: 전문 길이로 자름(H6 고정길이) → trim → 오른쪽 공백 채움 */
	private String fixMsg(String value, int size) {
		String text = value == null ? "" : value;
		if(text.length() > size) {
			text = text.substring(0, size);
		}
		text = text.trim();
		while (text.length() < size) {
			text += " ";
		}
		return text;
	}


	// ======================================================== 공통 (생존 / 시간동기화)

	/** LIVE 값이 0 이면 "01" 쓰기 (as-is SendToPLCCheckConnectionSignal) */
	public void checkLive(SMap<String,Object> live) throws Exception {
		byte[] liveBt = readPlc(live);
		if(liveBt == null) {
			return;
		}
		if(TempUtils.parseIntAsIs(TempUtils.wordToAscii(liveBt, 0, 1, TempUtils.isReverse(live))) == 0) {
			writePlc(live, TempUtils.asciiToWord("01", 1, TempUtils.isReverse(live)));
		}
	}

	/** TIME_SYNC 에 yyyyMMddHHmmss + "0" + 요일(일=0) 쓰기 (as-is SendToPLCTimeSync) */
	public void writeTimeSync(SMap<String,Object> timeSync) throws Exception {
		LocalDateTime now = LocalDateTime.now();
		String text = now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + "0" + (now.getDayOfWeek().getValue() % 7);
		writePlc(timeSync, TempUtils.asciiToWord(text, timeSync.getInt("LENGTH"), TempUtils.isReverse(timeSync)));
	}


	// ======================================================== 미들웨어 READ / WRITE

	/** READ → Base64 디코딩 바이트 (실패/길이불일치 null) */
	public byte[] readPlc(SMap<String,Object> plc) throws Exception {
		StringBuffer response = TempUtils.callRestApi(plc);
		if(response == null) {
			return null;
		}
		String baseStr = response.toString().replace("[DONE]","").trim();
		byte[] totalBt = Base64.getDecoder().decode(baseStr);
		if(totalBt.length != plc.getInt("LENGTH") * 2) {
			logger.error("readPlc 길이 불일치 {}/{} LENGTH:{}, bytes:{}",plc.getString("PLCALIAS"),plc.getString("RANGEALIAS"),plc.getInt("LENGTH"),TempUtils.bytesToDecimalString(totalBt));
			return null;
		}
		return totalBt;
	}

	/** WRITE (POS=0 고정). VALUEARRAY 는 Base64 를 URL 인코딩('+' 보호) */
	public boolean writePlc(SMap<String,Object> plc, byte[] value) throws Exception {
		@SuppressWarnings("unchecked")
		SMap<String,Object> write = (SMap<String, Object>) writeMap.clone();
		write.put("PLCALIAS", plc.getString("PLCALIAS"));
		write.put("RANGEALIAS", plc.getString("RANGEALIAS"));
		write.put("VALUEARRAY", Base64.getEncoder().encodeToString(value));
		StringBuffer writeRes = TempUtils.callRestApi(write);
		return writeRes != null;
	}

	/** as-is 와 같이 실패 시 300ms 간격 재시도 */
	public boolean writePlcRetry(SMap<String,Object> plc, byte[] value) throws Exception {
		for (int i = 1; i <= writeRetry; i++) {
			if(writePlc(plc, value)) {
				return true;
			}
			logger.error("writePlcRetry 실패 {}/{} ({}/{})",plc.getString("PLCALIAS"),plc.getString("RANGEALIAS"),i,writeRetry);
			Thread.sleep(300);
		}
		return false;
	}

}
