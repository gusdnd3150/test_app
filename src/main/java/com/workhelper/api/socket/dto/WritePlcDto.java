package com.workhelper.api.socket.dto;


import com.workhelper.api.model.SMap;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
public class WritePlcDto extends SendDto{
    String alias;
    String addr;
    int length;
}
