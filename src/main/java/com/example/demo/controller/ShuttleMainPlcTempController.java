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
 * as-is ALLINE PLC 프로그램(LIVE_FILE_ALLINE_PLC) 중 셔틀(AL) PLC 대체 컨트롤러  :: reciveMainPlcInSig
 * PlcTempController 와 같은 방식: 미들웨어 REST READ/WRITE → Core 메소드 직접 호출
 *
 * 1. 셔틀_메인PLC (AL_MAIN, AL00, 10.167.10.57) - as-is NewALPLC, SVC_ID 1
 *    - TIME_SYNC : 매 주기 yyyyMMddHHmmss + "0" + 요일 쓰기                (D1200~D1207)
 *    - LIVE      : 0 이면 "01" 쓰기                                       (D1210)
 *    - CARIN_SIG : "01" 이면 CARIN_DTM 읽고 → "00" 쓰기 → AlPlcController.reciveMainPlcInSig (D1000, D1010~D1016)
 *    - SEQ_BODY_00~07, SEQ_DTM : Core 서열 → sendMainPlcBody 로 PLC 쓰기   (D1100~D1187)
 *      Core AlPlcController.reciveMainPlcInSig 의 sendHandler.sendData("TCPS_AL_MAIN", "MAIN_PLC_SEND_BODY", bMap) 대신 호출
 *
 * 2. 셔틀_서브PLC1~6 (AL_SUB1~6) - 추후
 *
 * 유틸(REST 호출, 워드↔문자 변환)은 TempUtils
 * Core 이식 시: package teia.spas.core.controller, SMap/TempUtils import 변경, 주석 처리된 @Autowired / Core 호출 해제
 * @author Administrator
 *
 */
@Component
public class ShuttleMainPlcTempController {
	private static final Logger logger = LoggerFactory.getLogger(ShuttleMainPlcTempController.class);

//	@Autowired AlPlcController alPlcController;

	ScheduledThreadPoolExecutor alMainSch = new ScheduledThreadPoolExecutor(1); // 풀 고정을 위해
	ScheduledThreadPoolExecutor alMainStatusSch = new ScheduledThreadPoolExecutor(1); // 풀 고정을 위해
	
	
	int writeRetry = 5; // as-is 서열 전송 재시도 (NewALPLC.cs:461-479, 최초 1회 + 재시도 4회)
	SMap<String,Object> writeMap = new SMap<>();

	// 셔틀_메인 (AL_MAIN)
	SMap<String,Object> alMainTimeSync = new SMap<>(); // 시간 동기화
	SMap<String,Object> alMainLive = new SMap<>();  // 생존확인
	SMap<String,Object> alMainCarInSig = new SMap<>();
	SMap<String,Object> alMainCarInDtm = new SMap<>();
	List<SMap<String,Object>> alMainSeqList = new ArrayList<>(); // SEQ_BODY_00~07, SEQ_DTM (쓰기 순서 = as-is 주소 순서)

