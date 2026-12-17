package com.example.demo.controller;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

import com.example.demo.dto.SMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class TempUtils {
	
	private static final Logger logger = LoggerFactory.getLogger(TempUtils.class);
	
	//static String httpUrl = "http://127.0.0.1:8123";
	static String httpUrl = "http://127.0.0.1:5000";
	static String method = "POST";
	static String contentTy ="application/x-www-form-urlencoded"; 
	

	public static String hexWord(byte[] data, int address) {
		// 워드마다 두 바이트를 뒤집는 코드는 AS-IS 의 코드임. 차체번호 파싱을 재현한 것
		// 배열에서 지정한 주소의 워드를 16진수 4자리로 반환
	    int offset = (address - 1000) * 2;
	    int word = ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
	    return String.format(Locale.ROOT, "%04X", word);
	}

	public static StringBuffer callRestApi(SMap<String, Object> params) throws Exception {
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
        
        return callRestApi(httpUrl, method, contentTy, urls.toString());
    }
	
	public static StringBuffer callRestApi(String strUrl, String requestMethod, String contentType, SMap<String, Object> params) throws Exception {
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
	
	public static StringBuffer callRestApi(String strUrl, String requestMethod, String contentType, String requestParam) throws Exception {
        try {
            URL url = new URL(strUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(requestMethod);
            connection.setConnectTimeout(200);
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
            logger.error("callRestApi Exception:: {},{},{}",strUrl,requestParam,e);
        }
        return null;
    }
	
	
	public static String bytesToDecimalString(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(b & 0xFF).append(" ");
        }
        return sb.toString();
    }
	 
	public static  String toBinaryString(byte[] bytes) {
		    StringBuilder sb = new StringBuilder();
		    for (int i = 0; i < bytes.length; i++) {
		        if (i > 0) sb.append(' ');
		        sb.append(String.format("%8s", Integer.toBinaryString(bytes[i] & 0xFF)).replace(' ', '0'));
		    }
		    return sb.toString();
		}
	
	// ======================================================== ALLINE 변환 (as-is ConvertASCII / ConvertBinary)

		/** 워드 → 2자 (상위바이트 먼저, 0x0000 은 "00"). reverse=true(REVERSE_DATA=Y) 면 2자 순서 뒤집음 */
		public static String wordToAscii(byte[] data, int from, int count, boolean reverse) {
			StringBuilder sb = new StringBuilder();
			for (int i = from; i < from + count; i++) {
				char hi = (char) (data[i * 2] & 0xFF);
				char lo = (char) (data[i * 2 + 1] & 0xFF);
				if(hi == 0 && lo == 0) {
					hi = '0';
					lo = '0';
				}
				sb.append(reverse ? lo : hi).append(reverse ? hi : lo);
			}
			return sb.toString();
		}

		/** 문자열 → words 워드 바이트 (2자 = 1워드, 남는 워드 0). reverse=true 면 2자 순서 뒤집음 */
		public static byte[] asciiToWord(String text, int words, boolean reverse) {
			byte[] out = new byte[words * 2];
			for (int i = 0; i < text.length() / 2 && i < words; i++) {
				char a = text.charAt(i * 2);
				char b = text.charAt(i * 2 + 1);
				out[i * 2] = (byte) (reverse ? b : a);
				out[i * 2 + 1] = (byte) (reverse ? a : b);
			}
			return out;
		}

		/** C# int.Parse 와 같이 앞뒤 공백 허용, 숫자 아니면 -1 (as-is 는 예외로 해당 처리 건너뜀) */
		public static int parseIntAsIs(String value) {
			try {
				String v = value.trim();
				if(v.startsWith("+")) {
					v = v.substring(1);
				}
				return Integer.parseInt(v);
			} catch (Exception e) {
				logger.error("parseIntAsIs 숫자 변환 실패 :: [{}]",value);
			}
			return -1;
		}

		/** RANGE 파라미터의 REVERSE = "Y" 여부 */
		public static boolean isReverse(SMap<String,Object> plc) {
			return "Y".equals(plc.getString("REVERSE"));
		}
}
