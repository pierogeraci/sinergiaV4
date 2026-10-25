import { useState } from 'react';
import './_group.css';
import './current.css';
import { entities, selectedEntityId } from './_shared/data';
import { Icon } from './_shared/Icon';

// Isolated visual extraction of the current Angular entity tree; actions stay in the preview.
export function Current() {
  const [expanded, setExpanded] = useState(selectedEntityId);
  const [selected, setSelected] = useState(selectedEntityId);
  return (
    <aside className="entity-sidebar-demo current-entity-tree" aria-label="Menu entità — riferimento attuale">
      <header className="current-entity-header">
        <div className="current-entity-icon"><Icon name="account_tree" /></div>
        <div><h1>Entità</h1><p>Vista ad albero</p></div>
      </header>
      <nav className="current-entity-list" aria-label="Entità">
        {entities.map(entity => (
          <div key={entity.id}>
            <button
              type="button"
              className={`current-entity-row${selected === entity.id ? ' is-selected' : ''}`}
              aria-current={selected === entity.id ? 'page' : undefined}
              onClick={() => {
                setSelected(entity.id);
                setExpanded(expanded === entity.id ? '' : entity.id);
              }}
            >
              <Icon name={expanded === entity.id ? 'expand_more' : 'chevron_right'} />
              <Icon name="spa" size={18} />
              <span className="current-entity-name" title={`${entity.label} (${entity.key})`}>
                {entity.label} <span>({entity.key})</span>
              </span>
            </button>
            {expanded === entity.id && entity.children?.map(child => (
              <button
                type="button"
                className="current-entity-child"
                key={child.id}
                onClick={() => setSelected(`${entity.id}:${child.id}`)}
              >
                <Icon name={child.icon} size={18} />{child.label}
              </button>
            ))}
          </div>
        ))}
      </nav>
    </aside>
  );
}
