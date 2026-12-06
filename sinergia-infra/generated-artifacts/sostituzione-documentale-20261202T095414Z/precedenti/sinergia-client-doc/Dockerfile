ARG DOCKER_REGISTRY=""

# Fase di build (costruzione del JAR)
FROM ${DOCKER_REGISTRY}/zoon-refactoring-infra/zoon-ms-baseimage:latest AS builder

# Imposta la directory di lavoro
WORKDIR /workspace/app

# Copia i file necessari per la build
COPY pom.xml .
COPY src src

# Costruisci il JAR (skipTests per saltare i test in fase di build Docker)
RUN ./mvnw clean package -DskipTests

# Fase di runtime
FROM ${DOCKER_REGISTRY}/zoon-refactoring-infra/zoon-ms-baseimage:latest AS runtime

# Imposta la timezone a UTC
ENV TZ=UTC
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# Crea la directory di lavoro
WORKDIR /app

# Copia il JAR dalla fase di build
COPY --from=builder /workspace/app/target/sinergia-client-doc-*.jar sinergia-client-doc.jar

# Esponi la porta
EXPOSE 8086

# Configura i parametri JVM per 8GB di memoria
ENV JAVA_OPTS="-XX:MaxRAMPercentage=80.0 -Duser.timezone=UTC"

# Comando di avvio
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar /app/sinergia-client-doc.jar"]

LABEL version="0.5.0"