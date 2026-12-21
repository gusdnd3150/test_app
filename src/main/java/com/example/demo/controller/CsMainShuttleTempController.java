package com.example.demo.controller;

import com.example.demo.dto.SMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;


/**
 * as-is ALLINE PLC 프로그램(LIVE_FILE_ALLINE_PLC) 대체 컨트롤러
 * PlcTempController 와 같은 방식: 미들웨어 REST READ/WRITE → Core 메소드 직접 호출
 *
 * 1. 샤시_메인PLC (CS_MAIN, CSMA, 10.166.205.28)
 *    - TIME_SYNC : 매 주기 yyyyMMddHHmmss + "0" + 요일 쓰기
 *    - LIVE      : 0 이면 "01" 쓰기
 *    - CSMA/CSHI/CSHC_SIG : 1 이면 _DTM 읽고 → _SIG 에 "00" 쓰기 → CsPlcController.reciveCsMainPlcInSig
 *
 * 유틸(REST 호출, 워드↔문자 변환)은 TempUtils
 * Core 이식 시: package teia.spas.core.controller, SMap/TempUtils import 변경, 주석 처리된 @Autowired / Core 호출 해제
 *
 */
@Component
public class CsMainShuttleTempController {
	private static final Logger logger = LoggerFactory.getLogger(CsMainShuttleTempController.class);

	//@Autowired CsPlcController csPlcController;

	ScheduledThreadPoolExecutor csMainSch = new ScheduledThreadPoolExecutor(1); // 풀 고정을 위해
	ScheduledThreadPoolExecutor csMainStatusSch = new ScheduledThreadPoolExecutor(1); // 풀 고정을 위해

	int writeRetry = 5; // 쓰기 재시도 횟수 (as-is AL 서열/BodyNo 전송 기준, 샤시_메인은 미사용)
	SMap<String,Object> writeMap = new SMap<>();

	// 샤시_메인 (CS_MAIN)
	SMap<String,Object> csTimeSync = new SMap<>();
	SMap<String,Object> csLive = new SMap<>();
	List<SMap<String,Object>> csSigList = new ArrayList<>();
	SMap<String,SMap<String,Object>> csDtmMap = new SMap<>(); // SIG_CD → 일시 READ 파라미터

	public CsMainShuttleTempController(){

		// ---------------------------------------------------- 샤시_메인 (CS_MAIN)
		csTimeSync.put("PLCALIAS", "CS_MAIN");
		csTimeSync.put("RANGEALIAS", "TIME_SYNC"); // D2000~D2007
		csTimeSync.put("SIG_TY", "TIME_SYNC");
		csTimeSync.put("REVERSE", "Y");
		csTimeSync.put("LENGTH", 8);

		csLive.put("PLCALIAS", "CS_MAIN");
		csLive.put("RANGEALIAS", "LIVE"); // D2010
		csLive.put("COMMAND", "READ");
		csLive.put("SIG_TY", "LIVE");
		csLive.put("REVERSE", "Y");
		csLive.put("POS", 0);
		csLive.put("LENGTH", 1);
		csLive.put("ASYNC", "TRUE");

		SMap<String,Object> csmaSig = new SMap<>();
		csmaSig.put("PLCALIAS", "CS_MAIN");
		csmaSig.put("RANGEALIAS", "CSMA_SIG"); // D1900 메인도착(진입완료)
		csmaSig.put("COMMAND", "READ");
		csmaSig.put("SIG_TY", "CS_SIG");
		csmaSig.put("MAPP_CD", "CSMA");
		csmaSig.put("REVERSE", "Y");
		csmaSig.put("POS", 0);
		csmaSig.put("LENGTH", 1);
		csmaSig.put("ASYNC", "TRUE");
		csSigList.add(csmaSig);

		SMap<String,Object> csmaDtm = new SMap<>();
		csmaDtm.put("PLCALIAS", "CS_MAIN");
		csmaDtm.put("RANGEALIAS", "CSMA_DTM"); // D1910~D1916
		csmaDtm.put("COMMAND", "READ");
		csmaDtm.put("SIG_TY", "CS_DTM");
		csmaDtm.put("MAPP_CD", "CSMA");
		csmaDtm.put("REVERSE", "Y");
		csmaDtm.put("POS", 0);
		csmaDtm.put("LENGTH", 7);
		csmaDtm.put("ASYNC", "TRUE");
		csDtmMap.put("CSMA", csmaDtm);

		SMap<String,Object> cshiSig = new SMap<>();
		cshiSig.put("PLCALIAS", "CS_MAIN");
		cshiSig.put("RANGEALIAS", "CSHI_SIG"); // D1920 고속진입
		cshiSig.put("COMMAND", "READ");
		cshiSig.put("SIG_TY", "CS_SIG");
		cshiSig.put("MAPP_CD", "CSHI");
		cshiSig.put("REVERSE", "Y");
		cshiSig.put("POS", 0);
		cshiSig.put("LENGTH", 1);
		cshiSig.put("ASYNC", "TRUE");
		csSigList.add(cshiSig);

		SMap<String,Object> cshiDtm = new SMap<>();
		cshiDtm.put("PLCALIAS", "CS_MAIN");
		cshiDtm.put("RANGEALIAS", "CSHI_DTM"); // D1930~D1936
		cshiDtm.put("COMMAND", "READ");
		cshiDtm.put("SIG_TY", "CS_DTM");
		cshiDtm.put("MAPP_CD", "CSHI");
		cshiDtm.put("REVERSE", "Y");
		cshiDtm.put("POS", 0);
		cshiDtm.put("LENGTH", 7);
		cshiDtm.put("ASYNC", "TRUE");
		csDtmMap.put("CSHI", cshiDtm);

		SMap<String,Object> cshcSig = new SMap<>();
		cshcSig.put("PLCALIAS", "CS_MAIN");
		cshcSig.put("RANGEALIAS", "CSHC_SIG"); // D1940 고속진입완료
		cshcSig.put("COMMAND", "READ");
		cshcSig.put("SIG_TY", "CS_SIG");
		cshcSig.put("MAPP_CD", "CSHC");
		cshcSig.put("REVERSE", "Y");
		cshcSig.put("POS", 0);
		cshcSig.put("LENGTH", 1);
		cshcSig.put("ASYNC", "TRUE");
		csSigList.add(cshcSig);

		SMap<String,Object> cshcDtm = new SMap<>();
		cshcDtm.put("PLCALIAS", "CS_MAIN");
		cshcDtm.put("RANGEALIAS", "CSHC_DTM"); // D1950~D1956
		cshcDtm.put("COMMAND", "READ");
		cshcDtm.put("SIG_TY", "CS_DTM");
		cshcDtm.put("MAPP_CD", "CSHC");
		cshcDtm.put("REVERSE", "Y");
		cshcDtm.put("POS", 0);
		cshcDtm.put("LENGTH", 7);
		cshcDtm.put("ASYNC", "TRUE");
		csDtmMap.put("CSHC", cshcDtm);


		// 라이트 파라미터 공통처리
		writeMap.put("PLCALIAS", "");
		writeMap.put("RANGEALIAS", "");
		writeMap.put("VALUEARRAY", "");
		writeMap.put("POS", 0); // 고정
		writeMap.put("COMMAND", "WRITE"); // 고정
		writeMap.put("ASYNC", "TRUE"); // 고정

		csMainStatusSch.scheduleWithFixedDelay(()->{
			readCsMainPlcStatusData(new SMap<>());
		},5000,1000, TimeUnit.MILLISECONDS); // as-is 1500ms 주기
		
		csMainSch.scheduleWithFixedDelay(()->{
			readCsMainPlcData(new SMap<>());
		},5000,1000,TimeUnit.MILLISECONDS); // as-is 1500ms 주기
	}

