package it.csa.sinergia.core.aop.aspect;

import it.csa.sinergia.core.utils.ConstantsDoc;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Aspect
@Order(1)
@Configuration
public class TimerAspect {

    @Around("@annotation(it.csa.sinergia.core.aop.annotations.TrackTime)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        Logger log = logger(joinPoint.getClass());
        long startTime = System.currentTimeMillis();
        Object obj = joinPoint.proceed();
        long timeTaken = System.currentTimeMillis() - startTime;
        log.info("Esecuzione di {} in {} ms", joinPoint, timeTaken);
        return obj;
    }

    private Logger logger(Class<? extends ProceedingJoinPoint> class1) {
        return LoggerFactory.getLogger(class1);
    }

}
