//package com.workhelper.api.config;
//
//import org.h2.tools.Server;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.DisposableBean;
//import org.springframework.beans.factory.InitializingBean;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
//import org.springframework.context.annotation.Configuration;
//
///**
// * H2 웹 콘솔 (브라우저에서 DB 조회용).
// * 앱이 WebApplicationType.NONE 이라 spring.h2.console 은 동작하지 않으므로
// * H2 내장 웹서버를 별도 포트로 띄운다. 기본은 localhost 에서만 접속 가능.
// * 포트가 이미 사용 중이면(다른 앱이 콘솔을 띄운 경우) 경고만 남기고 앱은 계속 기동한다.
// * H2 콘솔 하나로 어떤 DB 파일이든 JDBC URL 만 바꿔 접속할 수 있다.
// */
//@Configuration
//@ConditionalOnProperty(name = "sk.h2.console.enabled", havingValue = "true")
//public class H2ConsoleConfig implements InitializingBean, DisposableBean {
//
//    private static final Logger logger = LoggerFactory.getLogger(H2ConsoleConfig.class);
//
//    @Value("${sk.h2.console.port:3000}")
//    private String port;
//
//    private Server server;
//
//    @Override
//    public void afterPropertiesSet() {
//        try {
//            server = Server.createWebServer("-webPort", port).start();
//            logger.info("[H2] web console started :: http://localhost:{}", port);
//        } catch (Exception e) {
//            logger.warn("[H2] web console not started (port {} in use?) :: {}", port, e.getMessage());
//        }
//    }
//
//    @Override
//    public void destroy() {
//        if (server != null) {
//            server.stop();
//        }
//    }
//}
