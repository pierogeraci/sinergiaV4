import { useMemo, useState } from 'react';
import './_group.css';
import './entitysearch.css';
import { entities, selectedEntityId, childItems } from './_shared/data';
import { Icon } from './_shared/Icon';

export function EntitySearch() {
  const [query, setQuery] = useState('');
  const [expanded, setExpanded] = useState<string>(selectedEntityId);
  const [selected, setSelected] = useState<string>(selectedEntityId);
  const normalizedQuery = query.trim().toLocaleLowerCase('it');

  const matches = useMemo(() => entities.filter((entity) => (
    !normalizedQuery
    || entity.label.toLocaleLowerCase('it').includes(normalizedQuery)
    || entity.key.toLocaleLowerCase('it').includes(normalizedQuery)
  )), [normalizedQuery]);

  return (
    <aside className="entity-sidebar-demo entity-search-sidebar" aria-label="Ricerca e menu entità">
      <header className="entity-search-heading">
        <div className="entity-search-heading-mark"><Icon name="account_tree" /></div>
        <div>
          <h1>Entità</h1>
          <p>Ricerca in primo piano</p>
        </div>
      </header>

      <section className="entity-search-tools" aria-label="Cerca entità">
        <label className="entity-search-label" htmlFor="entity-search-input">Trova una definizione</label>
        <div className="entity-search-field">
          <Icon name="search" size={19} />
          <input
            id="entity-search-input"
            type="search"
            value={query}
            onChange={(event) => setQuery(event.currentTarget.value)}
            placeholder="Etichetta o chiave tecnica"
            autoComplete="off"
            aria-controls="entity-search-results"
          />
          {query && (
            <button
              type="button"
              className="entity-search-clear"
              onClick={() => setQuery('')}
              aria-label="Cancella ricerca"
            >
              <Icon name="close" size={18} />
            </button>
          )}
        </div>
        <div className="entity-search-meta" aria-live="polite">
          <span>{normalizedQuery ? <><strong>{matches.length}</strong> risultati</> : 'Tutte le definizioni'}</span>
          <span>Etichetta · chiave</span>
        </div>
      </section>

      <nav className="entity-search-list" id="entity-search-results" aria-label="Definizioni entità">
        <div className="entity-search-list-label">
          <span>{normalizedQuery ? 'Risultati ricerca' : 'Elenco entità'}</span>
          <span>{matches.length}</span>
        </div>
        {matches.length === 0 ? (
          <div className="entity-search-empty" role="status">
            <Icon name="manage_search" />
            <strong>Nessuna entità trovata</strong>
            <span>Prova con un’altra etichetta o chiave tecnica.</span>
          </div>
        ) : matches.map((entity) => {
          const isExpanded = expanded === entity.id;
          const isSelected = selected === entity.id;
          return (
            <div className="entity-search-result" key={entity.id}>
              <button
                type="button"
                className={`entity-search-row${isSelected ? ' is-selected' : ''}`}
                aria-current={isSelected ? 'page' : undefined}
                aria-expanded={isExpanded}
                onClick={() => {
                  setSelected(entity.id);
                  setExpanded(isExpanded ? '' : entity.id);
                }}
              >
                <span className="entity-search-toggle" aria-hidden="true">
                  <Icon name={isExpanded ? 'expand_more' : 'chevron_right'} size={19} />
                </span>
                <span className="entity-search-kind"><Icon name={entity.icon} size={17} /></span>
                <span className="entity-search-title" title={`${entity.label} (${entity.key})`}>
                  {entity.label} <em>({entity.key})</em>
                </span>
                {entity.system && <span className="entity-search-system">Sistema</span>}
              </button>
              {isExpanded && entity.children && (
                <div className="entity-search-children" aria-label={`Voci di ${entity.label}`}>
                  {childItems.map((child) => {
                    const childId = `${entity.id}:${child.id}`;
                    const childSelected = selected === childId;
                    return (
                      <button
                        type="button"
                        className={`entity-search-child${childSelected ? ' is-selected' : ''}`}
                        key={child.id}
                        aria-current={childSelected ? 'page' : undefined}
                        onClick={() => setSelected(childId)}
                      >
                        <Icon name={child.icon} size={17} />
                        <span>{child.label}</span>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>
          );
        })}
      </nav>
    </aside>
  );
}
