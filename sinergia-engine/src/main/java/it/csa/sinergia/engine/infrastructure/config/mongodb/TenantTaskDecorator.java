package it.csa.sinergia.engine.infrastructure.config.mongodb;

import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

import java.util.Map;

public class TenantTaskDecorator implements TaskDecorator {
    @Override
    public Runnable decorate(Runnable r) {
        String db = TenantContext.getDatabase();
        Map<String, String> mdc = MDC.getCopyOfContextMap();
        return () -> {
            try {
                TenantContext.setDatabase(db);
                if (mdc != null) MDC.setContextMap(mdc);
                r.run();
            } finally {
                TenantContext.clear();
                MDC.clear();
            }
        };
    }
}