package com.example.demo.controller;


import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.BindException;
import java.net.HttpURLConnection;
import java.net.URL;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import com.example.demo.conf.AppContextProvider;
import com.example.demo.dto.SMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;



/**
 * as-is PLC 파싱 로직 데체 컨트롤러
 * @author Administrator
 *
 */
@Component
public class PlcTempController {
	private static final Logger logger = LoggerFactory.getLogger(PlcTempController.class);

//	@Autowired InitManager initManager;
//	@Autowired SendHandler sendHandler;
//	@Autowired PlcController plcController;

	ScheduledThreadPoolExecutor lineSch = new ScheduledThreadPoolExecutor(1); // 풀 고정을 위해
	ScheduledThreadPoolExecutor barcodeSch = new ScheduledThreadPoolExecutor(1);

	//String httpUrl = "http://127.0.0.1:8800";
	@Value("${plc.http.url}")
	String httpUrl;

	String method = "POST";
	String contentTy ="application/x-www-form-urlencoded";
	String cacheLineSig = "";
	SMap<String,Object> cacheLineSigMap = new SMap<>();
	SMap<String,Object> writeMap = new SMap<>();
	SMap<String,Object> barcodeFlag = new SMap<>();
	SMap<String,Object> barcodeData = new SMap<>();
	List<SMap<String,Object>> linePlcList = new ArrayList<>();

