package com.example.demo.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class SMap<String, Object> extends HashMap<String, Object> {
	private static final long serialVersionUID = 6723434363565852261L;

	public String getString(String key){
		String rt = null;

		try{
			Object obj = super.get(key);

			if(null != obj && (obj instanceof Integer || obj instanceof BigDecimal )){
				rt = (String) ("" + getInt(key));
			}else{
				rt = (String)obj;
			}
		}catch(Exception e){}

		return rt;
	}


	public int getInt(String key){
		Object obj = super.get(key);

		if(null == obj) {
			obj = (Object) "-1";
		}

		return Integer.parseInt("" + obj);
	}


	public byte[] getBytes(String key){
		return (byte[])super.get(key);
	}


	public byte getByte(String key){
		return (Byte)super.get(key);
	}


	public double getDouble(String key){
		return (Double)super.get(key);
	}


	public float getFloat(String key){
		return (Float)super.get(key);
	}

	public short getShort(String key){
		return (Short)super.get(key);
	}


	public char getChar(String key){
		return (Character)super.get(key);
	}


	public boolean getBoolean(String key){
		return (Boolean)super.get(key);
	}

	public long getLong(String key){
		return (Long)super.get(key);
	}

	public SMap<String, Object> getSMap(String key){
		SMap<String, Object> rtn = null;

		try {
			rtn = (SMap<String, Object>) super.get(key);
		}catch(Exception e) {
			rtn = new SMap();
		}

		return rtn;
	}

	public List<SMap<String, Object>> getListSMap(String key){
		List<SMap<String, Object>> rtn = null;

		try {
			rtn = (List<SMap<String, Object>>) super.get(key);
		}catch(Exception e) {
			rtn = new ArrayList();
		}

		return rtn;
	}

	public List getList(String key){
		List rtn = null;

		try {
			rtn = (List) super.get(key);
		}catch(Exception e) {
			rtn = new ArrayList();
		}

		return rtn;
	}

	public boolean isExist(String key) {
		boolean isHave = true;

		try {
			Object obj = super.get(key);

			if(null == obj) {
				isHave = false;
			}
		}catch(Exception e) {
			isHave = false;
		}

		return isHave;
	}
}
