package com.workhelper.api.model;

import java.math.BigDecimal;

import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;


/**
 * @author gusdn
 *
 */
public class SMap<String, Object> extends HashMap<String, Object> {
	private static final long serialVersionUID = -4981895310050491364L;
	
	@Override
	public Object put(String key, Object value) {
		if (null == value) {
			return null;
		}
		return super.put(key, value);
	}
	

	public String getString(String key){
		String rt = null;
		 
		try{
			Object obj = super.get(key);
			
			if(null != obj && (obj instanceof Integer)){ 
				rt = (String) ("" + getInt(key));
			} else if(null != obj && (obj instanceof BigDecimal )){ 
				rt = (String) ((BigDecimal)obj).toString();
			} else if(null != obj && (obj instanceof Long)){ 
				rt = (String) ("" + getLong(key));
			} else if(null != obj && (obj instanceof Short)){ 
				rt = (String) ("" + getShort(key));
			} else if(null != obj && (obj instanceof Double)){ 
				rt = (String) ("" + getDouble(key));
			} else if(null != obj && (obj instanceof Float)){ 
				rt = (String) ("" + getFloat(key));
			} else{
				rt = (String)obj;
			}
		}catch(Exception e){
			
		}
		
		return rt;
	}
 
	public int getInt(String key){
		Object obj = super.get(key);
		if(null != obj && obj instanceof Integer){ 
			return Integer.parseInt("" + super.get(key));
		} else if(null != obj && obj instanceof BigDecimal){
			return Integer.parseInt("" + ((BigDecimal)obj).toString());
		}
		
		return Integer.parseInt("" + super.get(key));
	}
	
	
	public byte[] getBytes(String key){
		return (byte[])super.get(key);
	}
	
	
	public byte getByte(String key){
		Object obj = super.get(key);
		if(null != obj && obj instanceof Integer){ 
			int castByte = Integer.parseInt("" + super.get(key));
			if (castByte>127) {
				return Byte.parseByte(Integer.toString(castByte-256));
			} else {
				return Byte.parseByte(Integer.toString(castByte));
			}
		} else if(null != obj && obj instanceof BigDecimal){
			return Byte.parseByte("" + ((BigDecimal)obj).toString());
		}
		
		
		return Byte.parseByte(super.get(key).toString());
	}
	
	
	public double getDouble(String key){
		Object obj = super.get(key);
		if(null != obj && obj instanceof Double){ 
			return Double.parseDouble("" + super.get(key));
		} else if(null != obj && obj instanceof BigDecimal){
			return Double.parseDouble("" + ((BigDecimal)obj).toString());
		}
		
		return Double.parseDouble("" + super.get(key));
	}
	
	
	public float getFloat(String key){
		Object obj = super.get(key);
		if(null != obj && obj instanceof Double){ 
			return Float.parseFloat("" + super.get(key));
		} else if(null != obj && obj instanceof BigDecimal){
			return Float.parseFloat("" + ((BigDecimal)obj).toString());
		}
		
		return Float.parseFloat("" + super.get(key));
	}
	
	public short getShort(String key){
		Object obj = super.get(key);
		if(null != obj && obj instanceof Integer){ 
			return Short.parseShort("" + super.get(key));
		} else if(null != obj && obj instanceof BigDecimal){
			return Short.parseShort("" + ((BigDecimal)obj).toString());
		}
		
		return Short.parseShort("" + super.get(key));
	}
	
	
	public char getChar(String key){
		return (Character)super.get(key);
	}
	
	
	public boolean getBoolean(String key){
		return (Boolean)super.get(key);
	}
	
	public long getLong(String key){
		Object obj = super.get(key);
		if(null != obj && obj instanceof Integer){ 
			return Long.parseLong("" + super.get(key));
		} else if(null != obj && obj instanceof BigDecimal){
			return Long.parseLong("" + ((BigDecimal)obj).toString());
		}
		
		return Long.parseLong("" + super.get(key));
	}

}
