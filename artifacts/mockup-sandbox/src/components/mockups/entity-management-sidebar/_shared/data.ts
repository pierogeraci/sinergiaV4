export type EntityChild = {
  id: string;
  label: string;
  icon: string;
};

export type EntityItem = {
  id: string;
  label: string;
  key: string;
  icon: string;
  group: string;
  system?: boolean;
  children?: EntityChild[];
};

export const childItems: EntityChild[] = [
  { id: 'property', label: 'Property', icon: 'spa' },
  { id: 'content', label: 'Contenuti', icon: 'inbox' },
  { id: 'permission', label: 'Permessi', icon: 'lock_open' },
  { id: 'action', label: 'Azioni', icon: 'fact_check' },
  { id: 'job', label: 'Job', icon: 'build' },
  { id: 'policy', label: 'Policy', icon: 'offline_pin' },
  { id: 'workflow', label: 'Workflow', icon: 'mediation' },
  { id: 'layout', label: 'Layout', icon: 'dashboard' },
];

// Root names and technical keys follow the real Gestione Entità menu.
export const entities: EntityItem[] = [
  { id: 'asset', label: 'Asset Documento', key: 'AssetDocument', icon: 'space_dashboard', group: 'Documenti', children: childItems },
  { id: 'official', label: 'Documento Ufficiale', key: 'document', icon: 'space_dashboard', group: 'Documenti', children: childItems },
  { id: 'preparation', label: 'Documento di Predisposizione', key: 'preDocument', icon: 'space_dashboard', group: 'Documenti', children: childItems },
  { id: 'classification', label: 'Titolario', key: 'titolario', icon: 'space_dashboard', group: 'Documenti', children: childItems },
  { id: 'dossier', label: 'Fascicolo', key: 'fascicolo', icon: 'space_dashboard', group: 'Documenti', children: childItems },
  { id: 'document', label: 'Documento', key: 'document', icon: 'space_dashboard', group: 'Documenti', children: childItems },
  { id: 'analysis', label: 'Analisi Precontrattuale', key: 'analysis', icon: 'space_dashboard', group: 'Documenti', children: childItems },
  { id: 'subject', label: 'Soggetto Anagrafico', key: 'subject', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'archive', label: 'Archivio', key: 'archivio', icon: 'space_dashboard', group: 'Protocollo', children: childItems },
  { id: 'protocol', label: 'Protocollo', key: 'protocol', icon: 'space_dashboard', group: 'Protocollo', children: childItems },
  { id: 'person', label: 'Persona Fisica (PF)', key: 'person', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'company', label: 'Persona Giuridica (PG)', key: 'company', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'pa', label: 'PA Italiana (PAI)', key: 'pa', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'foreign-pa', label: 'PA Estera (PAE)', key: 'foreignPa', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'registry-folder', label: 'Cartella Anagrafica', key: 'registryFolder', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'registry', label: 'Anagrafica', key: 'registry', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'incoming', label: 'Protocollo Ingresso', key: 'incomingProtocol', icon: 'space_dashboard', group: 'Protocollo', children: childItems },
  { id: 'outgoing', label: 'Protocollo Uscita', key: 'outgoingProtocol', icon: 'space_dashboard', group: 'Protocollo', children: childItems },
  { id: 'internal', label: 'Protocollo Interno', key: 'internalProtocol', icon: 'space_dashboard', group: 'Protocollo', children: childItems },
  { id: 'office', label: 'Ufficio', key: 'office', icon: 'space_dashboard', group: 'Organizzazione', children: childItems },
  { id: 'contact', label: 'Recapito', key: 'contactDetail', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'email', label: 'Email', key: 'email', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'pec', label: 'PEC', key: 'pec', icon: 'space_dashboard', group: 'Anagrafiche', children: childItems },
  { id: 'ranking', label: 'Graduatoria', key: 'ranking', icon: 'space_dashboard', group: 'Procedimenti', children: childItems },
  { id: 'reporting', label: 'Rendicontazione', key: 'reporting', icon: 'space_dashboard', group: 'Procedimenti', children: childItems },
  { id: 'notice', label: 'Avviso', key: 'notice', icon: 'space_dashboard', group: 'Procedimenti', children: childItems },
  { id: 'application', label: 'Candidatura', key: 'application', icon: 'space_dashboard', group: 'Procedimenti', children: childItems },
  { id: 'invoice', label: 'Fattura Passiva', key: 'supplierInvoice', icon: 'space_dashboard', group: 'Procedimenti', children: childItems },
  { id: 'project', label: 'Progetto', key: 'project', icon: 'space_dashboard', group: 'Procedimenti', children: childItems },
  { id: 'protocol-folder', label: 'Cartella di protocollo', key: 'protocolFolder', icon: 'space_dashboard', group: 'Protocollo', children: childItems },
  { id: 'test-project-a', label: 'TEST EX PROGETTO A', key: 'testProjectA', icon: 'space_dashboard', group: 'Altre entità', children: childItems },
  { id: 'test-project-b', label: 'TEST EX PROGETTO B', key: 'testProjectB', icon: 'space_dashboard', group: 'Altre entità', children: childItems },
];

export const selectedEntityId = 'asset';
