import { useMemo, useState, type FormEvent } from 'react';
import './_group.css';
import './entitysearch.css';
import { entities, selectedEntityId, childItems } from './_shared/data';
import { Icon } from './_shared/Icon';

type Leaf = { id: string; label: string; key: string };
type LeafMap = Record<string, Leaf[]>;
type EditState = Leaf & { category: string };

const sampleLeaves: LeafMap = {
  property: [
    { id: 'title', label: 'Titolo', key: 'title' },
    { id: 'code', label: 'Codice', key: 'code' },
    { id: 'description', label: 'Descrizione', key: 'description' },
    { id: 'created-at', label: 'Data di creazione', key: 'createdAt' },
    { id: 'version', label: 'Versione', key: 'version' },
  ],
  content: [
    { id: 'source-file', label: 'Documento originale', key: 'sourceFile' },
    { id: 'preview', label: 'Anteprima', key: 'preview' },
    { id: 'attachment', label: 'Allegato', key: 'attachment' },
  ],
  permission: [
    { id: 'administrator', label: 'Amministratore', key: 'administrator' },
    { id: 'editor', label: 'Gestore documenti', key: 'documentEditor' },
    { id: 'reader', label: 'Consultazione', key: 'documentReader' },
  ],
  action: [
    { id: 'create', label: 'Crea documento', key: 'createDocument' },
    { id: 'archive', label: 'Archivia', key: 'archiveDocument' },
    { id: 'send', label: 'Invia in approvazione', key: 'sendForApproval' },
  ],
  job: [
    { id: 'metadata-check', label: 'Verifica metadati', key: 'metadataCheck' },
    { id: 'index-refresh', label: 'Aggiorna indice', key: 'refreshIndex' },
  ],
  policy: [
    { id: 'retention', label: 'Conservazione documentale', key: 'retentionPolicy' },
    { id: 'access', label: 'Accesso riservato', key: 'restrictedAccess' },
  ],
  workflow: [
    { id: 'publication', label: 'Pubblicazione', key: 'publicationWorkflow' },
    { id: 'review', label: 'Revisione documento', key: 'documentReview' },
  ],
  layout: [
    { id: 'detail-view', label: 'Scheda di dettaglio', key: 'detailView' },
    { id: 'list-view', label: 'Elenco documenti', key: 'documentList' },
  ],
};

function makeLeafMap(): LeafMap {
  return Object.fromEntries(Object.entries(sampleLeaves).map(([key, rows]) => [key, [...rows]]));
}

