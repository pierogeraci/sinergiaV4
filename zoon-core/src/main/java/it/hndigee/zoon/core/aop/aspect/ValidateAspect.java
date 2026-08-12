package it.hndigee.zoon.core.aop.aspect;

import com.google.gson.Gson;
import it.hndigee.zoon.core.services.AuthService;
import it.hndigee.zoon.core.utils.ConstantsDoc;
import it.hndigee.zoon.core.utils.ConstantsParameters;
import it.hndigee.zoon.zoon_utils.exceptions.UnauthorizedException;
import it.hndigee.zoon.zoon_utils.model.AuthInfoDTO;
import it.hndigee.zoon.zoon_utils.utils.RequestContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Slf4j
@Aspect
@Order(2)
@Component
public class ValidateAspect {

    @Autowired
    public ValidateAspect(AuthService authService) {
        this.authService = authService;
    }

    private final AuthService authService;


/*    @Around("execution(* it.hndigee.zoon.core.controllers.*.* (..)) && !@annotation(it.hndigee.zoon.core.aop.annotations.NoTokenValidation) && !execution(* it.hndigee.zoon.core.controllers.*.getCountAllNotificationsUnreadByUserProfile(..))")
    public Object validateToken(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        Signature signature = proceedingJoinPoint.getSignature();
        RequestContext context = RequestContext.getContext();
        if (!authService.verifyToken(context.getHeaderParameter(ConstantsParameters.ZOON_CLIENT), context.getHeaderParameter(ConstantsParameters.KEY_SESSION), true)) {
            throw new UnauthorizedException();
        }
        AuthInfoDTO authInfo = authService.getAuthInfo();
        context.setAuthInfo(authInfo);
        log.info("Request {}", signature);
        Object[] args = proceedingJoinPoint.getArgs();
        Gson gson = new Gson();
        log.info("Parametri Request {}", gson.toJson(args));
        Object value = proceedingJoinPoint.proceed();
        return value;
    }*/

/*    @Around("execution(* it.hndigee.zoon.core.controllers.*.*(..)) && !@annotation(it.hndigee.zoon.core.aop.annotations.NoTokenValidation) && execution(* it.hndigee.zoon.core.controllers.*.getCountAllNotificationsUnreadByUserProfile(..)))")
    public Object validateTokenAccesTime(ProceedingJoinPoint proceedingJoinPoint) throws Throwable {
        Signature signature = proceedingJoinPoint.getSignature();
        RequestContext context = RequestContext.getContext();
        if (!authService.verifyToken(context.getHeaderParameter(ConstantsParameters.ZOON_CLIENT), context.getHeaderParameter(ConstantsParameters.KEY_SESSION), false)) {
            throw new UnauthorizedException();
        }
        AuthInfoDTO authInfo = authService.getAuthInfo();
        context.setAuthInfo(authInfo);
        log.info("Request {}", signature);
        Object[] args = proceedingJoinPoint.getArgs();
        Gson gson = new Gson();
        log.info("Parametri Request {}", gson.toJson(args));
        Object value = proceedingJoinPoint.proceed();
        return value;
    }*/
}