	public PlcTempController(){
		SMap<String,Object> soliCd = new SMap<>();
		soliCd.put("PLCALIAS", "LINE_PLC");
		soliCd.put("RANGEALIAS", "OFF_SOLI_CD");
		soliCd.put("COMMAND", "READ");
		soliCd.put("SIG_TY", "LINE");
		soliCd.put("MAPP_CD", "LINE_OFF_SOLI_CD");
		soliCd.put("POS", 0);
		soliCd.put("LENGTH", 1);
		linePlcList.add(soliCd);

		SMap<String,Object> cs1l = new SMap<>();
		cs1l.put("PLCALIAS", "LINE_PLC");
		cs1l.put("RANGEALIAS", "CS1L_CD");
		cs1l.put("COMMAND", "READ");
		cs1l.put("SIG_TY", "LINE");
		cs1l.put("MAPP_CD", "LINE_CS1L_CD");
		cs1l.put("POS", 0);
		cs1l.put("LENGTH", 1);
		linePlcList.add(cs1l);

		SMap<String,Object> cs2l = new SMap<>();
		cs2l.put("PLCALIAS", "LINE_PLC");
		cs2l.put("RANGEALIAS", "CS2L_CD");
		cs2l.put("COMMAND", "READ");
		cs2l.put("SIG_TY", "LINE");
		cs2l.put("MAPP_CD", "LINE_CS2L_CD");
		cs2l.put("POS", 0);
		cs2l.put("LENGTH", 1);
		linePlcList.add(cs2l);

		SMap<String,Object> cs3l = new SMap<>();
		cs3l.put("PLCALIAS", "LINE_PLC");
		cs3l.put("RANGEALIAS", "CS3L_CD");
		cs3l.put("COMMAND", "READ");
		cs3l.put("SIG_TY", "LINE");
		cs3l.put("MAPP_CD", "LINE_CS3L_CD");
		cs3l.put("POS", 0);
		cs3l.put("LENGTH", 1);
		linePlcList.add(cs3l);

		SMap<String,Object> cshl = new SMap<>();
		cshl.put("PLCALIAS", "LINE_PLC");
		cshl.put("RANGEALIAS", "CSHL_CD");
		cshl.put("COMMAND", "READ");
		cshl.put("SIG_TY", "LINE");
		cshl.put("MAPP_CD", "LINE_CSHL_CD");
		cshl.put("POS", 0);
		cshl.put("LENGTH", 1);
		linePlcList.add(cshl);

		SMap<String,Object> wate = new SMap<>();
		wate.put("PLCALIAS", "LINE_PLC");
		wate.put("RANGEALIAS", "OFF_WATE_CD");
		wate.put("COMMAND", "READ");
		wate.put("SIG_TY", "LINE");
		wate.put("MAPP_CD", "LINE_OFF_WATE_CD");
		wate.put("POS", 0);
		wate.put("LENGTH", 1);
		linePlcList.add(wate);

		SMap<String,Object> trim = new SMap<>();
		trim.put("PLCALIAS", "LINE_PLC");
		trim.put("RANGEALIAS", "TRML_CD");
		trim.put("COMMAND", "READ");
		trim.put("SIG_TY", "LINE");
		trim.put("MAPP_CD", "LINE_TRML_CD");
		trim.put("POS", 0);
		trim.put("LENGTH", 1);
		linePlcList.add(trim);

		SMap<String,Object> fin1 = new SMap<>();
		fin1.put("PLCALIAS", "LINE_PLC");
		fin1.put("RANGEALIAS", "FIN1_CD");
		fin1.put("COMMAND", "READ");
		fin1.put("SIG_TY", "LINE");
		fin1.put("MAPP_CD", "LINE_FIN1_CD");
		fin1.put("POS", 0);
		fin1.put("LENGTH", 1);
		linePlcList.add(fin1);

		SMap<String,Object> fin2 = new SMap<>();
		fin2.put("PLCALIAS", "LINE_PLC");
		fin2.put("RANGEALIAS", "FIN2_CD");
		fin2.put("COMMAND", "READ");
		fin2.put("SIG_TY", "LINE");
		fin2.put("MAPP_CD", "LINE_FIN2_CD");
		fin2.put("POS", 0);
		fin2.put("LENGTH", 1);
		linePlcList.add(fin2);

		SMap<String,Object> ok = new SMap<>();
		ok.put("PLCALIAS", "LINE_PLC");
		ok.put("RANGEALIAS", "OKLN_CD");
		ok.put("COMMAND", "READ");
		ok.put("SIG_TY", "LINE");
		ok.put("MAPP_CD", "LINE_OKLN_CD");
		ok.put("POS", 0);
		ok.put("LENGTH", 1);
		linePlcList.add(ok);

		SMap<String,Object> aspl = new SMap<>();
		aspl.put("PLCALIAS", "LINE_PLC");
		aspl.put("RANGEALIAS", "ASPL_CD");
		aspl.put("COMMAND", "READ");
		aspl.put("SIG_TY", "LINE");
		aspl.put("MAPP_CD", "LINE_ASPL_CD");
		aspl.put("POS", 0);
		aspl.put("LENGTH", 1);
		linePlcList.add(aspl);

//		SMap<String,Object> okempty = new SMap<>();
//		okempty.put("PLCALIAS", "LINE_PLC");
//		okempty.put("RANGEALIAS", "OKEMTY_CD");
//		okempty.put("COMMAND", "READ");
//		okempty.put("SIG_TY", "LINE");
//		okempty.put("MAPP_CD", "LINE_OKEMTY_CD");
//		okempty.put("POS", 0);
//		okempty.put("LENGTH", 1);
//		linePlcList.add(okempty);



		barcodeFlag.put("PLCALIAS", "CTS_BCD");
		barcodeFlag.put("RANGEALIAS", "READ_FLAG");
		barcodeFlag.put("COMMAND", "READ");
		barcodeFlag.put("SIG_TY", "BCD_READ_FLAG");
		barcodeFlag.put("MAPP_CD", "");
		barcodeFlag.put("POS", 0);
		barcodeFlag.put("LENGTH", 1);
		barcodeFlag.put("ASYNC", "TRUE");

		barcodeData.put("PLCALIAS", "CTS_BCD");
		barcodeData.put("RANGEALIAS", "DATA_BODY");
		barcodeData.put("COMMAND", "READ");
		barcodeData.put("SIG_TY", "DATA_BODY");
		barcodeData.put("MAPP_CD", "");
		barcodeData.put("POS", 0);
		barcodeData.put("LENGTH", 33);
		barcodeData.put("ASYNC", "TRUE");

		// 라이트 파라미터 공통처리
		writeMap.put("PLCALIAS", "");
		writeMap.put("RANGEALIAS", "");
		writeMap.put("VALUEARRAY", "");
		writeMap.put("POS", 0); // 고정
		writeMap.put("COMMAND", "WRITE"); // 고정
		writeMap.put("ASYNC", "TRUE"); // 고정


        boolean readBcd = AppContextProvider.getContext().getEnvironment().getRequiredProperty("plc.read.bcd", Boolean.class);
        boolean readLine = AppContextProvider.getContext().getEnvironment().getRequiredProperty("plc.read.line", Boolean.class);
        String httpUrl = AppContextProvider.getContext().getEnvironment().getRequiredProperty("plc.http.url");
        logger.info("DemoApplication start flags :: readBcd={}, readLine={}, httpUrl={}",readBcd,readLine,httpUrl);

		if(readBcd){
			barcodeSch.scheduleWithFixedDelay(()->{
				readBarcodePlcData(new SMap<>());
			},5,1, TimeUnit.SECONDS);
		}

		if(readLine){
			lineSch.scheduleWithFixedDelay(()->{
				readLinePlcData(aspl);
			},5,1,TimeUnit.SECONDS);
		}
	}


