package it.csa.sinergia.client_doc.aop.aspect;

import com.google.gson.Gson;
import it.csa.sinergia.client_doc.utils.ConstantsDoc;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Aspect
@Component
public class LogAspect {

    @Around("execution(* it.csa.sinergia.client_doc.controllers.*.* (..))")
    public Object uuidAroundAdvice(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        Signature signature = proceedingJoinPoint.getSignature();
        log.info("Request {}", signature);
        Object[] args = proceedingJoinPoint.getArgs();
        try {
            // Esclude argomenti non serializzabili (es. HttpServletRequest) che
            // su Java 17+ causano InaccessibleObjectException con Gson.
            Object[] loggableArgs = java.util.Arrays.stream(args)
                    .filter(a -> !(a instanceof javax.servlet.ServletRequest)
                            && !(a instanceof javax.servlet.ServletResponse))
                    .toArray();
            Gson gson = new Gson();
            log.info("Parametri Request {}", gson.toJson(loggableArgs));
        } catch (Exception ex) {
            log.debug("Parametri Request non serializzabili: {}", ex.getMessage());
        }
        Object value = proceedingJoinPoint.proceed();
        log.info("Response {} ", value);
        return value;
    }

}
