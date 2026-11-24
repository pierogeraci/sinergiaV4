# Metadati: entità documento e servizio di conservazione (pushDocument)

## 1. Proprietà dell'entità `document` (33, tutte testo)

| # | Proprietà |
|---|---|
| 1 | `nome_file` |
| 2 | `tipo_documento` |
| 3 | `origine` |
| 4 | `firmato` |
| 5 | `procedura` |
| 6 | `nome_processo` |
| 7 | `intestatario_codice_fiscale` |
| 8 | `intestatario_nome` |
| 9 | `intestatario_cognome` |
| 10 | `intestatario_email` |
| 11 | `intestatario_indirizzo` |
| 12 | `intestatario_citta` |
| 13 | `id_pratica` |
| 14 | `protocollo_tipo` |
| 15 | `protocollo_oggetto` |
| 16 | `protocollo_nome_file` |
| 17 | `protocollo_corrispondente_tipo` |
| 18 | `protocollo_corrispondente_nome` |
| 19 | `protocollo_corrispondente_cognome` |
| 20 | `protocollo_corrispondente_email` |
| 21 | `id_documento` |
| 22 | `urn_documento` |
| 23 | `mime_type` |
| 24 | `dimensione_byte` |
| 25 | `hash` |
| 26 | `hash_algoritmo` |
| 27 | `data_acquisizione` |
| 28 | `codice_processo` |
| 29 | `id_istanza_processo` |
| 30 | `intestatario_id` |
| 31 | `autore_ruolo` |
| 32 | `protocollo_data_documento` |
| 33 | `protocollo_timbro` |

Campi di sistema sempre presenti sul documento: titolo, data/utente di creazione e modifica, allegati (`AssetDocument`).

## 2. Campi busta del JSON `data` dell'esempio

| Campo | Valore d'esempio |
|---|---|
| `creationDate` | `23/11/2026 06:24:19` |
| `documentGroup` | `Document` |
| `specificaContratto` | `TRT_MIT_001_001` |
| `codiceProduttore` | `TRT_MIT` |
| `documentFiles[].documentId` | `031b7487-…` |
| `documentFiles[].fileExtension` | `pdf` |
| `documentFiles[].contentType` | `application/pdf` |
| `documentFiles[].fileName` | `nomefileEsempio.pdf` |
| `documentFiles[].hash` | `4edbc666… (SHA-256 esadecimale)` |
| `documentFiles[].specificaContratto` | `TRT_MIT_001_001` |

## 3. Chiavi `listaMetadati` dell'esempio (38)

