export type Col = {key: string; label: string; w?: number; chip?: boolean};
export type Entity = {id: string; label: string; icon: string; cols: Col[]; rows: Record<string, string>[]};
export const entities: Entity[] = [
  {id: 'pa', label: 'PA Italiana', icon: 'account_balance', cols: [
    {key: 'ipa', label: 'Codice IPA'}, {key: 'den', label: 'Denominazione'}, {key: 'pec', label: 'PEC istituzionale'},
    {key: 'cat', label: 'Categoria', chip: true}, {key: 'stato', label: 'Stato', chip: true}],
   rows: [
    {t: 'Comune di Bologna', ipa: 'c_a944', den: 'Comune di Bologna', pec: 'comune.bologna@pec.it', cat: 'Comuni', stato: 'Attivo', m: '08/10/26'},
    {t: 'INPS', ipa: 'inps', den: 'Istituto Nazionale Previdenza Sociale', pec: 'direzione@postacert.inps.gov.it', cat: 'Enti previdenziali', stato: 'Attivo', m: '09/10/26'},
    {t: 'Regione Lazio', ipa: 'r_lazio', den: 'Regione Lazio', pec: 'protocollo@pec.regione.lazio.it', cat: 'Regioni', stato: 'In verifica', m: '09/10/26'}]},
  {id: 'pf', label: 'Persona Fisica', icon: 'person', cols: [
    {key: 'cog', label: 'Cognome'}, {key: 'nom', label: 'Nome'}, {key: 'cf', label: 'Codice fiscale'},
    {key: 'nasc', label: 'Data di nascita'}, {key: 'stato', label: 'Stato', chip: true}],
   rows: [
    {t: 'Rossi Mario', cog: 'Rossi', nom: 'Mario', cf: 'RSSMRA80A01H501Z', nasc: '01/01/1980', stato: 'Attivo', m: '09/10/26'},
    {t: 'Bianchi Laura', cog: 'Bianchi', nom: 'Laura', cf: 'BNCLRA85M41F205X', nasc: '01/08/1985', stato: 'Attivo', m: '07/10/26'},
    {t: 'Verdi Paolo', cog: 'Verdi', nom: 'Paolo', cf: 'VRDPLA72C15L219K', nasc: '15/03/1972', stato: 'Sospeso', m: '05/10/26'},
    {t: 'Neri Giulia', cog: 'Neri', nom: 'Giulia', cf: 'NRIGLI90D55A662P', nasc: '15/04/1990', stato: 'Attivo', m: '02/10/26'}]},
  {id: 'pg', label: 'Persona Giuridica', icon: 'business', cols: [
    {key: 'rs', label: 'Ragione sociale'}, {key: 'piva', label: 'Partita IVA'}, {key: 'forma', label: 'Forma giuridica', chip: true},
    {key: 'sede', label: 'Sede legale'}, {key: 'stato', label: 'Stato', chip: true}],
   rows: [
    {t: 'Alfa Servizi S.r.l.', rs: 'Alfa Servizi S.r.l.', piva: '01234567890', forma: 'S.r.l.', sede: 'Milano', stato: 'Attivo', m: '09/10/26'},
    {t: 'Beta Consulting S.p.A.', rs: 'Beta Consulting S.p.A.', piva: '09876543210', forma: 'S.p.A.', sede: 'Roma', stato: 'Attivo', m: '08/10/26'}]},
  {id: 'pae', label: 'PA Estera', icon: 'public', cols: [
    {key: 'nome', label: 'Denominazione'}, {key: 'paese', label: 'Paese'}, {key: 'rif', label: 'Referente'}, {key: 'stato', label: 'Stato', chip: true}],
   rows: [{t: 'Ministère de la Justice', nome: 'Ministère de la Justice', paese: 'Francia', rif: 'A. Dupont', stato: 'Attivo', m: '06/10/26'}]},
  {id: 'fol', label: 'Cartella Anagrafica', icon: 'folder', cols: [
    {key: 'n', label: 'Elementi contenuti'}, {key: 'own', label: 'Responsabile'}],
   rows: [
    {t: 'PA Italiane (PAI)', n: '3', own: 'Amministratore', m: '08/10/26'}, {t: 'PA Estere (PAE)', n: '1', own: 'Amministratore', m: '09/10/26'},
    {t: 'Persone Fisiche (PF)', n: '4', own: 'Back Office', m: '09/10/26'}, {t: 'Persone Giuridiche (PG)', n: '2', own: 'Back Office', m: '09/10/26'}]},
];
export const total = entities.reduce((n, e) => n + e.rows.length, 0);
