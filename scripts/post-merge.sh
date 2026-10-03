#!/bin/bash
# Post-merge setup per il progetto Sinergia.
# I workflow ricompilano i rispettivi microservizi al riavvio
# (ogni comando esegue `mvn clean package -DskipTests`), quindi qui
# non serve una build: basta assicurarsi che lo stub sinergia-utils sia
# installato nel repository Maven locale, se non lo è già.
set -e

if [ -d "sinergia-utils" ] && [ ! -d "$HOME/.m2/repository/it/csa/sinergia/utils/sinergia-utils" ]; then
  (cd sinergia-utils && mvn install -DskipTests -q)
fi

echo "post-merge setup OK"
