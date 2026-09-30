#!/bin/bash
# Post-merge setup per il progetto Zoon.
# I workflow ricompilano i rispettivi microservizi al riavvio
# (ogni comando esegue `mvn clean package -DskipTests`), quindi qui
# non serve una build: basta assicurarsi che lo stub zoon-utils sia
# installato nel repository Maven locale, se non lo è già.
set -e

if [ -d "zoon-utils" ] && [ ! -d "$HOME/.m2/repository/it/hndigee/zoon-utils" ]; then
  (cd zoon-utils && mvn install -DskipTests -q)
fi

echo "post-merge setup OK"