export function EntitySearch() {
  const [query, setQuery] = useState('');
  const [expandedEntity, setExpandedEntity] = useState<string>(selectedEntityId);
  const [expandedCategory, setExpandedCategory] = useState<string>('property');
  const [selected, setSelected] = useState<string>(selectedEntityId);
  const [leaves, setLeaves] = useState<LeafMap>(makeLeafMap);
  const [addFor, setAddFor] = useState<string | null>(null);
  const [newName, setNewName] = useState('');
  const [editing, setEditing] = useState<EditState | null>(null);
  const [message, setMessage] = useState('');
  const normalizedQuery = query.trim().toLocaleLowerCase('it');

  const matches = useMemo(() => entities.filter((entity) => (
    !normalizedQuery
    || entity.label.toLocaleLowerCase('it').includes(normalizedQuery)
    || entity.key.toLocaleLowerCase('it').includes(normalizedQuery)
  )), [normalizedQuery]);

  function addLeaf(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const label = newName.trim();
    if (!addFor || !label) return;
    const id = `${addFor}-${leaves[addFor].length + 1}`;
    const key = label.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '');
    setLeaves((current) => ({
      ...current,
      [addFor]: [...current[addFor], { id, label, key: key || id }],
    }));
    setNewName('');
    setAddFor(null);
    setMessage('Voce aggiunta solo a questa anteprima.');
  }

  function saveEdit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!editing) return;
    setLeaves((current) => ({
      ...current,
      [editing.category]: current[editing.category].map((leaf) =>
        leaf.id === editing.id ? { ...leaf, label: editing.label.trim(), key: editing.key.trim() } : leaf),
    }));
    setSelected(`${expandedEntity}:${editing.category}:${editing.id}`);
    setEditing(null);
    setMessage('Modifica applicata solo a questa anteprima.');
  }

  const currentEntity = entities.find((entity) => entity.id === expandedEntity);

  if (editing) {
    return (
      <aside className="entity-sidebar-demo entity-search-sidebar search-edit-screen" aria-label="Modifica elemento di esempio">
        <header className="entity-search-heading">
          <button type="button" className="search-edit-back" onClick={() => setEditing(null)} aria-label="Torna alle entità"><Icon name="arrow_back" size={19} /></button>
          <div className="entity-search-heading-mark"><Icon name="edit" /></div>
          <div><h1>Modifica voce</h1><p>{currentEntity?.label} / {childItems.find((item) => item.id === editing.category)?.label}</p></div>
        </header>
        <form className="search-leaf-editor" onSubmit={saveEdit}>
          <span className="search-edit-eyebrow">VOCE SELEZIONATA</span>
          <strong>{editing.label}</strong>
          <label htmlFor="search-leaf-name">Nome</label>
          <input id="search-leaf-name" value={editing.label} onChange={(event) => setEditing({ ...editing, label: event.currentTarget.value })} required />
          <label htmlFor="search-leaf-key">Chiave tecnica</label>
          <input id="search-leaf-key" value={editing.key} onChange={(event) => setEditing({ ...editing, key: event.currentTarget.value })} required />
          <button className="search-edit-save" type="submit"><Icon name="check" size={17} /> Salva nella preview</button>
          <button className="search-edit-cancel" type="button" onClick={() => setEditing(null)}>Annulla</button>
          <p className="search-edit-note">Esempio locale: la modifica non viene salvata nel sistema.</p>
        </form>
      </aside>
    );
  }

  return (
    <aside className="entity-sidebar-demo entity-search-sidebar" aria-label="Ricerca e menu entità">
      <header className="entity-search-heading">
        <div className="entity-search-heading-mark"><Icon name="account_tree" /></div>
        <div><h1>Entità</h1><p>Ricerca in primo piano</p></div>
      </header>
      <section className="entity-search-tools" aria-label="Cerca entità">
        <label className="entity-search-label" htmlFor="entity-search-input">Trova una definizione</label>
        <div className="entity-search-field">
          <Icon name="search" size={19} />
          <input id="entity-search-input" type="search" value={query} onChange={(event) => setQuery(event.currentTarget.value)}
            placeholder="Etichetta o chiave tecnica" autoComplete="off" aria-controls="entity-search-results" />
          {query && <button type="button" className="entity-search-clear" onClick={() => setQuery('')} aria-label="Cancella ricerca"><Icon name="close" size={18} /></button>}
        </div>
        <div className="entity-search-meta" aria-live="polite">
          <span>{normalizedQuery ? <><strong>{matches.length}</strong> risultati</> : 'Tutte le definizioni'}</span>
          <span>Etichetta · chiave</span>
        </div>
      </section>
      <nav className="entity-search-list" id="entity-search-results" aria-label="Definizioni entità">
        <div className="entity-search-list-label"><span>{normalizedQuery ? 'Risultati ricerca' : 'Elenco entità'}</span><span>{matches.length}</span></div>
        {matches.length === 0 ? (
          <div className="entity-search-empty" role="status"><Icon name="manage_search" /><strong>Nessuna entità trovata</strong><span>Prova con un’altra etichetta o chiave tecnica.</span></div>
        ) : matches.map((entity) => {
          const isExpanded = expandedEntity === entity.id;
          const isSelected = selected === entity.id;
          return (
            <div className="entity-search-result" key={entity.id}>
              <button type="button" className={`entity-search-row${isSelected ? ' is-selected' : ''}`} aria-current={isSelected ? 'page' : undefined}
                aria-expanded={isExpanded} onClick={() => { setSelected(entity.id); setExpandedEntity(isExpanded ? '' : entity.id); setExpandedCategory('property'); }}>
                <span className="entity-search-toggle" aria-hidden="true"><Icon name={isExpanded ? 'expand_more' : 'chevron_right'} size={19} /></span>
                <span className="entity-search-kind"><Icon name={entity.icon} size={17} /></span>
                <span className="entity-search-title" title={`${entity.label} (${entity.key})`}>{entity.label} <em>({entity.key})</em></span>
                {entity.system && <span className="entity-search-system">Sistema</span>}
              </button>
              {isExpanded && (
                <div className="entity-search-children" aria-label={`Voci di ${entity.label}`}>
                  {childItems.map((child) => {
                    const categoryOpen = expandedCategory === child.id;
                    return (
                      <div className="search-category-branch" key={child.id}>
                        <div className="search-category-row">
                          <button type="button" className={`entity-search-child${categoryOpen ? ' is-selected' : ''}`} aria-expanded={categoryOpen}
                            onClick={() => { setExpandedCategory(categoryOpen ? '' : child.id); setAddFor(null); }}>
                            <Icon name={categoryOpen ? 'expand_more' : 'chevron_right'} size={16} />
                            <Icon name={child.icon} size={17} />
                            <span>{child.label}</span>
                            <span className="search-child-count">{(leaves[child.id] ?? []).length}</span>
                          </button>
                          <button type="button" className="search-category-add" aria-label={`Aggiungi voce a ${child.label}`} title={`Aggiungi ${child.label}`}
                            onClick={() => { setAddFor(addFor === child.id ? null : child.id); setNewName(''); }}>
                            <Icon name={addFor === child.id ? 'close' : 'add'} size={19} />
                          </button>
                        </div>
                        {addFor === child.id && (
                          <form className="search-inline-add" onSubmit={addLeaf}>
                            <label htmlFor={`search-add-${child.id}`}>Nuova voce in {child.label}</label>
                            <input id={`search-add-${child.id}`} value={newName} onChange={(event) => setNewName(event.currentTarget.value)} placeholder="Nome della voce" autoFocus required />
                            <button type="submit">Aggiungi alla preview</button><button type="button" onClick={() => setAddFor(null)}>Annulla</button>
                          </form>
                        )}
                        {categoryOpen && (
                          <div className="search-category-leaves" role="group" aria-label={`${child.label} di ${entity.label}`}>
                            {(leaves[child.id] ?? []).map((leaf) => (
                              <button type="button" key={leaf.id} className="search-leaf-row" aria-label={`Modifica ${leaf.label}`}
                                aria-current={selected === `${entity.id}:${child.id}:${leaf.id}` ? 'page' : undefined}
                                onClick={() => setEditing({ ...leaf, category: child.id })}>
                                <span>{leaf.label}</span><code>{leaf.key}</code><Icon name="edit" size={15} />
                              </button>
                            ))}
                          </div>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          );
        })}
      </nav>
      <footer className="search-footer">
        <span className="search-footer-dot" /><span aria-live="polite">{message || 'Dati di esempio · non salvati'}</span><span className="search-footer-brand">SINERGIA</span>
      </footer>
    </aside>
  );
}