	/**
	 * 샤시_메인PLC (as-is KHSShuttlePLC, SVC_ID 11)
	 * 시간동기화 → 생존 
	 */
	public SMap<String,Object> readCsMainPlcStatusData(SMap<String,Object> sMap){
		try {
			writeTimeSync(csTimeSync);
			checkLive(csLive);
		} catch (Exception e) {
			logger.error("readCsMainPlcStatusData schedule exception :: {}",e);
		}
		return null;
	}
	

	/**
	 * 샤시_메인PLC (as-is KHSShuttlePLC, SVC_ID 11)
	 * 신호 3종
	 */
	public SMap<String,Object> readCsMainPlcData(SMap<String,Object> sMap){
		try {
			for (SMap<String, Object> sig : csSigList) {
				try {
					readCsMainSignal(sig);
				} catch (Exception e) {
					logger.error("readCsMainPlcData {} 처리 에러 :: {}",sig.getString("RANGEALIAS"),e);
				}
			}
		} catch (Exception e) {
			logger.error("readCsMainPlcData schedule exception :: {}",e);
		}
		return null;
	}


	/**
	 * CSMA/CSHI/CSHC 신호 = 1 → 일시 읽기 → 신호 "00" 쓰기 → Core 호출
	 * as-is SHUTTLE_PLC_SIG : PROC_CD=CSMA, SIG_MODE, ONE_ZERO="1", OCCR_DTM
	 */
	public void readCsMainSignal(SMap<String,Object> sig) throws Exception {
		byte[] sigBt = readPlc(sig);
		if(sigBt == null) {
			return;
		}
		String sigStr = TempUtils.wordToAscii(sigBt, 0, 1, TempUtils.isReverse(sig));
		if(TempUtils.parseIntAsIs(sigStr) != 1) {
			return;
		}

		String sigCd = sig.getString("MAPP_CD");
		SMap<String,Object> dtm = csDtmMap.get(sigCd);
		byte[] dtmBt = readPlc(dtm);
		if(dtmBt == null) {
			return;
		}
		String occrDtm = TempUtils.wordToAscii(dtmBt, 0, dtm.getInt("LENGTH"), TempUtils.isReverse(dtm)).replace(' ', '0');
		logger.info("readCsMainSignal {} 신호 수신 sig:{}, OCCR_DTM:{}",sigCd,sigStr,occrDtm);

		//writePlcRetry(sig, TempUtils.asciiToWord("00", 1, TempUtils.isReverse(sig))); // 신호 클리어 (재시도)
		writePlc(sig, TempUtils.asciiToWord("00", 1, TempUtils.isReverse(sig))); // 신호 클리어 - as-is 와 동일하게 1회 전송 (KHSShuttlePLC.cs:150-151)

		SMap<String,Object> map = new SMap<>();
		map.put("PLC_TY", "CSMA");      // as-is PROC_CD 자리 (Core 는 PLC_TY 로 읽음)
		map.put("SIG_CD", sigCd);       // as-is SIG_MODE 자리
		map.put("IN_BODY_FLAG", "1");   // as-is ONE_ZERO 자리 (샤시는 "1" 고정)
		map.put("OCCR_DTM", occrDtm);
		logger.info("reciveCsMainPlcInSig :: {}",map);
		try {
			//csPlcController.reciveCsMainPlcInSig(map);
		} catch (Exception e) {
			logger.error("reciveCsMainPlcInSig exception :: {}",e);
		}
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
		write.put("VALUEARRAY", URLEncoder.encode(Base64.getEncoder().encodeToString(value), "UTF-8"));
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