| # | Chiave | Valore d'esempio |
|---|---|---|
| 1 | `Document.IdDoc.ImprontaCrittograficaDelDocumento.Impronta` | `NGVkYmM2NjY0YjkyYWQ5OTZhOTFlZmU2N2VkMWQ3OWFkMGQxMWUzYzVmYjc2OWVkNDN…` |
| 2 | `Document.IdDoc.ImprontaCrittograficaDelDocumento.Algoritmo` | `SHA-256` |
| 3 | `Document.IdDoc.Identificativo` | `031b7487-f6ba-412b-88a9-f89e35cf4b59` |
| 4 | `Document.ModalitaDiFormazione` | `c` |
| 5 | `Document.TipologiaDocumentale` | `Autorizzazione permesso L. 53` |
| 6 | `Document.DatiDiRegistrazione.TipologiaDiFlusso` | `I` |
| 7 | `Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.TipoRegistro` | `Repertorio_Registro` |
| 8 | `Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.DataRegistrazioneDocumento` | `23/11/2026` |
| 9 | `Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.NumeroRegistrazioneDocumento` | `031b7487-f6ba-412b-88a9-f89e35cf4b59` |
| 10 | `Document.DatiDiRegistrazione.TipoRegistro.Repertorio_Registro.CodiceRegistro` | `m_svec` |
| 11 | `Document.Soggetti.Ruolo.Assegnatario.TipoRuolo` | `Assegnatario` |
| 12 | `Document.Soggetti.Ruolo.Assegnatario.AS.Cognome` | `Verdi` |
| 13 | `Document.Soggetti.Ruolo.Assegnatario.AS.Nome` | `Giorgio` |
| 14 | `Document.Soggetti.Ruolo.Assegnatario.AS.CodiceFiscale` | `VRDGRG61A01H501N` |
| 15 | `Document.Soggetti.Ruolo.Assegnatario.AS.DenominazioneOrganizzazione` | `MIMIT` |
| 16 | `Document.Soggetti.Ruolo.Assegnatario.AS.DenominazioneUfficio` | `N.D.` |
| 17 | `Document.Soggetti.Ruolo.Assegnatario.AS.IndirizziDigitaliDiRiferimento` | `giorgio.verdi@locale.test` |
| 18 | `Document.Soggetti.Ruolo.SoggettoCheEffettuaLaRegistrazione.TipoRuolo` | `Soggetto Che Effettua La Registrazione` |
| 19 | `Document.Soggetti.Ruolo.SoggettoCheEffettuaLaRegistrazione.PG.DenominazioneOrganizzazione` | `MIMIT` |
| 20 | `Document.ChiaveDescrittiva.Oggetto` | `Permessi per grave infermità (L. 53/2000) - Autorizzazione permesso…` |
| 21 | `Document.Allegati.NumeroAllegati` | `0` |
| 22 | `Document.Classificazione.IndiceDiClassificazione` | `N.D.` |
| 23 | `Document.Classificazione.Descrizione` | `N.D.` |
| 24 | `Document.Riservato` | `false` |
| 25 | `Document.IdentificativoDelFormato.Formato` | `pdf` |
| 26 | `Document.IdentificativoDelFormato.ProdottoSoftware.NomeProdotto` | `Sinergi@` |
| 27 | `Document.IdentificativoDelFormato.ProdottoSoftware.VersioneProdotto` | `1` |
| 28 | `Document.IdentificativoDelFormato.ProdottoSoftware.Produttore` | `CSA` |
| 29 | `Document.Verifica.FirmatoDigitalmente` | `false` |
| 30 | `Document.Verifica.SigillatoElettronicamente` | `false` |
| 31 | `Document.Verifica.MarcaturaTemporale` | `false` |
| 32 | `Document.Verifica.ConformitaCopieImmagineSuSupportoInformatico` | `false` |
| 33 | `Document.Agg.TipoAgg.TipoAggregazione` | `Fascicolo` |
| 34 | `Document.Agg.TipoAgg.IdAggregazione` | `7f20c5da-79f2-40d6-a21f-3ec59a4bc288` |
| 35 | `Document.NomeDelDocumento` | `autorizzazione_Giorgio_Verdi.pdf` |
| 36 | `Document.VersioneDelDocumento` | `1.0` |
| 37 | `Document.Procedura` | `Gestione del personale MIMIT` |
| 38 | `Document.Processo` | `Permessi per grave infermità (L. 53/2000)` |

## 4. Corrispondenza attualmente usata dalla regola (modificabile)

| Proprietà documento | Chiave del servizio |
|---|---|
| `id_documento` | `Document.IdDoc.Identificativo` |
| `tipo_documento` | `Document.TipologiaDocumentale` |
| `nome_file` | `Document.NomeDelDocumento` |
| `protocollo_tipo` | `Document.DatiDiRegistrazione.TipologiaDiFlusso` |
| `protocollo_data_documento` | `…Repertorio_Registro.DataRegistrazioneDocumento` |
| `protocollo_timbro` | `…Repertorio_Registro.NumeroRegistrazioneDocumento` |
| `protocollo_oggetto` | `Document.ChiaveDescrittiva.Oggetto` |
| `intestatario_cognome` | `Document.Soggetti.Ruolo.Assegnatario.AS.Cognome` |
| `intestatario_nome` | `…Assegnatario.AS.Nome` |
| `intestatario_codice_fiscale` | `…Assegnatario.AS.CodiceFiscale` |
| `intestatario_email` | `…Assegnatario.AS.IndirizziDigitaliDiRiferimento` |
| `firmato` | `Document.Verifica.FirmatoDigitalmente` |
| `id_pratica` | `Document.Agg.TipoAgg.IdAggregazione` |
| `procedura` | `Document.Procedura` |
| `nome_processo` | `Document.Processo` |
