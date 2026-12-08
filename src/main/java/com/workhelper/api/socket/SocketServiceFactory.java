package com.workhelper.api.socket;

import com.workhelper.api.socket.service.SocketService;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class SocketServiceFactory {

    private final Map<String, SocketService> servicesByType;

	public SocketServiceFactory(Map<String, SocketService> handlers) {
       this.servicesByType = handlers;
    }

    public SocketService get(String type) {
        return servicesByType.getOrDefault(type, servicesByType.get("socketServiceImpl"));
    }
}