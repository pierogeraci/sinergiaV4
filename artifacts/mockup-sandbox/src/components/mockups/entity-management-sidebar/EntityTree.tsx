import { useMemo, useState, type FormEvent } from 'react';
import './_group.css';
import './entitytree.css';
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

export function EntityTree() {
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

  if (editing) {
    return (
      <aside className="entity-sidebar-demo entity-tree-compact tree-edit-screen" aria-label="Modifica elemento di esempio">
        <header className="tree-compact-header">
          <button className="tree-edit-back" type="button" onClick={() => setEditing(null)} aria-label="Torna alle entità">
            <Icon name="arrow_back" size={19} />
          </button>
          <div className="tree-compact-mark"><Icon name="edit" /></div>
          <div className="tree-compact-heading">
            <h1>Modifica voce</h1>
            <p>{entities.find((entity) => entity.id === expandedEntity)?.label} / {childItems.find((item) => item.id === editing.category)?.label}</p>
          </div>
        </header>
        <form className="tree-leaf-editor" onSubmit={saveEdit}>
          <span className="tree-edit-eyebrow">VOCE SELEZIONATA</span>
          <strong>{editing.label}</strong>
          <label htmlFor="tree-leaf-name">Nome</label>
          <input id="tree-leaf-name" value={editing.label} onChange={(event) => setEditing({ ...editing, label: event.currentTarget.value })} required />
          <label htmlFor="tree-leaf-key">Chiave tecnica</label>
          <input id="tree-leaf-key" value={editing.key} onChange={(event) => setEditing({ ...editing, key: event.currentTarget.value })} required />
          <button className="tree-edit-save" type="submit"><Icon name="check" size={17} /> Salva nella preview</button>
          <button className="tree-edit-cancel" type="button" onClick={() => setEditing(null)}>Annulla</button>
          <p className="tree-edit-note">Esempio locale: la modifica non viene salvata nel sistema.</p>
        </form>
      </aside>
    );
  }

  return (
    <aside className="entity-sidebar-demo entity-tree-compact" aria-label="Gestione entità">
      <header className="tree-compact-header">
        <div className="tree-compact-mark"><Icon name="account_tree" /></div>
        <div className="tree-compact-heading">
          <h1>Entità</h1>
          <p>Vista ad albero</p>
        </div>
        <span className="tree-compact-count" aria-label={`${entities.length} entità`}>{String(entities.length).padStart(2, '0')}</span>
      </header>
      <section className="tree-search-tools" aria-label="Cerca entità">
        <label className="tree-search-label" htmlFor="tree-search-input">Trova una definizione</label>
        <div className="tree-search-field">
          <Icon name="search" size={19} />
          <input
            id="tree-search-input"
            type="search"
            value={query}
            onChange={(event) => setQuery(event.currentTarget.value)}
            placeholder="Etichetta o chiave tecnica"
            autoComplete="off"
            aria-controls="tree-definition-results"
          />
          {query && (
            <button type="button" className="tree-search-clear" onClick={() => setQuery('')} aria-label="Cancella ricerca">
              <Icon name="close" size={18} />
            </button>
          )}
        </div>
        <div className="tree-search-meta" aria-live="polite">
          <span>{normalizedQuery ? <><strong>{matches.length}</strong> risultati</> : 'Tutte le definizioni'}</span>
          <span>Etichetta · chiave</span>
        </div>
      </section>
      <div className="tree-compact-caption">
        <span>{normalizedQuery ? 'RISULTATI RICERCA' : 'DEFINIZIONI'}</span>
        <span className="tree-compact-caption-line" />
        <span className="tree-compact-caption-count">{matches.length}</span>
      </div>
      <nav className="tree-compact-list" id="tree-definition-results" aria-label="Albero delle entità">
        <div role="tree" aria-label="Entità e categorie">
          {matches.length === 0 ? (
            <div className="tree-empty-state" role="status">
              <Icon name="manage_search" size={22} />
              <strong>Nessuna definizione trovata</strong>
              <span>Prova con un’altra etichetta o chiave tecnica.</span>
            </div>
          ) : matches.map((entity) => {
            const index = entities.findIndex((item) => item.id === entity.id);
            const isExpanded = expandedEntity === entity.id;
            const isSelected = selected === entity.id;
            return (
              <div className="tree-compact-branch" role="treeitem" aria-expanded={isExpanded} key={entity.id}>
                <div className={`tree-compact-row${isSelected ? ' is-selected' : ''}${isExpanded ? ' is-expanded' : ''}`}>
                  <button className="tree-compact-toggle" type="button" aria-label={`${isExpanded ? 'Comprimi' : 'Espandi'} ${entity.label}`} aria-expanded={isExpanded}
                    onClick={() => { setExpandedEntity(isExpanded ? '' : entity.id); setExpandedCategory('property'); setSelected(entity.id); }}>
                    <Icon name={isExpanded ? 'expand_more' : 'chevron_right'} size={19} />
                  </button>
                  <button className="tree-compact-entity" type="button" aria-current={isSelected ? 'page' : undefined}
                    onClick={() => setSelected(entity.id)} title={`${entity.label} (${entity.key})`}>
                    <span className={`tree-compact-entity-icon${entity.system ? ' is-system' : ''}`}><Icon name={entity.icon} size={17} /></span>
                    <span className="tree-compact-entity-copy"><span className="tree-compact-label">{entity.label}</span><span className="tree-compact-key">({entity.key})</span></span>
                    <span className="tree-compact-index" aria-hidden="true">{String(index + 1).padStart(2, '0')}</span>
                  </button>
                </div>
                {isExpanded && (
                  <div className="tree-compact-children" role="group" aria-label={`Categorie di ${entity.label}`}>
                    {childItems.map((child, childIndex) => {
                      const isOpen = expandedCategory === child.id;
                      return (
                        <div className="tree-category-branch" key={child.id}>
                          <div className="tree-category-row">
                            <button className={`tree-compact-child${isOpen ? ' is-selected' : ''}`} type="button"
                              aria-expanded={isOpen} onClick={() => { setExpandedCategory(isOpen ? '' : child.id); setAddFor(null); }}>
                              <span className="tree-compact-child-rail" aria-hidden="true" />
                              <Icon name={isOpen ? 'expand_more' : 'chevron_right'} size={16} />
                              <span className="tree-compact-child-icon"><Icon name={child.icon} size={16} /></span>
                              <span className="tree-compact-child-label">{child.label}</span>
                              <span className="tree-compact-child-order" aria-hidden="true">{String(childIndex + 1).padStart(2, '0')}</span>
                            </button>
                            <button className="tree-category-add" type="button" aria-label={`Aggiungi voce a ${child.label}`}
                              title={`Aggiungi ${child.label}`} onClick={() => { setAddFor(addFor === child.id ? null : child.id); setNewName(''); }}>
                              <Icon name={addFor === child.id ? 'close' : 'add'} size={19} />
                            </button>
                          </div>
                          {addFor === child.id && (
                            <form className="tree-inline-add" onSubmit={addLeaf}>
                              <label htmlFor={`tree-add-${child.id}`}>Nuova voce in {child.label}</label>
                              <input id={`tree-add-${child.id}`} value={newName} onChange={(event) => setNewName(event.currentTarget.value)} placeholder="Nome della voce" autoFocus required />
                              <div><button type="submit">Aggiungi alla preview</button><button type="button" onClick={() => setAddFor(null)}>Annulla</button></div>
                            </form>
                          )}
                          {isOpen && (
                            <div className="tree-category-leaves" role="group" aria-label={`${child.label} di ${entity.label}`}>
                              {(leaves[child.id] ?? []).map((leaf) => (
                                <button className={`tree-leaf-row${selected === `${entity.id}:${child.id}:${leaf.id}` ? ' is-selected' : ''}`} type="button" key={leaf.id}
                                  aria-label={`Modifica ${leaf.label}`} onClick={() => setEditing({ ...leaf, category: child.id })}>
                                  <span className="tree-leaf-dot" aria-hidden="true" />
                                  <span className="tree-leaf-copy"><span>{leaf.label}</span><code>{leaf.key}</code></span>
                                  <Icon name="edit" size={15} />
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
        </div>
      </nav>
      <footer className="tree-compact-footer">
        <span className="tree-compact-status-dot" />
        <span aria-live="polite">{message || 'Esempio locale · non salvato'}</span>
        <span className="tree-compact-footer-code">SINERGIA</span>
      </footer>
    </aside>
  );
}
