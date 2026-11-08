package it.csa.sinergia.log.manager.aop.aspect;

import it.csa.sinergia.log.manager.utils.ConstantsDoc;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 * @version {@value ConstantsDoc#DOC_VERSION}
 */
@Aspect
@Configuration
public class TimerAspect {

    @Around("@annotation(it.csa.sinergia.log.manager.aop.annotations.TrackTime)")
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