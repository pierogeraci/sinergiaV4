package it.hndigee.zoonengine.infrastructure.codengine;

import it.hndigee.zoonengine.application.outputport.CodeEngineOutPort;
import it.hndigee.zoonengine.application.outputport.ZoonSDK;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.codehaus.commons.compiler.CompileException;
import org.codehaus.janino.SimpleCompiler;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;

import static it.hndigee.zoonengine.infrastructure.codengine.utils.ConstCodeEngine.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class JaninoCodeEngine implements CodeEngineOutPort {

    private final ZoonSDK zoonSDK;

    @Override
    public Object executeRule(String ruleName, String code, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Rule '" + ruleName + "' has no code to execute");
        }

        SimpleCompiler compiler = new SimpleCompiler();
        compiler.cook(code);
        Class<?> generatedClass = compiler.getClassLoader().loadClass(ruleName);
        Object instance = generatedClass.getDeclaredConstructor().newInstance();
        Method runMethod = generatedClass.getMethod(RUN_METHOD, Map.class);
        parameters.put(ZOON_SDK, zoonSDK);
        parameters.put(RULE_LOGGER, log);
        return runMethod.invoke(instance, parameters);
    }

    @Override
    public Class<?> compileRule(String ruleName, String code) throws CompileException, ClassNotFoundException {
        SimpleCompiler compiler = new SimpleCompiler();
        compiler.cook(code);
        return compiler.getClassLoader().loadClass(ruleName);
        //return generatedClass.getDeclaredConstructor().newInstance();
    }


}
