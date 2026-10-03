# Isolated local acceptance environment; not production configuration.
# PostgreSQL trust authentication is restricted to loopback on this test cluster.
SINERGIA_FRESH_INSTALLATION=1
PGHOST=127.0.0.1
PGPORT=55433
PGDATABASE=sinergia_acceptance
PGUSER=sinergia
PGPASSWORD=
POSTGRES_URI=jdbc:postgresql://127.0.0.1:55433/sinergia_acceptance
POSTGRES_USER=sinergia
POSTGRES_PWD=
SPRING_DATA_MONGODB_URI='mongodb://127.0.0.1:27029/?replicaSet=rsSinergiaAcceptance&directConnection=true'
SINERGIA_TENANT=master
AUTH_MODE=local
JAVA_HOME_JDK24=/tmp/sinergia-jdk24
JAVA_TOOL_OPTIONS='-XX:ActiveProcessorCount=2 -Xmx768m'
KIE_SERVER_HOST=http://127.0.0.1
KIE_SERVER_PORT=18180
CORS_URL="http://localhost:4200,http://localhost:5000,http://127.0.0.1:5000,http://127.0.0.1:4200,https://${REPLIT_DEV_DOMAIN},https://${REPLIT_DEV_DOMAIN}:4200,https://${REPLIT_DEV_DOMAIN}:5000"