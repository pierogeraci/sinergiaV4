# Sinergia-Client-UI

MicroServizio dello strato di presentazione (SPA) composto dai componenti che l’utente visualizza e con cui interagisce per accedere ed utilizzare le funzionalità disponibili in sinergia. Il pattern architetturale utilizzato è MVVM.

# key per recaptcha
1. ambienti di test: '6Lf_xtYZAAAAAIiRNfMSqnj-IgTqV5oDz4wbOncp'
2. ambienti di produzione: '6LdpYtYZAAAAAI2izqta0V8oFCDpXNeTjFlroX5Y'

## Azioni preliminari per i rilascio sulle macchine
1. set costante SINERGIA_DOMAIN_URL = ''
2. set costante SITE_KEY = '6LdpYtYZAAAAAI2izqta0V8oFCDpXNeTjFlroX5Y';

## Ambienti

per i puntamenti verificare file sul wiki disponibile al link:
https://wiki.humanativaspa.lan/xwiki/bin/view/Progetti/Sinergia/Ambienti%20e%20Puntamenti/

Release OKD             -  http://zoon-client:8080/zoon-client

###Lanch  in  Terminal per DEV
    ng build  --prod

###Config angular.json
    La build in modalita --prod la dir mock deve essere esclusa

###Avviare BE
    sinergiaframework sulla 116
        cd /opt/sinergiaframework-5.4.15
        start.sh
    
    ms sulla 78
        ps -efa | grep java      <- lista dei ms che sta su
        alias                    <- lista alias
        pkill - ???
        
        // lanciare tutti gli alia ...start (sono 8 ms)
        communicatorstart
        ...
        
        sinergiaclientstart lanciare per ultimo

### NOTA!!! prima di rilasciare MASTER
    correggere la versione su package.json & pom.xml

###  il deploy su Artifactory del war
    dalla dir con pom.xml
    crea war e lo mette in locale 
      mvn clean install
  
    Deploy - crea war e lo mette su artifactory
      mvn clean deploy
  
    Artifactory - JFrog
      Dentro in artifactory (sinergia-client-ui) si trova war creato.

	  <version>1.5.0-SNAPSHOT</version>  - snapshot specifica che la build va in repo di snapshot (per develop)
	  <version>1.5.0</version>  - specifica che la build va in repo release  (2 repo di maven - release & snapshot)
