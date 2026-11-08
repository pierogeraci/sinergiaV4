package it.csa.sinergia.user.manager.aop.aspect;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Aspect
@Component
public class LogAspect {

    private final Gson gson = new GsonBuilder().create();

    @Around("execution(* it.csa.sinergia.user.manager.controllers..*(..))")
    public Object uuidAroundAdvice(ProceedingJoinPoint pjp) throws Throwable {
        List<Object> safeArgs = Arrays.stream(pjp.getArgs())
                .filter(arg -> !(arg instanceof HttpServletRequest)) // esclude HttpServletRequest
                .filter(arg -> arg != null && !arg.getClass().getPackageName().startsWith("java.")) // esclude classi del JDK
                .collect(Collectors.toList());

        try {
            log.info("Request {} with args: {}", pjp.getSignature(), gson.toJson(safeArgs));
        } catch (Exception e) {
            log.warn("Impossibile serializzare gli argomenti per {}: {}", pjp.getSignature(), e.getMessage());
        }

        Object result = pjp.proceed();

        try {
            log.info("Response {}: {}", pjp.getSignature(), gson.toJson(result));
        } catch (Exception e) {
            log.warn("Impossibile serializzare la response per {}: {}", pjp.getSignature(), e.getMessage());
        }

        return result;
    }
}
