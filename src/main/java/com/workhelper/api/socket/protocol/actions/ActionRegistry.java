package com.workhelper.api.socket.protocol.actions;

import com.workhelper.api.config.AppContextProvider;
import com.workhelper.api.socket.dto.ReciveDto;
import com.workhelper.api.socket.vo.ScheduleVo;
import com.workhelper.api.socket.vo.SocketEventVo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationContext;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

public class ActionRegistry {

    // key: "userController.getUser", value: 실행 가능한 함수
    private final Map<String, Function<ReciveDto, Object>> registry = new HashMap<>(); // 비즈니스로직 전용
    private final Map<String, Function<SocketEventVo, Object>> eventRegistry = new HashMap<>(); // 이벤트 전용
    private final Map<String, Function<ScheduleVo, Object>> schRegistry = new HashMap<>(); // 스케줄 전용
    ApplicationContext cxt;
    Logger logger = LoggerFactory.getLogger(ActionRegistry.class);

    public ActionRegistry(ApplicationContext cxt) {
        this.cxt = cxt;
        init();
    }

    public void init() {
        // Spring 컨텍스트의 모든 빈을 순회
        cxt.getBeansOfType(Object.class).forEach((beanName, bean) -> {
            // 각 빈의 메서드 중 @BzHandler 달린 것만 등록
            Class<?> targetClass = AopUtils.getTargetClass(bean);
            for (Method method : targetClass.getDeclaredMethods()) {
                BzHandler annotation = method.getAnnotation(BzHandler.class);
                if (annotation != null) {
                    String key = annotation.value();
                    // @Async 등 AOP 인터셉터가 동작하도록 proxy 클래스의 method로 invoke
                    registry.put(key, reciveDto -> {
                        try {
                            //    @BzHandler("testProccess")  이렇게 등록해서 사용
                            //    public void test(ReciveDto reciveData) {
                            //    }
                            return method.invoke(bean, reciveDto);
//                            return proxyMethod.invoke(bean, reciveDto);
                        } catch (Exception e) {
                            throw new RuntimeException("액션 실행 실패: " + key, e);
                        }
                    });
                    logger.info("ActionRegistry added : {}", key);
                }

                BzEventHandler bzEvent = method.getAnnotation(BzEventHandler.class);
                if (bzEvent != null) {
                    String key = bzEvent.value();
                    eventRegistry.put(key, eventVo -> {
                        try {
                            //    @BzEventHandler("testEventProccess")  이렇게 등록해서 사용
                            //    public void test(SocketEventVo eventVo) {
                            //    }
                            //return proxyMethod.invoke(bean, eventVo);
                            return method.invoke(bean, eventVo);
                        } catch (Exception e) {
                            throw new RuntimeException("액션 실행 실패: " + key, e);
                        }
                    });
                    logger.info("eventRegistry added : {}", key);
                }

                SchHandler schAction = method.getAnnotation(SchHandler.class);
                if (schAction != null) {
                    String key = schAction.value();
                    schRegistry.put(key, sch -> {
                        try {
                            //    @SchHandler("testEventProccess")  이렇게 등록해서 사용
                            //    public void test(ScheduleVo sch) {
                            //    }
                            //return proxyMethod.invoke(bean, sch);
                            return method.invoke(bean, sch);
                        } catch (Exception e) {
                            throw new RuntimeException("액션 실행 실패: " + key, e);
                        }
                    });
                    logger.info("schRegistry added : {}", key);
                }
            }
        });
        logger.info("Registry ==================================================");
        logger.info("ActionRegistry total actions size = {} ", registry.size());
        logger.info("eventRegistry  total actions size = {} ", eventRegistry.size());
        logger.info("schRegistry    total actions size = {} ", schRegistry.size());
        logger.info("==========================================================");
    }


    public Object runAction(String key, ReciveDto reciveDto) {
        return getAction(key).apply(reciveDto);
    }

    public Object runAction(String key, ScheduleVo event) {
        return getSchAction(key).apply(event);
    }

    public Object runAction(String key, SocketEventVo event) {
        return getEventAction(key).apply(event);
    }


    public Function<ReciveDto, Object> getAction(String key) {
        Function<ReciveDto, Object> action = registry.get(key);
        if (action == null) {
            throw new IllegalArgumentException("ActionRegistry has no Action: " + key);
        }
        return action;
    }


    public Function<SocketEventVo, Object> getEventAction(String key) {
        Function<SocketEventVo, Object> action = eventRegistry.get(key);
        if (action == null) {
            throw new IllegalArgumentException("EventRegistry has no Action: " + key);
        }
        return action;
    }


    public Function<ScheduleVo, Object> getSchAction(String key) {
        Function<ScheduleVo, Object> action = schRegistry.get(key);
        if (action == null) {
            throw new IllegalArgumentException("SchRegistry has no Action: " + key);
        }
        return action;
    }

    // @Async 등 AOP 인터셉터가 동작하도록 proxy 클래스에서 method를 가져옴
    private Method getProxyMethod(Object bean, Method targetMethod) {
        try {
            return bean.getClass().getMethod(targetMethod.getName(), targetMethod.getParameterTypes());
        } catch (NoSuchMethodException e) {
            return targetMethod; // proxy에 없으면 원본 사용 (fallback)
        }
    }
}