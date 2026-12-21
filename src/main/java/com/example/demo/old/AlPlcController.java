//package com.example.demo.old;
//
//import java.util.ArrayList;
//
//import java.util.List;
//
//import com.example.demo.dto.SMap;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//
//
///**
// * 프레임 셔틀 PLC 프로그램으로부터 소켓 통신으로 처리되는 컨트롤러(PLC : 다이후쿠 , PLC연결프로그램 : 공통PLC)
// * @author Administrator
// *
// */
//@Component
//public class AlPlcController {
//
//	private static final Logger logger = LoggerFactory.getLogger(AlPlcController.class);
//
////	@Autowired InitManager initManager;
////	@Autowired SendHandler sendHandler;
////	@Autowired CommService commService;
////	@Autowired MesProdService mesProdService;
////	@Autowired PlcService plcService;
////	@Autowired PlcDao plcDao;
////	@Autowired MesProdDao mesProdDao;
////
////	@Autowired ShuttleMainPlcTempController shuttleMainPlcTempController;
////	@Autowired ShuttleSubPlcTempController shuttleSubPlcTempController;
////
//	/**
//	 * 프레임셔틀 자동화 PLC 1공정 차량 도착 신호
//	 * @param channel
//	 * @param data
//	 * @return
//	 * @throws Exception
//	 */
//	public SMap<String,Object> reciveMainPlcInSig(SMap<String,Object> map) throws Exception {
//		//logger.info("reciveMainPlcInSig" + map.toString());
//		logger.info("reciveMainPlcInSig -- MAIN PLC 차량진입  -- " + map.getString("IN_BODY_FLAG") + " / " + map.getString("OCCR_DTM") );
////
////		String inBodyFlag = map.getString("IN_BODY_FLAG");
////		String dtm = map.getString("OCCR_DTM");
////		String logChk = "";
////
////
////		SMap<String,Object> sMap = new SMap<String,Object>();
////		sMap.putAll(map);
////		sMap.put("PLC_TY","MAIN");
////		sMap.put("OCCR_DTM", Utility.getDate());
////		sMap.put("IN_BODY_FLAG",map.getString("IN_BODY_FLAG"));
////
////
////		plcDao.insertMainSignal(sMap);
////
////
////		//MAIN PLC로 바디넘버 전송
////
//////		ProcInoutDto paramDto = new ProcInoutDto();
//////		paramDto.setProcCd("AL00");
//////		List<ProcInoutDto> procList = dbIoService.selectProcInoutMax(paramDto);
//////		ProcInoutDto rsltDto = (ProcInoutDto)procList.get(0);
////
////		sMap.put("PROC_CD", "AL00");
////		SMap<String,Object> procMaxMesProdMap = plcDao.selectProcInoutMax(sMap);
////
////		///// 이전 전송차와 비교로직 start ////////
////		SMap<String,Object> maxSendBody = plcDao.selectLastSendBodyMain(procMaxMesProdMap);
////
////		//현재 진입한 차량과 마지막 차량이 다를경우 로그
////		if(maxSendBody != null && procMaxMesProdMap != null) {
////			if(!maxSendBody.getString("MES_PROD_SEQ").equals(procMaxMesProdMap.getString("MES_PROD_SEQ"))){
////				logChk = "V";
////			}
////		}else {
////			logger.info("조회 결과 없음 maxSendBody / procMaxMesProdMap ");
////		}
////
////		sMap.put("MES_PROD_SEQ", maxSendBody.getString("MES_PROD_SEQ"));
////		sMap.put("TOOL_ID", logChk);
////		/////// 이전 전송차와 비교로직 end ///////////////////
////
////		logger.info("reciveMainPlcInSig maxSendBody : " + maxSendBody.getString("MES_PROD_SEQ") + " / procMaxMesProdMap " + procMaxMesProdMap.getString("MES_PROD_SEQ"));
////		List<SMap<String,Object>> list =  plcDao.selectMainPlcBodyNoListTwo(sMap);
////		List<SMap<String,Object>> savelist =  new ArrayList<SMap<String,Object>>();
////
////		logger.info("list size() = " + list.size());
////		if(list.size() > 0){
////
////			for(int i=0;i<list.size();i++){
////
////				SMap<String,Object> dto = (SMap<String,Object>)list.get(i);
////				if(i == 0){ // AL00공정(대기공정)
////					logger.info("AL00공정(대기공정)" + dto.getString("BODY_NO"));
////					sMap.put("PROC_ZERO_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_ZERO_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_ZERO_MES_PROD_SEQ", dto.getString("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_00", dto.getString("BODY_NO") + "  ");
////					String code219 = mesProdService.selectMes219Option(Integer.parseInt(dto.getString("MES_PROD_SEQ")), 2);
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getString("MES_PROD_SEQ"));
////					sendMap.put("PLC_TY", "PROC");
////					sendMap.put("PROC_CD", "AL01");
////					sendMap.put("DP_CMT_S", dto.getString("DP_CMT"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO_00", Utility.padLeft(dto.getString("BODY_NO") + code219, 12, ' ')); //12자리 바디넘버
////					sendMap.put("BODY_NO", dto.getString("BODY_NO") + code219); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendHandler.sendData("TCPS_AL_01", "PROC_PLC_SEND_BODY", sendMap);   //PLC로 보냄		//PROC_CD, DP_CMT_S, BODY_NO_00, OCCR_DTM
////					shuttleSubPlcTempController.sendSubPlcBody(sendMap); // as-is 는 PLC 미기록 (NewALPLC.SendToBodyNo : obj as string → null, DLL IL 확인)
////
////					sendMap.put("BODY_NO", dto.getString("BODY_NO"));	// 219옵션 제거 바디
////
////					plcDao.insertSendProcPlcBodyNo(sendMap);
////
////					sendMap.put("PROC_CD", "AL00");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}else if(i == 1){ // AL01공정
////					logger.info("AL01공정" + dto.getString("BODY_NO"));
////					sMap.put("PROC_ONE_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_ONE_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_ONE_MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_01", dto.getString("BODY_NO")+ "  ");
////					String code219 = mesProdService.selectMes219Option(Integer.parseInt(dto.getString("MES_PROD_SEQ")), 2);
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sendMap.put("PLC_TY", "PROC");
////					sendMap.put("PROC_CD", "AL02");
////					sendMap.put("DP_CMT_S", dto.getString("DP_CMT"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO_00", Utility.padLeft(dto.getString("BODY_NO") + code219, 12, ' ')); //12자리 바디넘버
////					sendMap.put("BODY_NO", dto.getString("BODY_NO") + code219); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendHandler.sendData("TCPS_AL_02", "PROC_PLC_SEND_BODY", sendMap);   //PLC로 보냄		//PROC_CD, DP_CMT_S, BODY_NO_00, OCCR_DTM
////					shuttleSubPlcTempController.sendSubPlcBody(sendMap); // as-is 는 PLC 미기록 (NewALPLC.SendToBodyNo : obj as string → null, DLL IL 확인)
////
////					sendMap.put("BODY_NO", dto.getString("BODY_NO"));	// 219옵션 제거 바디
////
////					plcDao.insertSendProcPlcBodyNo(sendMap);
////
////					sendMap.put("PROC_CD", "AL01");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}else if(i == 2){ // AL02공정
////					logger.info("AL02공정" + dto.getString("BODY_NO"));
////					sMap.put("PROC_TWO_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_TWO_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_TWO_MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_02", dto.getString("BODY_NO")+ "  ");
////					String code219 = mesProdService.selectMes219Option(Integer.parseInt(dto.getString("MES_PROD_SEQ")), 2);
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sendMap.put("PLC_TY", "PROC");
////					sendMap.put("PROC_CD", "AL03");
////					sendMap.put("DP_CMT_S", dto.getString("DP_CMT"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO_00", Utility.padLeft(dto.getString("BODY_NO") + code219, 12, ' ')); //12자리 바디넘버
////					sendMap.put("BODY_NO", dto.getString("BODY_NO") + code219); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendHandler.sendData("TCPS_AL_03", "PROC_PLC_SEND_BODY", sendMap);   //PLC로 보냄		//PROC_CD, DP_CMT_S, BODY_NO_00, OCCR_DTM
////					shuttleSubPlcTempController.sendSubPlcBody(sendMap); // as-is 는 PLC 미기록 (NewALPLC.SendToBodyNo : obj as string → null, DLL IL 확인)
////
////					sendMap.put("BODY_NO", dto.getString("BODY_NO"));	// 219옵션 제거 바디
////
////					plcDao.insertSendProcPlcBodyNo(sendMap);
////
////					sendMap.put("PROC_CD", "AL02");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}else if(i == 3){ // AL03공정
////					logger.info("AL03공정" + dto.getString("BODY_NO"));
////					sMap.put("PROC_THREE_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_THREE_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_THREE_MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_03", dto.getString("BODY_NO")+ "  ");
////					String code219 = mesProdService.selectMes219Option(Integer.parseInt(dto.getString("MES_PROD_SEQ")), 2);
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sendMap.put("PLC_TY", "PROC");
////					sendMap.put("PROC_CD", "AL04");
////					sendMap.put("DP_CMT_S", dto.getString("DP_CMT"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO_00", Utility.padLeft(dto.getString("BODY_NO") + code219, 12, ' ')); //12자리 바디넘버
////					sendMap.put("BODY_NO", dto.getString("BODY_NO") + code219); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendHandler.sendData("TCPS_AL_04", "PROC_PLC_SEND_BODY", sendMap);   //PLC로 보냄		//PROC_CD, DP_CMT_S, BODY_NO_00, OCCR_DTM
////					shuttleSubPlcTempController.sendSubPlcBody(sendMap); // as-is 는 PLC 미기록 (NewALPLC.SendToBodyNo : obj as string → null, DLL IL 확인)
////
////					sendMap.put("BODY_NO", dto.getString("BODY_NO"));	// 219옵션 제거 바디
////
////					plcDao.insertSendProcPlcBodyNo(sendMap);
////
////					sendMap.put("PROC_CD", "AL03");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}else if(i == 4){ // AL04공정
////					logger.info("AL04공정" + dto.getString("BODY_NO"));
////					sMap.put("PROC_FOUR_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_FOUR_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_FOUR_MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_04", dto.getString("BODY_NO")+ "  ");
////					String code219 = mesProdService.selectMes219Option(Integer.parseInt(dto.getString("MES_PROD_SEQ")), 7);
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sendMap.put("PLC_TY", "PROC");
////					sendMap.put("PROC_CD", "AL05");
////					sendMap.put("DP_CMT_S", dto.getString("DP_CMT"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO_00", Utility.padLeft(dto.getString("BODY_NO") + code219, 12, ' ')); //12자리 바디넘버
////					sendMap.put("BODY_NO", dto.getString("BODY_NO") + code219); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendHandler.sendData("TCPS_AL_05", "PROC_PLC_SEND_BODY", sendMap);   //PLC로 보냄		//PROC_CD, DP_CMT_S, BODY_NO_00, OCCR_DTM
////					shuttleSubPlcTempController.sendSubPlcBody(sendMap); // as-is 는 PLC 미기록 (NewALPLC.SendToBodyNo : obj as string → null, DLL IL 확인)
////
////					sendMap.put("BODY_NO", dto.getString("BODY_NO"));	// 219옵션 제거 바디
////
////					plcDao.insertSendProcPlcBodyNo(sendMap);
////
////					sendMap.put("PROC_CD", "AL04");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}else if(i == 5){ // AL05공정
////					logger.info("AL05공정" + dto.getString("BODY_NO"));
////					sMap.put("PROC_FIVE_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_FIVE_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_FIVE_MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_05", dto.getString("BODY_NO")+ "  ");
////					String code219 = mesProdService.selectMes219Option(Integer.parseInt(dto.getString("MES_PROD_SEQ")), 8);
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sendMap.put("PLC_TY", "PROC");
////					sendMap.put("PROC_CD", "AL06");
////					sendMap.put("DP_CMT_S", dto.getString("DP_CMT"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO_00", Utility.padLeft(dto.getString("BODY_NO") + code219, 12, ' ')); //12자리 바디넘버
////					sendMap.put("BODY_NO", dto.getString("BODY_NO") + code219); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendHandler.sendData("TCPS_AL_06", "PROC_PLC_SEND_BODY", sendMap);   //PLC로 보냄		//PROC_CD, DP_CMT_S, BODY_NO_00, OCCR_DTM
////					shuttleSubPlcTempController.sendSubPlcBody(sendMap); // as-is 는 PLC 미기록 (NewALPLC.SendToBodyNo : obj as string → null, DLL IL 확인)
////
////					sendMap.put("BODY_NO", dto.getString("BODY_NO"));	// 219옵션 제거 바디
////
////					plcDao.insertSendProcPlcBodyNo(sendMap);
////
////					sendMap.put("PROC_CD", "AL05");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}else if(i == 6){ // AL06공정
////					logger.info("AL06공정" + dto.getString("BODY_NO"));
////					sMap.put("PROC_SIX_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_SIX_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_SIX_MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_06", dto.getString("BODY_NO")+ "  ");
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO", dto.getString("BODY_NO")); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendMap.put("PROC_CD", "AL06");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}else if(i == 7){ // AL07공정
////					logger.info("AL07공정" + dto.getString("BODY_NO"));
////					sMap.put("PROC_SEVEN_BODY_NO", dto.getString("BODY_NO"));
////					sMap.put("PROC_SEVEN_DP_CMT", dto.getString("DP_CMT"));
////					sMap.put("PROC_SEVEN_MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sMap.put("BODY_NO_07", dto.getString("BODY_NO")+ "  ");
////
////					SMap<String,Object> sendMap = new SMap<String,Object>();
////					sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
////					sendMap.put("DP_CMT", dto.getString("DP_CMT"));
////					sendMap.put("BODY_NO", dto.getString("BODY_NO")); //12자리 바디넘버
////					sendMap.put("OCCR_DTM", Utility.getDate());
////					sendMap.put("TOOL_ID", logChk);
////
////					sendMap.put("PROC_CD", "AL07");
////					sendMap.put("PLC_TY", "MAIN");
////					savelist.add(i, sendMap);
////				}
////
////				dto = null; //데이터 초기화
////
////			}
////
////			sMap.put("OCCR_DTM", Utility.getDate());
////
////			SMap<String,Object> bMap = new SMap<String,Object>();
////
////			bMap.put("BODY_NO_00", sMap.getString("BODY_NO_00"));
////			bMap.put("BODY_NO_01", sMap.getString("BODY_NO_01"));
////			bMap.put("BODY_NO_02", sMap.getString("BODY_NO_02"));
////			bMap.put("BODY_NO_03", sMap.getString("BODY_NO_03"));
////			bMap.put("BODY_NO_04", sMap.getString("BODY_NO_04"));
////			bMap.put("BODY_NO_05", sMap.getString("BODY_NO_05"));
////			bMap.put("BODY_NO_06", sMap.getString("BODY_NO_06"));
////			bMap.put("BODY_NO_07", sMap.getString("BODY_NO_07"));
////			bMap.put("OCCR_DTM", sMap.getString("OCCR_DTM"));
////
////			logger.info("savelist size() = " + savelist.size() + " // bMap :: " + bMap);
////
////			//sendMainPlcBodyNo(sMap);
////			sendHandler.sendData("TCPS_AL_MAIN", "MAIN_PLC_SEND_BODY", bMap);   //MAIN PLC로 보냄		//BODY_NO_00, BODY_NO_01, BODY_NO_02, BODY_NO_03, BODY_NO_04, BODY_NO_05, BODY_NO_06, BODY_NO_07, OCCR_DTM
////
////			shuttleMainPlcTempController.sendMainPlcBody(bMap); // as-is 는 PLC 미기록 (NewALPLC.SendToMESBodySequance : obj as string → null, DLL IL 확인)
////			//MAIN PLC 서열 전송데이터 디비 저장
////			plcService.saveMainPlcSendBodyNo(savelist);
////
////			//프레임 셔틀 체결 판단공정 체크
////			plcService.saveMainPlcRsltChk(list);
////
//		}
//
//		return null;		//aop에 의해서 send됨
//	}
//
//
//
//
//	/**
//	 * [CORE]프레임셔틀 공정 PLC -> CORE : 공정별 결과 수신
//	 * @param map
//	 * @return
//	 * @throws Exception
//	 */
//	public SMap<String,Object> reciveProcPlcRslt(SMap<String,Object> map) throws Exception {
//
//		logger.info("reciveProcPlcRslt toolId : " + map.getString("TOOL_ID_PLC") + " / plcMode:" + map.getString("PLC_MODE")+ " / dpCmt:" + map.getString("DP_CMT_S")+ " / bodyNo:" + map.getString("BODY_NO_00")
//					+ " / totalRslt:" + map.getString("PROC_PLC_RSLT") + " / dtm:" + map.getString("OCCR_DTM") + " / tool1rslt:" + map.getString("PROC_PLC_RSLT_01") + " / tool2rslt:" + map.getString("PROC_PLC_RSLT_02")
//					 + " / tool3rslt:" + map.getString("PROC_PLC_RSLT_03")  + " / tool4rslt:" + map.getString("PROC_PLC_RSLT_04"));
//
//		String toolId = map.getString("TOOL_ID_PLC");
//		String plcMode = map.getString("PLC_MODE");
//		String dpCmt = map.getString("DP_CMT_S");
//		String bodyNo = map.getString("BODY_NO_00");
//		String totalRslt = map.getString("PROC_PLC_RSLT");
//		String dtm = map.getString("OCCR_DTM");
//		String tool1rslt = map.getString("PROC_PLC_RSLT_01").trim();
//		String tool2rslt = map.getString("PROC_PLC_RSLT_02").trim();
//		String tool3rslt = map.getString("PROC_PLC_RSLT_03").trim();
//		String tool4rslt = map.getString("PROC_PLC_RSLT_04").trim();
//
//		SMap<String,Object> procPlcMap = new SMap<String,Object>();
//
//		procPlcMap.put("PLC_MODE", plcMode);
//		procPlcMap.put("DP_CMT", dpCmt);
//		procPlcMap.put("BODY_NO", bodyNo);
//		procPlcMap.put("TOTAL_RSLT", totalRslt);
//		procPlcMap.put("TOTAL_RSLT_DT", dtm);
//		procPlcMap.put("PLC_TY", "PROC");
//
//		//TOOL_ID : robot 01
//		procPlcMap.put("TOOL_ID", "03");
//		procPlcMap.put("RSLT_DATA", tool1rslt);
//		plcService.insertProcPlcRslt(procPlcMap);
//
//		//TOOL_ID : robot 02
//		procPlcMap.put("TOOL_ID", "03");
//		procPlcMap.put("RSLT_DATA", tool2rslt);
//		plcService.insertProcPlcRslt(procPlcMap);
//
//		//TOOL_ID : robot 03
//		procPlcMap.put("TOOL_ID", "03");
//		procPlcMap.put("RSLT_DATA", tool3rslt);
//		plcService.insertProcPlcRslt(procPlcMap);
//
//		//TOOL_ID : robot 04
//		procPlcMap.put("TOOL_ID", "03");
//		procPlcMap.put("RSLT_DATA", tool4rslt);
//		plcService.insertProcPlcRslt(procPlcMap);
//
//        return null;
//	}
//
//
//	/**
//	 * [CORE]프레임셔틀 공정 PLC -> CORE : 공정작업 완료 수신
//	 * @param map
//	 * @return
//	 * @throws Exception
//	 */
//	public SMap<String,Object> reciveProcPlcOk(SMap<String,Object> map) throws Exception {
//
//		logger.info("reciveProcPlcOk procCd : " + map.getString("PROC_CD") + " / inBodyFlag:" + map.getString("IN_BODY_FLAG")+ " / dtm:" + map.getString("OCCR_DTM"));
//
//		String procCd = map.getString("PROC_CD");
//		String inBodyFlag = map.getString("IN_BODY_FLAG");
//		String dtm = map.getString("OCCR_DTM");
//
//
//		SMap<String,Object> mainPlcMap = new SMap<String,Object>();
//
//		mainPlcMap.put("IN_BODY_FLAG", inBodyFlag);
//		//mainPlcMap.put("", dtm);
//		mainPlcMap.put("PLC_TY", procCd);//AL01~AL06
//
//		plcService.insertMainSignal(mainPlcMap);
//
//		return null;
//	}
//
//}
