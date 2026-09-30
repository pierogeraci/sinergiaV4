package it.hndigee.zoon.communicator.aop.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import it.hndigee.zoon.communicator.utils.ConstantsDoc;

/**
 * @author {@value ConstantsDoc#DOC_COPYRIGHT}
 */
@Aspect
@Configuration
public class TimerAspect {

    @Around("@annotation(it.hndigee.zoon.communicator.aop.annotations.TrackTime)")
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