	public ShuttleMainPlcTempController(){

		// ---------------------------------------------------- 셔틀_메인 (AL_MAIN)
		alMainTimeSync.put("PLCALIAS", "AL_MAIN");
		alMainTimeSync.put("RANGEALIAS", "TIME_SYNC"); // D1200~D1207
		alMainTimeSync.put("SIG_TY", "TIME_SYNC");
		alMainTimeSync.put("REVERSE", "Y");
		alMainTimeSync.put("LENGTH", 8);

		alMainLive.put("PLCALIAS", "AL_MAIN");
		alMainLive.put("RANGEALIAS", "LIVE"); // D1210
		alMainLive.put("COMMAND", "READ");
		alMainLive.put("SIG_TY", "LIVE");
		alMainLive.put("REVERSE", "Y");
		alMainLive.put("POS", 0);
		alMainLive.put("LENGTH", 1);
		alMainLive.put("ASYNC", "TRUE");

		alMainCarInSig.put("PLCALIAS", "AL_MAIN");
		alMainCarInSig.put("RANGEALIAS", "CARIN_SIG"); // D1000 진입완료신호
		alMainCarInSig.put("COMMAND", "READ");
		alMainCarInSig.put("SIG_TY", "AL_SIG");
		alMainCarInSig.put("REVERSE", "Y");
		alMainCarInSig.put("POS", 0);
		alMainCarInSig.put("LENGTH", 1);
		alMainCarInSig.put("ASYNC", "TRUE");

		alMainCarInDtm.put("PLCALIAS", "AL_MAIN");
		alMainCarInDtm.put("RANGEALIAS", "CARIN_DTM"); // D1010~D1016 진입완료일시
		alMainCarInDtm.put("COMMAND", "READ");
		alMainCarInDtm.put("SIG_TY", "AL_DTM");
		alMainCarInDtm.put("REVERSE", "Y");
		alMainCarInDtm.put("POS", 0);
		alMainCarInDtm.put("LENGTH", 7);
		alMainCarInDtm.put("ASYNC", "TRUE");

		for (int i = 0; i <= 7; i++) {
			SMap<String,Object> seqBody = new SMap<>();
			seqBody.put("PLCALIAS", "AL_MAIN");
			seqBody.put("RANGEALIAS", "SEQ_BODY_0" + i); // D1100 + i*10 ~ +5 (0~7 공정 BodyNo 12자)
			seqBody.put("SIG_TY", "SEQ");
			seqBody.put("MAPP_CD", "BODY_NO_0" + i); // Core MAIN_PLC_SEND_BODY 키
			seqBody.put("REVERSE", "Y");
			seqBody.put("LENGTH", 6);
			alMainSeqList.add(seqBody);
		}
		SMap<String,Object> seqDtm = new SMap<>();
		seqDtm.put("PLCALIAS", "AL_MAIN");
		seqDtm.put("RANGEALIAS", "SEQ_DTM"); // D1180~D1187 서열전송일시 16자
		seqDtm.put("SIG_TY", "SEQ");
		seqDtm.put("MAPP_CD", "OCCR_DTM");
		seqDtm.put("REVERSE", "Y");
		seqDtm.put("LENGTH", 8);
		alMainSeqList.add(seqDtm);


		// 라이트 파라미터 공통처리
		writeMap.put("PLCALIAS", "");
		writeMap.put("RANGEALIAS", "");
		writeMap.put("VALUEARRAY", "");
		writeMap.put("POS", 0); // 고정
		writeMap.put("COMMAND", "WRITE"); // 고정
		writeMap.put("ASYNC", "TRUE"); // 고정
		
		alMainStatusSch.scheduleWithFixedDelay(()->{
			readAlMainPlcStatus(new SMap<>());
		},5000,1000,TimeUnit.MILLISECONDS); // as-is 1500ms 주기

		alMainSch.scheduleWithFixedDelay(()->{
			readAlMainPlcData(new SMap<>());
		},5000,1000,TimeUnit.MILLISECONDS); // as-is 1500ms 주기
	}
	
	/**
	 * 셔틀_메인PLC (as-is NewALPLC, SVC_ID 1)
	 * 시간동기화 → 생존 → 진입완료신호
	 */
	public SMap<String,Object> readAlMainPlcStatus(SMap<String,Object> sMap){
		try {
			writeTimeSync(alMainTimeSync);
			checkLive(alMainLive);
		} catch (Exception e) {
			logger.error("readAlMainPlcStatus schedule exception :: {}",e);
		}
		return null;
	}


	/**
	 * 셔틀_메인PLC (as-is NewALPLC, SVC_ID 1)
	 * 시간동기화 → 생존 → 진입완료신호
	 */
	public SMap<String,Object> readAlMainPlcData(SMap<String,Object> sMap){
		try {
			readAlMainCarInSignal(alMainCarInSig);
		} catch (Exception e) {
			logger.error("readAlMainPlcData schedule exception :: {}",e);
		}
		return null;
	}


