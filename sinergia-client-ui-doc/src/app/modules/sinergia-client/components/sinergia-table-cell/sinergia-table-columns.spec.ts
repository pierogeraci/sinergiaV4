import {moveLinkColumnFirst} from './sinergia-table-columns';
import {ITableConfig} from '../../../../models';

describe('Ordine della colonna di sistema Cartelle', () => {
  const config = {
    select: {type: 'checkbox', fixedPosition: 'start'},
    favorite: {type: 'favorite', fixedPosition: 'start'},
    nome: {type: 'link'},
    descrizione: {type: 'string'},
    folders: {type: 'folders'},
    open: {type: 'openItem', fixedPosition: 'end'}
  } as unknown as ITableConfig;

  it('porta Cartelle dopo Nome mantenendo le colonne tecniche', () => {
    expect(moveLinkColumnFirst(['select', 'favorite', 'nome', 'descrizione', 'folders', 'open'], config))
      .toEqual(['select', 'favorite', 'nome', 'folders', 'descrizione', 'open']);
  });

  it('non aggiunge Cartelle quando non è tra le colonne visualizzate', () => {
    expect(moveLinkColumnFirst(['nome', 'descrizione', 'open'], config))
      .toEqual(['nome', 'descrizione', 'open']);
  });

  it('senza link colloca Cartelle dopo il primo campo dati', () => {
    expect(moveLinkColumnFirst(['select', 'descrizione', 'folders', 'open'], config))
      .toEqual(['select', 'descrizione', 'folders', 'open']);
  });

  it('non sposta un campo ordinario omonimo', () => {
    const legacy = {...config, folders: {...config.folders, type: 'string'}} as ITableConfig;
    expect(moveLinkColumnFirst(['nome', 'descrizione', 'folders'], legacy))
      .toEqual(['nome', 'descrizione', 'folders']);
  });

  it('è stabile e non modifica la selezione originale', () => {
    const columns = ['nome', 'descrizione', 'folders'];
    const ordered = moveLinkColumnFirst(columns, config);
    expect(moveLinkColumnFirst(ordered, config)).toEqual(ordered);
    expect(columns).toEqual(['nome', 'descrizione', 'folders']);
  });

  it('conserva il comportamento precedente delle tabelle senza Cartelle', () => {
    expect(moveLinkColumnFirst(['descrizione', 'nome', 'open'], config))
      .toEqual(['nome', 'descrizione', 'open']);
  });
});
