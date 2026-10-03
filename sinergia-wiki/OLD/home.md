# Documentazione Tecnica – Framework Zoon

## 1. Overview del Sistema
- [[Panoramica Generale del Framework Zoon]]
- [[Principi Architetturali e Linee Guida]]
- [[Componenti Principali del Sistema]]
- [[Tecnologie e Stack Tecnologico]]
- [[Modello di Sicurezza (Keycloak, Ruoli, Profilazione)]]

## 2. Architettura Applicativa
- [[Architettura Complessiva – Big Picture]]

## 3. ZoonEngine – Documentazione Approfondita

### 3.1 Introduzione
- [[ZoonEngine – Overview]]
- [[ZoonEngine – Concetti Fondamentali (Workflow, Domain Model, Java Runtime Engine)]]
- [[Pattern e Principi Usati]]
  - [[Architettura Esagonale]]
  - [[CQRS Light]]
  - [[Event Driven Integration]]

### 3.2 Linee guida
- [[Linee Guida di Sviluppo]]
- [[Linee Guida Mapping DTO-Domain-Entity]]
- [[Best Practice per Estendere ZoonEngine]]

### 3.3 Struttura del Progetto
- [[Package – Application Layer (`it.hndigee.zoonengine.application`)]]
- [[Package – Domain Layer (`it.hndigee.zoonengine.domain`)]]
- [[Package – Infrastructure Layer (`it.hndigee.zoonengine.infrastructure`)]]
- [[Package – Config (`it.hndigee.zoonengine.config`)]]

### 3.4 Adapter e Port
- [[Keycloak - IDM Integration]]
- [[JBPM – Workflow Engine Integration]]
- [[JBPM - Business-Central-Integration]]
- [[Janino – Runtime Java Engine]]
- [[Manuale Gestione Regole]]
- [[Eventi Applicativi – Handling e Pub/Sub interno]]
- [[MongoDB – Gestione della persistenza]]
- [[MongoDB – Gestione dei file binari]]
- [[Mongock – Gestione dei dati dati di configurazione|Mongock-–-Gestione-dei-dati-dati-di-configurazione]]

### 3.5 Error Handling
- [[Error Handling e Domain Exceptions]]

### 3.6. Data Model
- Application Data
1. [[MongoDB – Identity Management Data]]
2. [[MongoDB – Entity Management Data]]
- [[Mongock – Gestione dei dati di configurazione]]

### 3.7. Integration Test
- [[Integration Test Specification]]

### 3.8. Environment
- [[Local]]
- [[Kubernetes - Develop]]

## 4. Microservizi Legacy
- [[ZoonClient – Overview e Integrazione]]
- [[ZoonCore – Overview e Integrazione]]
- [[ZoonApi – Overview e Integrazione]]
- [[ZoonConfigurator – Overview e Integrazione]]
- [[ZoonLogManager – Overview e Integrazione]]
- [[ZoonEntity – Overview e Integrazione]]
- [[ZoonUserManager – Overview e Integrazione]]
- [[Communicator – Overview e Integrazione]]

## 5. Frontend
- [[Zoon Client UI (Angular) – Architettura e Flussi]]
- [[Admin Console (Angular) – Funzioni e Configurazioni]]

## 6. Deployment & Operation
- [[Architettura Kubernetes (AKS)]]
- [[GitOps & Pipeline]]
- [[Mappatura Repository e Struttura GitOps]]
- [[Onboarding e Gestione dei Microservizi]]
- [[Replica di un Nuovo Ambiente (cert/prod)]]
- [[Governance del Branching Model]]