	public SMap<String,Object> readBarcodePlcData(SMap<String,Object> sMap){
		String sigs = "";
		try {
			StringBuffer responseFlag = callRestApi(httpUrl,method,contentTy,barcodeFlag);
			if(responseFlag == null) {
				return null;
			}

			String baseStr = responseFlag.toString().replace("[DONE]","");
			byte[] totalBt = Base64.getDecoder().decode(baseStr);
			short flag = ByteBuffer.wrap(totalBt).order(ByteOrder.BIG_ENDIAN).getShort();

//			logger.info("barcode flag totalBytes:{}, binary:{}",bytesToDecimalString(totalBt),toBinaryString(totalBt));

			if(flag != 0) {
//			if(true) { // 로그 수집을 위해
				//logger.info("read barcode data");;
				StringBuffer responseBody = callRestApi(httpUrl,method,contentTy,barcodeData);
				String baseStr2 = responseBody.toString().replace("[DONE]","");
				byte[] totalBtBody = Base64.getDecoder().decode(baseStr2);

				SMap<String, Object> bodyData = parseBarcode(totalBtBody);
				logger.info("readBarcodePlcData barcode data :: {}",bodyData);
				if(bodyData != null) {
					logger.info("read barcode data ::: {}",bodyData);;
					//plcController.reciveRevBarcodeBody(bodyData);
				}

				SMap<String,Object> write = (SMap<String, Object>) writeMap.clone();
				byte[] returnBytes  = {0x00, 0x00};
				write.put("PLCALIAS", barcodeFlag.getString("PLCALIAS"));
				write.put("RANGEALIAS", barcodeFlag.getString("RANGEALIAS"));
				write.put("VALUEARRAY", Base64.getEncoder().encodeToString(returnBytes));
				String writeRes = callRestApi(httpUrl,method,contentTy,write).toString();
				logger.info("writeRes :: {}",writeRes);;
			}
		} catch (Exception e) {
			logger.error("readBarcodePlcData exception :: {}",e);
		}
		return null;
	}


	public SMap<String,Object> readLinePlcData(SMap<String,Object> sMap){
		try {
			String sigs = "";
			for (SMap<String, Object> plc : linePlcList) {
				String baseStr=null;
				try {
					if(plc.getString("COMMAND").equals("READ")) {
						plc.put("ASYNC", "TRUE");
						StringBuffer response = callRestApi(httpUrl,method,contentTy,plc);
						if(response == null) {
							sigs += "8"; // 에러를 의미
							continue;
						}
						baseStr = response.toString().replace("[DONE]","");
	                    byte[] totalBt = Base64.getDecoder().decode(baseStr);

	                    String signal = proccessLineSignal(plc,totalBt);
	                    sigs += signal; // 메모리 검증용
	                    cacheLineSigMap.put(plc.getString("MAPP_CD"), signal); // 전송용
					}
				} catch (Exception e) {
					sigs += "0";
					logger.error("readPlcData_test plc 처리 에러 :: {},baseStr:{}, {}",plc,baseStr,e);
				}
			}

			if(sigs.contains("8")){// 요청 실패가 포함될 경우 무시
				logger.info("sigs :: {},  cacheLineSig :: {},",sigs,cacheLineSig);

			}else if("".equals(cacheLineSig)) { // 최초 접속시
				cacheLineSig = sigs;
				//plcController.reciveLinePlcStop(cacheLineSigMap);
				logger.info("sigs :: {},  cacheLineSig :: {}, sendMap : {}",sigs,cacheLineSig,cacheLineSigMap);

			}else if(!cacheLineSig.equals(sigs)) { // 11개 PLC 중 하나라도 변경되면 무조건 전체 전송
				cacheLineSig = sigs;
				//plcController.reciveLinePlcStop(cacheLineSigMap);
				logger.info("sigs :: {},  cacheLineSig :: {}, sendMap : {}",sigs,cacheLineSig,cacheLineSigMap);
			}
		} catch (Exception e) {
			logger.error("readPlcData schedule exception :: {}",e);;
		}
		return null;
	}