	/**
	 * 진입완료신호 "01" → 일시 읽기 → 신호 "00" 쓰기 → Core 호출
	 * as-is GetSignal / SendToSignal (NewALPLC.cs:183-363), ALPlcSigDataResult
	 * as-is MAIN_PLC_IN_SIG : ONE_ZERO=int.Parse("01")="1", OCCR_DTM (PROC_CD 는 작업완료신호만 보냄)
	 */
	public void readAlMainCarInSignal(SMap<String,Object> sig) throws Exception {
		byte[] sigBt = readPlc(sig);
		if(sigBt == null) {
			return;
		}
		String sigStr = TempUtils.wordToAscii(sigBt, 0, 1, TempUtils.isReverse(sig));
		if(!"01".equals(sigStr)) { // as-is ONE_ZERO.Equals("01") (문자열 비교)
			return;
		}

		byte[] dtmBt = readPlc(alMainCarInDtm);
		if(dtmBt == null) {
			return;
		}
		String occrDtm = TempUtils.wordToAscii(dtmBt, 0, alMainCarInDtm.getInt("LENGTH"), TempUtils.isReverse(alMainCarInDtm));
		if(occrDtm.trim().length() == 0) { // as-is: 일시가 비어 있으면 현재시각
			occrDtm = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
		}
		occrDtm = occrDtm.replace(' ', '0');
		logger.info("readAlMainCarInSignal 진입완료신호 수신 sig:{}, OCCR_DTM:{}",sigStr,occrDtm);

		writePlc(sig, TempUtils.asciiToWord("00", 1, TempUtils.isReverse(sig))); // 신호 클리어 - as-is 1회 전송 (NewALPLC.cs:255-258)

		SMap<String,Object> map = new SMap<>();
		map.put("IN_BODY_FLAG", "1");   // as-is ONE_ZERO 자리 (int.Parse("01") = "1")
		map.put("OCCR_DTM", occrDtm);
		logger.info("reciveMainPlcInSig :: {}",map);
		try {
			//alPlcController.reciveMainPlcInSig(map);
		} catch (Exception e) {
			logger.error("reciveMainPlcInSig exception :: {}",e);
		}
	}


	/**
	 * Core → 메인PLC 서열 쓰기 (as-is GetMESBodySequanceData / SendToMESBodySequance, NewALPLC.cs:365-489)
	 * Core AlPlcController.reciveMainPlcInSig 의 sendHandler.sendData("TCPS_AL_MAIN", "MAIN_PLC_SEND_BODY", bMap) 대신 호출
	 * bMap : BODY_NO_00 ~ BODY_NO_07 (12자), OCCR_DTM (yyyyMMddHHmmss)
	 *  - BODY_NO : trim 후 12자 오른쪽 공백 채움
	 *  - OCCR_DTM : 14자 + "0" + 요일(일=0) = 16자
	 *  - 쓰기 실패 시 300ms 간격 최대 5회 (as-is 동일)
	 */
	public boolean sendMainPlcBody(SMap<String,Object> bMap) {
		boolean result = true;
			for (SMap<String, Object> seq : alMainSeqList) {
				try {
				String key = seq.getString("MAPP_CD");
				String text = bMap.getString(key) == null ? "" : bMap.getString(key);
				int msgSize = "OCCR_DTM".equals(key) ? 14 : 12; // as-is 전문 고정길이 (TB_SK_MSG_VAL BODY_NO_0x=12, OCCR_DTM=14)
				if(text.length() > msgSize) {
					text = text.substring(0, msgSize);
				}
				text = text.trim();
				if("OCCR_DTM".equals(key)) {
					LocalDateTime dtm = LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
					text = text + "0" + (dtm.getDayOfWeek().getValue() % 7);
				}
				int size = seq.getInt("LENGTH") * 2;
				while (text.length() < size) {
					text += " ";
				}
				logger.info("sendMainPlcBody {} = [{}]",seq.getString("RANGEALIAS"),text);
				if(!writePlc(seq, TempUtils.asciiToWord(text, seq.getInt("LENGTH"), TempUtils.isReverse(seq)))) {
					logger.error("sendMainPlcBody {} 최종 실패",seq.getString("RANGEALIAS"));
					result = false;
				}
				} catch (Exception e) {
					logger.error("sendMainPlcBody exception :: {}",e);
					result = false;
				}
			}
		return result;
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
