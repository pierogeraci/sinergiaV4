package it.csa.sinergia.engine.infrastructure.codengine;

import it.csa.sinergia.engine.application.outputport.CodeEngineOutPort;
import it.csa.sinergia.engine.application.outputport.SinergiaSDK;
import it.csa.sinergia.engine.domain.service.ApiRuleContext;
import it.csa.sinergia.engine.domain.service.SinergiaSDKImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.codehaus.commons.compiler.CompileException;
import org.codehaus.janino.SimpleCompiler;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;

import static it.csa.sinergia.engine.infrastructure.codengine.utils.ConstCodeEngine.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class JaninoCodeEngine implements CodeEngineOutPort {

    private final SinergiaSDK sinergiaSDK;

    @Override
    public Object executeRule(String ruleName, String code, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        return executeCompiledRule(ruleName, code, parameters, sinergiaSDK);
    }

    @Override
    public Object executeRuleForTest(String ruleName, String code, Map<String, Object> parameters) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        return executeCompiledRule(ruleName, code, parameters, readOnlySDK());
    }

    @Override
    public Object executeApiRule(String ruleName, String code, Map<String, Object> parameters, ApiRuleContext context) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        if (!(sinergiaSDK instanceof SinergiaSDKImpl sinergiaSDKImpl)) {
            // Fail-closed: senza l'implementazione standard non si può vincolare l'identità.
            throw new IllegalStateException("SDK per le regole API non disponibile");
        }
        return executeCompiledRule(ruleName, code, parameters,
                ApiSinergiaSDKProxy.create(sinergiaSDKImpl.forApi(context)));
    }

    private Object executeCompiledRule(String ruleName, String code, Map<String, Object> parameters, SinergiaSDK executionSDK) throws CompileException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Rule '" + ruleName + "' has no code to execute");
        }

        SimpleCompiler compiler = new SimpleCompiler();
        try {
            compiler.cook(code);
        } catch (CompileException ce) {
            // Re-throw enriched with the rule name so the exception handler can produce a
            // meaningful error message for the client instead of a generic 500.
            throw new CompileException(
                    "Compile error in rule '" + ruleName + "': " + ce.getMessage(),
                    ce.getLocation());
        }
        Class<?> generatedClass = compiler.getClassLoader().loadClass(ruleName);
        Object instance = generatedClass.getDeclaredConstructor().newInstance();
        Method runMethod = generatedClass.getMethod(RUN_METHOD, Map.class);
        parameters.put(SINERGIA_SDK, executionSDK);
        parameters.put(RULE_LOGGER, log);
        return runMethod.invoke(instance, parameters);
    }

    private SinergiaSDK readOnlySDK() {
        if (sinergiaSDK instanceof SinergiaSDKImpl sinergiaSDKImpl) {
            /*
             * Keep the concrete type for existing saved rules that cast the SDK to
             * SinergiaSDKImpl. The copy shares the normal read services but rejects all
             * operations that can have side effects.
             */
            return sinergiaSDKImpl.readOnlyCopy();
        }
        return ReadOnlySinergiaSDKProxy.create(sinergiaSDK);
    }

    @Override
    public Class<?> compileRule(String ruleName, String code) throws CompileException, ClassNotFoundException {
        SimpleCompiler compiler = new SimpleCompiler();
        compiler.cook(code);
        return compiler.getClassLoader().loadClass(ruleName);
        //return generatedClass.getDeclaredConstructor().newInstance();
    }


}
