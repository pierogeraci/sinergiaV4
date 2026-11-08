import { useMemo, useState, type FormEvent } from 'react';
import './_group.css';
import './entitysections.css';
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

export function EntitySections() {
  const [selected, setSelected] = useState(selectedEntityId);
  const [expandedEntity, setExpandedEntity] = useState(selectedEntityId);
  const [expandedCategory, setExpandedCategory] = useState('property');
  const [leaves, setLeaves] = useState<LeafMap>(makeLeafMap);
  const [addFor, setAddFor] = useState<string | null>(null);
  const [newName, setNewName] = useState('');
  const [editing, setEditing] = useState<EditState | null>(null);
  const [message, setMessage] = useState('');
  const initialGroup = entities.find((entity) => entity.id === selectedEntityId)?.group ?? entities[0].group;
  const [openGroups, setOpenGroups] = useState<string[]>([initialGroup]);
  const grouped = useMemo(() => {
    const groups = new Map<string, typeof entities>();
    entities.forEach((entity) => groups.set(entity.group, [...(groups.get(entity.group) ?? []), entity]));
    return [...groups.entries()];
  }, []);

  function toggleGroup(group: string) {
    setOpenGroups((current) => current.includes(group) ? current.filter((item) => item !== group) : [...current, group]);
  }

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

  const selectedRootId = selected.split(':')[0];
  const selectedRoot = entities.find((entity) => entity.id === selectedRootId);
  const selectedLeafId = selected.split(':')[2];
  const selectedLeaf = selectedLeafId
    ? Object.values(leaves).flat().find((leaf) => leaf.id === selectedLeafId)
    : undefined;
  const selectedLabel = selectedLeaf?.label ?? selectedRoot?.label ?? 'Asset Documento';
  const currentEntity = entities.find((entity) => entity.id === expandedEntity);

  if (editing) {
    return (
      <aside className="entity-sidebar-demo sections-sidebar sections-edit-screen" aria-label="Modifica elemento di esempio">
        <header className="sections-header">
          <button type="button" className="sections-edit-back" onClick={() => setEditing(null)} aria-label="Torna alle entità"><Icon name="arrow_back" size={19} /></button>
          <div className="sections-mark"><Icon name="edit" /></div>
          <div className="sections-heading"><h1>Modifica voce</h1><p>{currentEntity?.label} / {childItems.find((item) => item.id === editing.category)?.label}</p></div>
        </header>
        <form className="sections-leaf-editor" onSubmit={saveEdit}>
          <span className="sections-edit-eyebrow">VOCE SELEZIONATA</span>
          <strong>{editing.label}</strong>
          <label htmlFor="sections-leaf-name">Nome</label>
          <input id="sections-leaf-name" value={editing.label} onChange={(event) => setEditing({ ...editing, label: event.currentTarget.value })} required />
          <label htmlFor="sections-leaf-key">Chiave tecnica</label>
          <input id="sections-leaf-key" value={editing.key} onChange={(event) => setEditing({ ...editing, key: event.currentTarget.value })} required />
          <button className="sections-edit-save" type="submit"><Icon name="check" size={17} /> Salva nella preview</button>
          <button className="sections-edit-cancel" type="button" onClick={() => setEditing(null)}>Annulla</button>
          <p className="sections-edit-note">Esempio locale: la modifica non viene salvata nel sistema.</p>
        </form>
      </aside>
    );
  }

  return (
    <aside className="entity-sidebar-demo sections-sidebar" aria-label="Menu entità per area">
      <header className="sections-header">
        <div className="sections-mark"><Icon name="account_tree" /></div>
        <div className="sections-heading"><h1>Entità</h1><p>Definizioni per area</p></div>
        <span className="sections-total">{entities.length}</span>
      </header>
      <div className="sections-context">
        <span className="sections-context-label">Selezione corrente</span>
        <strong>{selectedLabel}</strong>
      </div>
      <div className="sections-note"><span className="sections-note-dot" /> Le aree sono un raggruppamento visivo</div>
      <nav className="sections-list" aria-label="Aree ed entità">
        {grouped.map(([group, items]) => {
          const isOpen = openGroups.includes(group);
          const selectedInGroup = items.some((entity) => entity.id === selectedRootId);
          return (
            <section className={`sections-group${selectedInGroup ? ' has-current' : ''}`} key={group}>
              <button type="button" className="sections-group-toggle" aria-expanded={isOpen} onClick={() => toggleGroup(group)}>
                <span className="sections-group-chevron"><Icon name={isOpen ? 'expand_more' : 'chevron_right'} size={18} /></span>
                <span className="sections-group-name">{group}</span>
                <span className="sections-count">{items.length}</span>
                {selectedInGroup && <span className="sections-current-indicator" aria-label="Contiene la selezione corrente" />}
              </button>
              {isOpen && (
                <div className="sections-entities">
                  {items.map((entity) => {
                    const isSelected = selectedRootId === entity.id && selected === entity.id;
                    const isExpanded = expandedEntity === entity.id;
                    return (
                      <div className="sections-entity-wrap" key={entity.id}>
                        <div className={`sections-entity-row${isSelected ? ' is-selected' : ''}`}>
                          <button type="button" className="sections-disclosure" aria-label={`${isExpanded ? 'Comprimi' : 'Espandi'} ${entity.label}`} aria-expanded={isExpanded}
                            onClick={() => { setExpandedEntity(isExpanded ? '' : entity.id); setExpandedCategory('property'); setSelected(entity.id); }}>
                            <Icon name={isExpanded ? 'expand_more' : 'chevron_right'} size={18} />
                          </button>
                          <button type="button" className="sections-entity-select" aria-current={isSelected ? 'page' : undefined}
                            onClick={() => { setSelected(entity.id); setExpandedEntity(entity.id); setExpandedCategory('property'); }}
                            title={`${entity.label} (${entity.key})`}>
                            <Icon name={entity.icon} size={18} />
                            <span className="sections-entity-label">{entity.label}<span className="sections-entity-key">({entity.key})</span></span>
                          </button>
                        </div>
                        {isExpanded && (
                          <div className="sections-children" aria-label={`Categorie di ${entity.label}`}>
                            {childItems.map((child) => {
                              const isOpenCategory = expandedCategory === child.id;
                              return (
                                <div className="sections-category-wrap" key={child.id}>
                                  <div className="sections-category-row">
                                    <button type="button" className={`sections-child${isOpenCategory ? ' is-selected' : ''}`} aria-expanded={isOpenCategory}
                                      onClick={() => { setExpandedCategory(isOpenCategory ? '' : child.id); setAddFor(null); }}>
                                      <Icon name={isOpenCategory ? 'expand_more' : 'chevron_right'} size={16} />
                                      <Icon name={child.icon} size={17} />
                                      <span>{child.label}</span>
                                      <span className="sections-leaf-count">{(leaves[child.id] ?? []).length}</span>
                                    </button>
                                    <button type="button" className="sections-category-add" aria-label={`Aggiungi voce a ${child.label}`} title={`Aggiungi ${child.label}`}
                                      onClick={() => { setAddFor(addFor === child.id ? null : child.id); setNewName(''); }}>
                                      <Icon name={addFor === child.id ? 'close' : 'add'} size={19} />
                                    </button>
                                  </div>
                                  {addFor === child.id && (
                                    <form className="sections-inline-add" onSubmit={addLeaf}>
                                      <label htmlFor={`sections-add-${child.id}`}>Nuova voce in {child.label}</label>
                                      <input id={`sections-add-${child.id}`} value={newName} onChange={(event) => setNewName(event.currentTarget.value)} placeholder="Nome della voce" autoFocus required />
                                      <button type="submit">Aggiungi alla preview</button><button type="button" onClick={() => setAddFor(null)}>Annulla</button>
                                    </form>
                                  )}
                                  {isOpenCategory && (
                                    <div className="sections-category-leaves" role="group" aria-label={`${child.label} di ${entity.label}`}>
                                      {(leaves[child.id] ?? []).map((leaf) => (
                                        <button type="button" key={leaf.id} className="sections-leaf-row"
                                          aria-label={`Modifica ${leaf.label}`} aria-current={selected === `${entity.id}:${child.id}:${leaf.id}` ? 'page' : undefined}
                                          onClick={() => setEditing({ ...leaf, category: child.id })}>
                                          <Icon name="description" size={15} />
                                          <span>{leaf.label}</span><code>{leaf.key}</code><Icon name="edit" size={14} />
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
              )}
            </section>
          );
        })}
      </nav>
      <footer className="sections-footer">
        <span aria-live="polite">{message || 'Dati di esempio · non salvati'}</span>
        <span className="sections-footer-key"><Icon name="keyboard_arrow_down" size={16} /> navigazione locale</span>
      </footer>
    </aside>
  );
}
