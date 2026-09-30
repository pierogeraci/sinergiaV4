import {useState} from 'react';
import './_group.css';
import './current.css';

// The markup and component-scoped values follow zoon-folder-tree.component.html/.scss.
// Network and Angular Material bindings are replaced with representative local state.
type Folder = {id: string; title: string; children: Folder[]};
const folders: Folder[] = [
  {id: 'archivio-1', title: 'archivio 1', children: []},
  {id: 'archivio-2', title: 'archivio 2', children: [
    {id: 'prova', title: 'prova', children: []},
  ]},
];

function Icon({name}: {name: string}) {
  return <span className="material-icons" aria-hidden="true">{name}</span>;
}

export function Current() {
  const [selected, setSelected] = useState<string | null>('prova');
  const [expanded, setExpanded] = useState<string[]>(['archivio-2']);
  const [menu, setMenu] = useState<string | null>(null);

  const toggle = (id: string) => {
    setExpanded(value => value.includes(id) ? value.filter(item => item !== id) : [...value, id]);
  };

  const renderNode = (node: Folder) => (
    <div key={node.id} className="zoon-folder-tree__branch">
      <div className={`zoon-folder-tree__node ${selected === node.id ? 'zoon-folder-tree__node--selected' : ''}`}>
        <button className="zoon-preview__icon-button" aria-label="Espandi"
                onClick={() => toggle(node.id)}>
          <Icon name={expanded.includes(node.id) ? 'expand_more' : 'chevron_right'} />
        </button>
        <span className="zoon-folder-tree__folder" onClick={() => setSelected(node.id)}><Icon name="folder" /></span>
        <span className="zoon-folder-tree__node-label" onClick={() => setSelected(node.id)}>{node.title}</span>
        <button className="zoon-preview__icon-button" aria-label="Crea"
                onClick={() => setMenu(menu === node.id ? null : node.id)}><Icon name="add" /></button>
        {menu === node.id && <div className="zoon-preview__menu">
          <button onClick={() => setMenu(null)}><Icon name="create_new_folder" /> Nuovo fascicolo</button>
        </div>}
      </div>
      {expanded.includes(node.id) && node.children.length > 0 &&
        <div className="zoon-folder-tree__children">{node.children.map(renderNode)}</div>}
    </div>
  );

  return <div className="zoon-preview zoon-folder-tree--current">
    <div className="zoon-preview__panel">
      <header className="zoon-preview__header">
        <h2>Cartelle</h2>
        <button className="zoon-preview__icon-button" aria-label="Chiudi"><Icon name="close" /></button>
      </header>
      <div className="zoon-preview__content">
        <div className={`zoon-folder-tree__node ${selected === null ? 'zoon-folder-tree__node--selected' : ''}`}
             onClick={() => setSelected(null)}>
          <span className="zoon-folder-tree__node-spacer" />
          <span className="zoon-folder-tree__folder"><Icon name="home" /></span>
          <span className="zoon-folder-tree__node-label">Tutti gli elementi</span>
          <button className="zoon-preview__icon-button" aria-label="Crea" onClick={event => {
            event.stopPropagation();
            setMenu(menu === 'root' ? null : 'root');
          }}><Icon name="add" /></button>
          {menu === 'root' && <div className="zoon-preview__menu">
            <button onClick={event => {event.stopPropagation(); setMenu(null);}}>
              <Icon name="create_new_folder" /> Nuovo archivio
            </button>
          </div>}
        </div>
        {folders.map(renderNode)}
      </div>
    </div>
  </div>;
}