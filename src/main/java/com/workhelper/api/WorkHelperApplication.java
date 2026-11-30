package com.workhelper.api;

import com.workhelper.api.config.AppContextProvider;
import com.workhelper.api.socket.SocketMain;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Optional;


@SpringBootApplication
public class WorkHelperApplication /*extends SpringBootServletInitializer*/  {
    static Logger logger = LoggerFactory.getLogger(WorkHelperApplication.class);

	public static void main(String[] args) {
		int coreCount = Runtime.getRuntime().availableProcessors();

		logger.info("WorkHelperApplication [coreCount] :: {}", Optional.of(coreCount));

		SpringApplication app = new SpringApplication(WorkHelperApplication.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.run(args);

		SocketMain main = AppContextProvider.getContext().getBean(SocketMain.class);
		main.initMessage();
		main.loadInitSocket();
		main.loadSchedule();
		main.startLoopGrpSockect();
	}
}
