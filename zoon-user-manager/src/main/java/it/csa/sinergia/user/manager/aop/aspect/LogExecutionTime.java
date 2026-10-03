package it.csa.sinergia.user.manager.aop.aspect;

import it.csa.sinergia.user.manager.utils.ConstantsDoc;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogExecutionTime {

}
