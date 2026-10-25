import { useState } from 'react';
import './_group.css';
import './entitytree.css';
import { entities, selectedEntityId, childItems } from './_shared/data';
import { Icon } from './_shared/Icon';

export function EntityTree() {
  const [expanded, setExpanded] = useState<string>(selectedEntityId);
  const [selected, setSelected] = useState<string>(selectedEntityId);

  return (
    <aside className="entity-sidebar-demo entity-tree-compact" aria-label="Gestione entità">
      <header className="tree-compact-header">
        <div className="tree-compact-mark"><Icon name="account_tree" /></div>
        <div className="tree-compact-heading">
          <h1>Entità</h1>
          <p>Vista ad albero</p>
        </div>
        <span className="tree-compact-count" aria-label={`${entities.length} entità`}>
          {String(entities.length).padStart(2, '0')}
        </span>
      </header>

      <div className="tree-compact-caption">
        <span>DEFINIZIONI</span>
        <span className="tree-compact-caption-line" />
      </div>

      <nav className="tree-compact-list" aria-label="Albero delle entità">
        <div role="tree" aria-label="Entità e relative categorie">
          {entities.map((entity, index) => {
            const isExpanded = expanded === entity.id;
            const isSelected = selected === entity.id;
            const children = entity.children ?? childItems;

            return (
              <div className="tree-compact-branch" role="treeitem" aria-expanded={isExpanded} key={entity.id}>
                <div className={`tree-compact-row${isSelected ? ' is-selected' : ''}${isExpanded ? ' is-expanded' : ''}`}>
                  <button
                    type="button"
                    className="tree-compact-toggle"
                    aria-label={`${isExpanded ? 'Comprimi' : 'Espandi'} ${entity.label}`}
                    aria-expanded={isExpanded}
                    onClick={() => setExpanded(isExpanded ? '' : entity.id)}
                  >
                    <Icon name={isExpanded ? 'expand_more' : 'chevron_right'} size={19} />
                  </button>
                  <button
                    type="button"
                    className="tree-compact-entity"
                    aria-current={isSelected ? 'page' : undefined}
                    onClick={() => setSelected(entity.id)}
                    title={`${entity.label} (${entity.key})`}
                  >
                    <span className={`tree-compact-entity-icon${entity.system ? ' is-system' : ''}`}>
                      <Icon name={entity.icon} size={17} />
                    </span>
                    <span className="tree-compact-entity-copy">
                      <span className="tree-compact-label">{entity.label}</span>
                      <span className="tree-compact-key">({entity.key})</span>
                    </span>
                    <span className="tree-compact-index" aria-hidden="true">{String(index + 1).padStart(2, '0')}</span>
                  </button>
                </div>
                {isExpanded && (
                  <div className="tree-compact-children" role="group" aria-label={`Categorie di ${entity.label}`}>
                    {children.map((child, childIndex) => {
                      const childSelection = `${entity.id}:${child.id}`;
                      const childIsSelected = selected === childSelection;
                      return (
                        <button
                          type="button"
                          className={`tree-compact-child${childIsSelected ? ' is-selected' : ''}`}
                          key={child.id}
                          role="treeitem"
                          aria-selected={childIsSelected}
                          onClick={() => setSelected(childSelection)}
                        >
                          <span className="tree-compact-child-rail" aria-hidden="true" />
                          <span className="tree-compact-child-icon"><Icon name={child.icon} size={16} /></span>
                          <span className="tree-compact-child-label">{child.label}</span>
                          <span className="tree-compact-child-order" aria-hidden="true">{String(childIndex + 1).padStart(2, '0')}</span>
                        </button>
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
        <span>Configurazione entità</span>
        <span className="tree-compact-footer-code">SINERGIA</span>
      </footer>
    </aside>
  );
}
