package it.hndigee.zoonengine.application.outputport;


import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.Map;

public interface CodeEngineOutPort {
    Object executeRule(String ruleName, String code, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException;

    Class<?> compileRule(String ruleName, String code) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException;
}
