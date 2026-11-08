import {useState} from 'react';
import './_group.css';
import './refined.css';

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

export function Refined() {
  const [selected, setSelected] = useState<string | null>('prova');
  const [expanded, setExpanded] = useState<string[]>(['archivio-2']);
  const [menu, setMenu] = useState<string | null>(null);

  const toggle = (id: string) => {
    setExpanded(value => value.includes(id) ? value.filter(item => item !== id) : [...value, id]);
  };

  const renderNode = (node: Folder) => (
    <div className="zoon-folder-tree__branch" key={node.id} role="treeitem"
         aria-expanded={expanded.includes(node.id)} aria-selected={selected === node.id}>
      <div className={`zoon-folder-tree__node ${selected === node.id ? 'zoon-folder-tree__node--selected' : ''}`}>
        <button className="zoon-folder-tree__toggle" type="button"
                aria-label={`${expanded.includes(node.id) ? 'Comprimi' : 'Espandi'} ${node.title}`}
                aria-expanded={expanded.includes(node.id)}
                onClick={() => toggle(node.id)}>
          <Icon name={expanded.includes(node.id) ? 'expand_more' : 'chevron_right'} />
        </button>
        <button className="zoon-folder-tree__select" type="button"
                onClick={() => setSelected(node.id)} title={node.title}>
          <Icon name={selected === node.id ? 'folder_open' : 'folder'} />
          <span className="zoon-folder-tree__node-label">{node.title}</span>
        </button>
        <button className="zoon-folder-tree__create" type="button"
                aria-label={`Crea in ${node.title}`} title={`Crea in ${node.title}`}
                onClick={() => setMenu(menu === node.id ? null : node.id)}>
          <Icon name="add" />
        </button>
        {menu === node.id && <div className="zoon-preview__menu">
          <button onClick={() => setMenu(null)}><Icon name="create_new_folder" /> Nuovo fascicolo</button>
        </div>}
      </div>
      {expanded.includes(node.id) && node.children.length > 0 &&
        <div className="zoon-folder-tree__children" role="group">{node.children.map(renderNode)}</div>}
    </div>
  );

  return <div className="zoon-preview zoon-folder-tree--refined">
    <div className="zoon-preview__panel">
      <header className="zoon-preview__header">
        <h2>Cartelle</h2>
        <button className="zoon-preview__icon-button" aria-label="Chiudi"><Icon name="close" /></button>
      </header>
      <div className="zoon-preview__content" role="tree" aria-label="Cartelle">
        <div className={`zoon-folder-tree__node zoon-folder-tree__root ${selected === null ? 'zoon-folder-tree__node--selected' : ''}`}>
          <span className="zoon-folder-tree__node-spacer" />
          <button className="zoon-folder-tree__select" type="button" title="Mostra tutti gli archivi"
                  onClick={() => setSelected(null)}>
            <Icon name="home" />
            <span className="zoon-folder-tree__node-label">Archivi</span>
          </button>
          <button className="zoon-folder-tree__create" type="button" aria-label="Crea in Archivi"
                  title="Crea in Archivi" onClick={() => setMenu(menu === 'root' ? null : 'root')}>
            <Icon name="add" />
          </button>
          {menu === 'root' && <div className="zoon-preview__menu">
            <button onClick={() => setMenu(null)}><Icon name="create_new_folder" /> Nuovo archivio</button>
          </div>}
        </div>
        <div className="zoon-folder-tree__roots" role="group">{folders.map(renderNode)}</div>
      </div>
    </div>
  </div>;
}