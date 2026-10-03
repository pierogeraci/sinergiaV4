package it.csa.sinergia.engine.application.outputport;


import org.codehaus.commons.compiler.CompileException;

import java.lang.reflect.InvocationTargetException;
import java.util.Map;

public interface CodeEngineOutPort {
    Object executeRule(String ruleName, String code, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException;

    /**
     * Executes code submitted by the interactive rule tester with a non-mutating SDK.
     *
     * <p>This is deliberately a separate operation from {@link #executeRule(String, String, Map)}
     * so callers cannot accidentally turn a test into an operational rule execution.</p>
     */
    Object executeRuleForTest(String ruleName, String code, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException;

    Class<?> compileRule(String ruleName, String code) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException;
}
