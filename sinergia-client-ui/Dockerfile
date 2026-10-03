# Fase di build (costruzione del JAR)
FROM docker.io/node:22-alpine AS builder

# Imposta la directory di lavoro
WORKDIR /workspace/app

# Copia i file necessari per la build
COPY ./ .

# Costruisci il JAR (skipTests per saltare i test in fase di build Docker)
RUN npm install && npm run build

FROM docker.io/nginx:1.25.4-alpine
  
RUN apk update && \
    apk upgrade && \
    apk add --no-cache \
    curl
 
COPY ./nginx-default.conf /etc/nginx/conf.d/default.conf
 
COPY ./nginx.conf /etc/nginx/nginx.conf
 
COPY --from=builder /workspace/app/dist/zoon-client-ui /usr/share/nginx/html
 
EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]