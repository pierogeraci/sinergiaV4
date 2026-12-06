package it.csa.sinergia.client_doc.aop.annotations;

import it.csa.sinergia.client_doc.utils.ConstantsDoc;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author {@value ConstantsDoc#OTHER_AUTHOR}
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TrackTime {

}
