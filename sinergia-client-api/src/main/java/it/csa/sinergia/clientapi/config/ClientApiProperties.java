package it.csa.sinergia.clientapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurazione del servizio. I nomi di entità, proprietà e contenuto sono configurabili: il
 * contratto esterno ({@code id_documento}, {@code file}) resta fisso, la mappatura interna no.
 */
@ConfigurationProperties(prefix = "client-api")
public class ClientApiProperties {

    private final Documents documents = new Documents();
    private final Engine engine = new Engine();
    private final Integrations integrations = new Integrations();
    private final Limits limits = new Limits();

    public Documents getDocuments() { return documents; }
    public Engine getEngine() { return engine; }
    public Integrations getIntegrations() { return integrations; }
    public Limits getLimits() { return limits; }

    public static class Documents {
        private String entityName = "document";
        private String keyProperty = "id_documento";
        private String contentName = "AssetDocument";
        private String titleProperty = "titolo";
        private String sizeProperty = "dimensione_byte";
        private String hashProperty = "hash";
        private String hashAlgorithmProperty = "hash_algoritmo";

        public String getEntityName() { return entityName; }
        public void setEntityName(String entityName) { this.entityName = entityName; }
        public String getKeyProperty() { return keyProperty; }
        public void setKeyProperty(String keyProperty) { this.keyProperty = keyProperty; }
        public String getContentName() { return contentName; }
        public void setContentName(String contentName) { this.contentName = contentName; }
        public String getTitleProperty() { return titleProperty; }
        public void setTitleProperty(String titleProperty) { this.titleProperty = titleProperty; }
        public String getSizeProperty() { return sizeProperty; }
        public void setSizeProperty(String sizeProperty) { this.sizeProperty = sizeProperty; }
        public String getHashProperty() { return hashProperty; }
        public void setHashProperty(String hashProperty) { this.hashProperty = hashProperty; }
        public String getHashAlgorithmProperty() { return hashAlgorithmProperty; }
        public void setHashAlgorithmProperty(String value) { this.hashAlgorithmProperty = value; }
    }

    public static class Engine {
        private String url = "http://127.0.0.1:8085";
        private int connectTimeoutMs = 3000;
        private int readTimeoutMs = 120000;
        private int identityReadTimeoutMs = 10000;

        /**
         * Radice dell'engine. La variabile d'ambiente condivisa con gli altri servizi termina con
         * "/ws-impl" (vedi require-new-runtime.sh): il suffisso va tolto, come fa sinergia-api.
         */
        public String getUrl() { return url == null ? null : url.replaceAll("/+$", "").replaceAll("/ws-impl$", ""); }
        public void setUrl(String url) { this.url = url; }
        public int getConnectTimeoutMs() { return connectTimeoutMs; }
        public void setConnectTimeoutMs(int value) { this.connectTimeoutMs = value; }
        public int getReadTimeoutMs() { return readTimeoutMs; }
        public void setReadTimeoutMs(int value) { this.readTimeoutMs = value; }
        public int getIdentityReadTimeoutMs() { return identityReadTimeoutMs; }
        public void setIdentityReadTimeoutMs(int value) { this.identityReadTimeoutMs = value; }
    }

    public static class Integrations {
        private String registryPath = "";
        private String privateKeyPath = "";
        private String issuer = "http://localhost:8085/local-auth";

        public String getRegistryPath() { return registryPath; }
        public void setRegistryPath(String registryPath) { this.registryPath = registryPath; }
        public String getPrivateKeyPath() { return privateKeyPath; }
        public void setPrivateKeyPath(String privateKeyPath) { this.privateKeyPath = privateKeyPath; }
        public String getIssuer() { return issuer; }
        public void setIssuer(String issuer) { this.issuer = issuer; }
    }

    public static class Limits {
        /** Dimensione massima del JSON di creazione. */
        private int jsonBytes = 262144;
        /** Dimensione massima del file; deve coincidere con il limite dell'engine. */
        private long fileBytes = 104857600;
        private int requestsPerMinute = 120;
        private int trackedClients = 10000;
        private int concurrentRequests = 4;

        public int getJsonBytes() { return jsonBytes; }
        public void setJsonBytes(int jsonBytes) { this.jsonBytes = jsonBytes; }
        public long getFileBytes() { return fileBytes; }
        public void setFileBytes(long fileBytes) { this.fileBytes = fileBytes; }
        public int getRequestsPerMinute() { return requestsPerMinute; }
        public void setRequestsPerMinute(int value) { this.requestsPerMinute = value; }
        public int getTrackedClients() { return trackedClients; }
        public void setTrackedClients(int trackedClients) { this.trackedClients = trackedClients; }
        public int getConcurrentRequests() { return concurrentRequests; }
        public void setConcurrentRequests(int value) { this.concurrentRequests = value; }
    }
}
