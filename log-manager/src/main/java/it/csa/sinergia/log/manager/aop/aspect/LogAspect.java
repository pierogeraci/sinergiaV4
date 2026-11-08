package it.csa.sinergia.log.manager.aop.aspect;

import com.google.gson.Gson;
import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Slf4j
@Aspect
@Component
public class LogAspect {

    @Around("execution(* it.csa.sinergia.log.manager.controllers.*.*(..))")
    public Object uuidAroundAdvice(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        Signature signature = proceedingJoinPoint.getSignature();
        log.info("Request {}", signature);
        Object[] args = proceedingJoinPoint.getArgs();
        Gson gson = new Gson();
        Object[] loggableArgs = Arrays.stream(args)
                .filter(a -> !(a instanceof ServletRequest) && !(a instanceof ServletResponse))
                .collect(Collectors.toList()).toArray();
        log.info("Parametri Request {}", gson.toJson(loggableArgs));
        Object value = proceedingJoinPoint.proceed();
        log.info("Response {} ", value);
        return value;
    }

}
