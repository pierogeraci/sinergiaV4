package it.csa.sinergia.communicator.aop.aspect;

import com.google.gson.Gson;
import it.csa.sinergia.communicator.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Slf4j
@Aspect
@Component
public class LogAspect {

    @Around("execution(* it.csa.sinergia.communicator.controllers..*(..))")
    public Object uuidAroundAdvice(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        Signature signature = proceedingJoinPoint.getSignature();
        log.info("Request {}", signature);
        Object[] args = proceedingJoinPoint.getArgs();
        Gson gson = new Gson();
        log.info("Parametri Request {}", gson.toJson(args));
        Object value = proceedingJoinPoint.proceed();
        log.info("Response {} ", value);
        return value;
    }

}