	public String proccessLineSignal(SMap<String,Object> plc, byte[] totalBytes) {

		// 물리 PLC의 1 WORD 값       0x30 0x30          → 16비트 값
		// 아스키모드 TCP 통신 바이트 반환값 (HEX)      '3030'
		// PLC 미들웨어에서의 리턴값  0x30 0x30
		// 수신 후 파싱 결과    ushort 0x0020   → 2바이트 값(1 word)
		String rangeAlias = plc.getString("RANGEALIAS");
		try {
			int sig = (totalBytes[1] >> 5) & 1;   // 오른쪽부터 5번째 bit 자리 0 or 1
			String lineSignal = Integer.toString(sig);
			//logger.info("rangeAlias:{}, line signal:{}, totalBytes:{}, binary:{}",rangeAlias,lineSignal,bytesToDecimalString(totalBytes),toBinaryString(totalBytes));
			return lineSignal;
		} catch (Exception e) {
			logger.info("rangeAlias:{}, totalBytes:{}, line signal parsing fail :{}",rangeAlias,bytesToDecimalString(totalBytes));
		}
		return "0";
	}


	public SMap<String, Object> parseBarcode(byte[] data) {

		try {
			if (data == null || data.length != 66) {
		        throw new IllegalArgumentException("D1000~D1032 응답은 66바이트여야 합니다.");
		    }

		    logger.info("barcode data totalBytes:{}, binary:{}",bytesToDecimalString(data),toBinaryString(data));

		    // D1001~D1005: AS-IS와 동일하게 워드마다 두 바이트를 교환
		    byte[] bodyBytes = new byte[10];
		    for (int i = 0; i < bodyBytes.length; i += 2) {
		        int offset = 2 + i; // D1001의 시작 오프셋
		        bodyBytes[i] = data[offset + 1];
		        bodyBytes[i + 1] = data[offset];
		    }

		    SMap<String, Object> result = new SMap<>();

		    // D1000: 16진수 마지막 한 자리
		    result.put("LS_RSLT", hexWord(data, 1000).substring(3));
		    result.put("BODY_NO", new String(bodyBytes, StandardCharsets.ISO_8859_1));
		    result.put("OCCR_DTM", "20"+ hexWord(data, 1006)+ hexWord(data, 1007)+ hexWord(data, 1008));
		    result.put("LS_SIGNAL", hexWord(data, 1009)); // 현재 코어에서 미사용
		    result.put("PHOTO_SEN", hexWord(data, 1010)); // 현재 코어에서 미사용
		    // LS_RSLT[1] , BODY_NO[10] , OCCR_DTM[14] , LS_SIGNAL[4] , PHOTO_SEN[4]
		    return result;
		} catch (Exception e) {
			// TODO: handle exception
		}

		return null;
	}

	private String hexWord(byte[] data, int address) {
		// 워드마다 두 바이트를 뒤집는 코드는 AS-IS 의 코드임. 차체번호 파싱을 재현한 것
		// 배열에서 지정한 주소의 워드를 16진수 4자리로 반환
	    int offset = (address - 1000) * 2;
	    int word = ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
	    return String.format(Locale.ROOT, "%04X", word);
	}


	public StringBuffer callRestApi(String strUrl, String requestMethod, String contentType, SMap<String, Object> params) throws Exception {
        if (params == null || params.isEmpty()) {
            return null;
        }
        StringJoiner urls = new StringJoiner("&");

        for (Map.Entry<String, Object> entry : params.entrySet()) {
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            String key = entry.getKey();
            urls.add(key + "=" + String.valueOf(value));
        }

        //logger.info("test:: {}",urls.toString());

        return callRestApi(strUrl, requestMethod, contentType, urls.toString());
    }

	public StringBuffer callRestApi(String strUrl, String requestMethod, String contentType, String requestParam) throws Exception {
        try {
            URL url = new URL(strUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(requestMethod);
            connection.setConnectTimeout(199);
            connection.setReadTimeout(900);
            connection.setRequestProperty("content-type", contentType);
            connection.setDoOutput(true);

            BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(connection.getOutputStream()));
            //logger.info("callRestApi requestParam ={}",requestParam);
            bw.write(requestParam);
            bw.flush();
            bw.close();

            StringBuffer stringBuffer = new StringBuffer();
            String inputLine;
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            while ((inputLine = bufferedReader.readLine()) != null) {
                stringBuffer.append(inputLine);
            }
            bufferedReader.close();
            connection.disconnect();
            return stringBuffer;
        } catch (Exception e) {
            logger.error("callRestApi Exception:: {}",e);
        }
        return null;
    }


	 public String bytesToDecimalString(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(b & 0xFF).append(" ");
        }
        return sb.toString();
    }

	 public String toBinaryString(byte[] bytes) {
		    StringBuilder sb = new StringBuilder();
		    for (int i = 0; i < bytes.length; i++) {
		        if (i > 0) sb.append(' ');
		        sb.append(String.format("%8s", Integer.toBinaryString(bytes[i] & 0xFF)).replace(' ', '0'));
		    }
		    return sb.toString();
		}

}
