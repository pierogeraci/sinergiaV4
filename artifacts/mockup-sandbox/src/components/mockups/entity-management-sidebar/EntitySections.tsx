import { useMemo, useState } from 'react';
import './_group.css';
import './entitysections.css';
import { entities, selectedEntityId, childItems } from './_shared/data';
import { Icon } from './_shared/Icon';

export function EntitySections() {
  const [selected, setSelected] = useState(selectedEntityId);
  const [expandedEntity, setExpandedEntity] = useState(selectedEntityId);
  const [openGroups, setOpenGroups] = useState<string[]>(() => [
    entities.find((entity) => entity.id === selectedEntityId)?.group ?? entities[0].group,
  ]);
  const grouped = useMemo(() => {
    const groups = new Map<string, typeof entities>();
    entities.forEach((entity) => groups.set(entity.group, [...(groups.get(entity.group) ?? []), entity]));
    return [...groups.entries()];
  }, []);

  const toggleGroup = (group: string) => {
    setOpenGroups((current) => current.includes(group) ? current.filter((item) => item !== group) : [...current, group]);
  };

  return (
    <aside className="entity-sidebar-demo sections-sidebar" aria-label="Menu entità per area">
      <header className="sections-header">
        <div className="sections-mark"><Icon name="account_tree" /></div>
        <div className="sections-heading">
          <h1>Entità</h1>
          <p>Definizioni per area</p>
        </div>
        <span className="sections-total">{entities.length}</span>
      </header>

      <div className="sections-context">
        <span className="sections-context-label">Selezione corrente</span>
        <strong>{entities.find((entity) => entity.id === selected)?.label ?? 'Asset Documento'}</strong>
      </div>
      <div className="sections-note"><span className="sections-note-dot" /> Le aree sono un raggruppamento visivo</div>

      <nav className="sections-list" aria-label="Aree ed entità">
        {grouped.map(([group, items]) => {
          const isOpen = openGroups.includes(group);
          const selectedInGroup = items.some((entity) => entity.id === selected || selected.startsWith(`${entity.id}:`));
          return (
            <section className={`sections-group${selectedInGroup ? ' has-current' : ''}`} key={group}>
              <button
                type="button"
                className="sections-group-toggle"
                aria-expanded={isOpen}
                onClick={() => toggleGroup(group)}
              >
                <span className="sections-group-chevron"><Icon name={isOpen ? 'expand_more' : 'chevron_right'} size={18} /></span>
                <span className="sections-group-name">{group}</span>
                <span className="sections-count">{items.length}</span>
                {selectedInGroup && <span className="sections-current-indicator" aria-label="Contiene la selezione corrente" />}
              </button>
              {isOpen && (
                <div className="sections-entities">
                  {items.map((entity) => {
                    const isSelected = selected === entity.id;
                    const isExpanded = expandedEntity === entity.id;
                    return (
                      <div className="sections-entity-wrap" key={entity.id}>
                        <div className={`sections-entity-row${isSelected ? ' is-selected' : ''}`}>
                          <button
                            type="button"
                            className="sections-disclosure"
                            aria-label={`${isExpanded ? 'Comprimi' : 'Espandi'} ${entity.label}`}
                            aria-expanded={isExpanded}
                            onClick={() => setExpandedEntity(isExpanded ? '' : entity.id)}
                          >
                            <Icon name={isExpanded ? 'expand_more' : 'chevron_right'} size={18} />
                          </button>
                          <button
                            type="button"
                            className="sections-entity-select"
                            aria-current={isSelected ? 'page' : undefined}
                            onClick={() => {
                              setSelected(entity.id);
                              setExpandedEntity(entity.id);
                            }}
                            title={`${entity.label} (${entity.key})`}
                          >
                            <Icon name={entity.icon} size={18} />
                            <span className="sections-entity-label">{entity.label}<span className="sections-entity-key">({entity.key})</span></span>
                          </button>
                          {entity.system && <span className="sections-system-tag" title="Entità di sistema">S</span>}
                        </div>
                        {isExpanded && (
                          <div className="sections-children" aria-label={`Voci di ${entity.label}`}>
                            {(entity.children ?? childItems).map((child) => {
                              const childSelected = selected === `${entity.id}:${child.id}`;
                              return (
                                <button
                                  type="button"
                                  key={child.id}
                                  className={`sections-child${childSelected ? ' is-selected' : ''}`}
                                  aria-current={childSelected ? 'page' : undefined}
                                  onClick={() => setSelected(`${entity.id}:${child.id}`)}
                                >
                                  <Icon name={child.icon} size={17} />
                                  <span>{child.label}</span>
                                  {childSelected && <span className="sections-child-mark" aria-hidden="true" />}
                                </button>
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
        <span>Aprire un’area riduce la lista visibile</span>
        <span className="sections-footer-key"><Icon name="keyboard_arrow_down" size={16} /> navigazione locale</span>
      </footer>
    </aside>
  );
}
