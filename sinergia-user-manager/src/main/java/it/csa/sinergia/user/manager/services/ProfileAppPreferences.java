package it.csa.sinergia.user.manager.services;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** UI preferences use the verified engine identity, not the optional SQL profile mirror. */
@Service
@RequiredArgsConstructor
public class ProfileAppPreferences {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    public static class Entry {
        public Long appId;
        public boolean defaultApp;
        public java.sql.Timestamp lastOpened;
        public List<String> entities;
    }
    public Map<Long, Entry> read(NotificationIdentity.Scope scope) {
        Map<Long, Entry> result = new HashMap<>();
        jdbc.query("select * from sinergia_user_manager.client_app_preference where tenant_id=? and profile_id=?",
                rs -> {
                    Entry e = new Entry(); e.appId=rs.getLong("app_id"); e.defaultApp=rs.getBoolean("default_app");
                    e.lastOpened=rs.getTimestamp("last_opened");
                    String text=rs.getString("custom_entities");
                    try { if(text!=null) e.entities=json.readValue(text,new TypeReference<List<String>>(){}); }
                    catch(Exception ex) { throw new IllegalStateException("Invalid stored application preferences",ex); }
                    result.put(e.appId,e);
                }, scope.getTenantId(), scope.getProfileId());
        return result;
    }
    @Transactional
    public void save(NotificationIdentity.Scope scope, Long appId, List<String> entities, boolean defaultApp) {
        // Serialize concurrent preference updates for the same mailbox.
        jdbc.query("select pg_advisory_xact_lock(hashtextextended(?,0))", rs -> {},
                scope.getTenantId() + "/" + scope.getProfileId());
        String text;
        try { text=json.writeValueAsString(new LinkedHashSet<>(entities)); }
        catch(Exception ex) { throw new IllegalArgumentException("Invalid application entities",ex); }
        if(defaultApp) jdbc.update("update sinergia_user_manager.client_app_preference set default_app=false where tenant_id=? and profile_id=?",
                scope.getTenantId(), scope.getProfileId());
        jdbc.update("insert into sinergia_user_manager.client_app_preference(tenant_id,profile_id,app_id,custom_entities,default_app) values(?,?,?,?,?) "
                +"on conflict(tenant_id,profile_id,app_id) do update set custom_entities=excluded.custom_entities, default_app=excluded.default_app",
                scope.getTenantId(),scope.getProfileId(),appId,text,defaultApp);
    }
    public void opened(NotificationIdentity.Scope scope, Long appId) {
        jdbc.update("insert into sinergia_user_manager.client_app_preference(tenant_id,profile_id,app_id,last_opened) values(?,?,?,current_timestamp) "
                +"on conflict(tenant_id,profile_id,app_id) do update set last_opened=excluded.last_opened",
                scope.getTenantId(),scope.getProfileId(),appId);
    }
}