//package com.example.demo.old;
//
//import java.util.List;
//
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//
//import teia.spas.core.controller.dao.BrcdDao;
//import teia.spas.core.controller.dao.MesProdDao;
//import teia.spas.core.controller.dao.PlcDao;
//import teia.spas.core.controller.dao.ProcDao;
//import teia.spas.core.controller.service.CommService;
//import teia.spas.core.controller.service.MesProdService;
//import teia.spas.core.init.InitManager;
//import teia.spas.core.system.socket.send.SendHandler;
//import teia.spas.core.util.SMap;
//
///**
// * 샤시 셔틀 PLC 프로그램으로부터 소켓 통신으로 처리되는 컨트롤러(PLC : 다이후쿠 , PLC연결프로그램 : 공통PLC)
// * @author Administrator
// *
// */
//@Component
//public class CsPlcController {
//	private static final Logger logger = LoggerFactory.getLogger(CsPlcController.class);
//
//	@Autowired InitManager initManager;
//	@Autowired SendHandler sendHandler;
//	@Autowired CommService commService;
//	@Autowired MesProdService mesProdService;
//	@Autowired PlcDao plcDao;
//	@Autowired MesProdDao mesProdDao;
//	@Autowired ProcDao procDao;
//	@Autowired BrcdDao brcdDao;
//
//
//
//	/**
//	 * 샤시셔틀 자동화 PLC 1공정 차량 도착 신호
//	 * @param channel
//	 * @param data
//	 * @return
//	 * @throws Exception
//	 */
//	public SMap<String,Object> reciveCsMainPlcInSig(SMap<String,Object> map) throws Exception {
//		logger.info("reciveCsMainPlcInSig" + map.toString());
//		logger.info("saveCsAlMainPlcInSingal -- [CSMA] MAIN PLC 차량진입  -- " + map.getString("PLC_TY") + " / " + map.getString("SIG_CD") + " / " + map.getString("IN_BODY_FLAG") + " / " + map.getString("OCCR_DTM") );
//
//
//
//		String plcTy = map.getString("PLC_TY");
//		String sigCd = map.getString("SIG_CD");
//		String inBodyFlag = map.getString("IN_BODY_FLAG");
//		String dtm = map.getString("OCCR_DTM");
//		String logChk = "";
//
//
//		SMap<String,Object> sMap = new SMap<String,Object>();
//		sMap.putAll(map);
//
//		plcDao.insertMainSignal(sMap);
//
//		if("CSMA".equals(sigCd)){ //샤시셔틀 메인라인 도착신호//CSMA
//
//			sMap.put("PROC_CD", "CA00");
//			SMap<String,Object> procMaxMesProdMap = plcDao.selectProcInoutMax(sMap);
//
//			///// 이전 전송차와 비교로직 ////////
//			SMap<String,Object> maxSendBody = plcDao.selectLastSendBodyCSALMain(procMaxMesProdMap);
//
//			logger.info("reciveCsMainPlcInSig maxSendBody = " + procMaxMesProdMap + " / maxSendBody = " + maxSendBody);
//			//현재 진입한 차량과 마지막 차량이 다를경우 로그
//			if(!maxSendBody.getString("MES_PROD_SEQ").equals(procMaxMesProdMap.getString("MES_PROD_SEQ"))){
//				logChk = "V";
//			}
//
//			sMap.put("MES_PROD_SEQ", maxSendBody.getString("MES_PROD_SEQ"));
//
//			List<SMap<String,Object>> list =  plcDao.selectMainPlcBodyNoListTwo(sMap);
//			//////////////////////////
//
//			logger.info("[CSAL MAIN] saveMainPlcInSingal --조회된 리스트 list.size() : " + list.size() );
//			if(list.size() > 0){
//
//				for(int i=0;i<list.size();i++){
//
//					SMap<String,Object> dto = list.get(i);
//
//					dto.put("TOOL_ID",logChk);
//					dto.put("PLC_TY","CSMA");
//
//					if(i == 0){ // CA00공정(대기공정)
//						//logger.info("CA00공정(대기공정)" + dto.getBodyNo());
//						dto.put("PROC_CD","CA00");
//
//						plcDao.insertSendMainPlcBodyNo(dto);
//					}else if(i == 2){ // CA01공정
//						//logger.info("CA01공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA01");
//						plcDao.insertSendMainPlcBodyNo(dto);
//					}else if(i == 3){ // CA02공정
//						//logger.info("CA02공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA02");
//						plcDao.insertSendMainPlcBodyNo(dto);
//					}else if(i == 4){ // CA03공정
//						//logger.info("CA03공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA03");
//						plcDao.insertSendMainPlcBodyNo(dto);
//
//						SMap<String,Object> rsltChkMap = new SMap<String,Object>();
//						rsltChkMap.put("BODY_NO", dto.getString("BODY_NO"));
//						rsltChkMap.put("MES_PROD_SEQ", dto.getString("MES_PROD_SEQ"));
//						rsltChkMap.put("PROC_CD", "CA02"); //연료탱크(BD,MQ4)
//
//						commService.saveToolRsltChk("PC_TOOL",rsltChkMap);
//
//					}else if(i == 5){ // CA04공정
//						//logger.info("CA04공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA04");
//					}else if(i == 6){ // CA05공정
//						//logger.info("CA05공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA05");
//					}else if(i == 7){ // CA06공정
//						//logger.info("CA06공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA06");
//						plcDao.insertSendMainPlcBodyNo(dto);
//					}else if(i == 8){ // CA07공정 //리어 트레이링암
//						//logger.info("CA07공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA07");
//						plcDao.insertSendMainPlcBodyNo(dto);
//					}else if(i == 9){ // CA08공정
//						//logger.info("CA08공정" + dto.getBodyNo());
//						dto.put("PROC_CD","CA08");
//						plcDao.insertSendMainPlcBodyNo(dto);
//
//						//트레일링암 체결판단
//						SMap<String,Object> rsltChkMap = new SMap<String,Object>();
//						rsltChkMap.put("BODY_NO", dto.getString("BODY_NO"));
//						rsltChkMap.put("MES_PROD_SEQ", dto.getString("MES_PROD_SEQ"));
//						rsltChkMap.put("PROC_CD", "CA07");
//
//						commService.saveToolRsltChk("PC_TOOL",rsltChkMap);
//
//					}else if(i == 10){ // CA09공정 _ 서스펜션
//						//logger.info("CA08공정" + dto.getBodyNo());
//						dto.put("PROC_CD","0080");
//						plcDao.insertSendMainPlcBodyNo(dto);
//						//VCC로 서스펜션 위치 전송
//
//						SMap<String,Object> sendMap = new SMap<String,Object>();
//
//						sendMap.put("POINT_CD", "0080P");
//						sendMap.put("PROC_CD", "0080");
//						sendMap.put("BODY_NO", dto.getString("BODY_NO"));
//						sendMap.put("MES_PROD_SEQ", dto.getInt("MES_PROD_SEQ"));
//						//sendHandler.sendData("TCPS_VCC", "VCC_SET_CAR_MOVE", sendMap);   //VCC 로 보냄		//POINT_CD, PROC_CD, BODY_NO, MES_PROD_SEQ
//
//						//서스펜션 추가 - 체결판단////////////////////////////////////////////////
//						SMap<String,Object> rsltChkMap = new SMap<String,Object>();
//						rsltChkMap.put("BODY_NO", dto.getString("BODY_NO"));
//						rsltChkMap.put("MES_PROD_SEQ", dto.getString("MES_PROD_SEQ"));
//						rsltChkMap.put("PROC_CD", "CA08");
//
//						commService.saveToolRsltChk("PC_TOOL",rsltChkMap);
//						////////////////////////////////////////////////////////////////////
//
//					}else if(i == 11){
//
//						dto.put("PROC_CD","CA10");
//						plcDao.insertSendMainPlcBodyNo(dto);
//
//						//트레일링 암(MQ4)
//						SMap<String,Object> rsltChkMap = new SMap<String,Object>();
//						rsltChkMap.put("BODY_NO", dto.getString("BODY_NO"));
//						rsltChkMap.put("MES_PROD_SEQ", dto.getString("MES_PROD_SEQ"));
//
//						//서스펜션(BD,MQ4)
//						rsltChkMap.put("PROC_CD", "0080");
//
//						commService.saveToolRsltChk("PC_TOOL",rsltChkMap);
//
//						//TB_RC_PROC_INOUT 에 추가 필요_20230218
//						try {
//							SMap<String,Object> brcdMap = brcdDao.selectTbIfBrcdBodyNoInfo(dto);
//							SMap<String,Object> saveMap = new SMap<String,Object>();
//							saveMap.put("MES_PROD_SEQ",dto.getInt("MES_PROD_SEQ"));
//							saveMap.put("BODY_NO",dto.getString("BODY_NO"));
//							saveMap.put("POS_ID",dto.getInt("MES_PROD_SEQ"));
//							saveMap.put("TAG_ID",brcdMap.getString("TAG_ID"));
//							saveMap.put("PLNT_CD","H1");
//							saveMap.put("SHOP_CD","A");
//							saveMap.put("LINE_CD","CSAL");
//							saveMap.put("SUB_LINE_CD","CSAL");
//							saveMap.put("PROC_CD",dto.get("PROC_CD"));
//							saveMap.put("INOUT_TY","IN");
//
//							procDao.insertTbRcProcInout(saveMap);
//						}catch(Exception e) {
//							logger.info("샤시 셔틀 공정진입 오류 CsPlcController Exception " + e);
//						}
//
//					}
//
//					dto = null; //데이터 초기화
//
//				}
//
//			}
//		}else if("CSHI".equals(sigCd)){ //샤시셔틀 고속구간 진입신호//CSHI
//
//
//		}else if("CSHC".equals(sigCd)){ //샤시셔틀 고속구간 진입신호//CSHC
//
//
//		}
//
//		return null;		//aop에 의해서 send됨
//	}
//
//
//
//
//
//
//
//
//
//
//}
