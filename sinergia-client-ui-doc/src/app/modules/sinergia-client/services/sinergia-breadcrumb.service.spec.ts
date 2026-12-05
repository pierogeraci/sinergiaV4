import {Router} from '@angular/router';
import {SinergiaBreadcrumbService} from './sinergia-breadcrumb.service';

describe('SinergiaBreadcrumbService', () => {
  const create = (url = '/') => new SinergiaBreadcrumbService({url, events: {pipe: () => ({subscribe: () => undefined})}} as unknown as Router);
  const labels = (s: SinergiaBreadcrumbService) => s.trail$.value.map(c => c.label).join(' > ');

  it('mostra Home sulla home', () => {
    expect(labels(create('/workplace/abc'))).toBe('Home');
  });

  it('segue la provenienza dell\'istanza', () => {
    const s = create('/search/1');
    expect(labels(s)).toBe('Home > Ricerca');
    s.update('/search-results/2');
    expect(labels(s)).toBe('Home > Ricerca > Risultati');
    s.update('/item/3');
    s.setLeafLabel('Convenzione MEF');
    expect(labels(s)).toBe('Home > Ricerca > Risultati > Convenzione MEF');
    s.update('/workplace/4');
    s.update('/item/5');
    expect(labels(s)).toBe('Home > Dettaglio');
  });

  it('è deterministico con back e forward', () => {
    const s = create('/workplace/1');
    s.update('/search-results/2');
    s.update('/workplace/1');
    expect(labels(s)).toBe('Home');
  });

  it('le sotto-pagine dell\'istanza non cambiano il percorso', () => {
    const s = create('/search-results/2');
    s.update('/item/3');
    s.update('/item/asset_preview/9');
    expect(labels(s)).toBe('Home > Ricerca > Risultati > Dettaglio');
  });

  describe('percorso delle cartelle', () => {
    const path = [
      {id: 'a', entityName: 'cartella', title: 'Archivio'},
      {id: 'b', entityName: 'cartella', title: 'Pratiche 2026'}
    ];

    it('mostra le cartelle dopo Cartelle e torna a Home > Cartelle senza percorso', () => {
      const s = create('/folders');
      expect(labels(s)).toBe('Home > Cartelle');
      s.setFolderPath(path);
      expect(labels(s)).toBe('Home > Cartelle > Archivio > Pratiche 2026');
      s.update('/folders');
      expect(labels(s)).toBe('Home > Cartelle > Archivio > Pratiche 2026');
      s.setFolderPath(null);
      expect(labels(s)).toBe('Home > Cartelle');
    });

    it('il clic su una cartella antenata chiede la selezione con il percorso fino a lei', () => {
      const s = create('/folders');
      s.setFolderPath(path);
      const requests: string[][] = [];
      s.folderSelectRequest$.subscribe(request => requests.push(request.map(step => step.id)));
      s.selectFolder(s.trail$.value[2]);
      expect(requests).toEqual([['a']]);
    });

    it('aprendo un documento dalla pagina il percorso resta; lasciando la pagina si azzera', () => {
      const s = create('/folders');
      s.setFolderPath(path);
      s.update('/item/9');
      expect(labels(s)).toBe('Home > Cartelle > Archivio \u203A Pratiche 2026 > Dettaglio');
      s.update('/workplace/1');
      s.update('/folders');
      expect(labels(s)).toBe('Home > Cartelle');
    });
  });

  describe('documento collegato a una cartella', () => {
    const path = [
      {id: 'a', entityName: 'cartella', title: 'Archivio'},
      {id: 'b', entityName: 'cartella', title: 'Pratiche 2026'}
    ];

    it('mostra un solo link per tutte le cartelle, verso l\'ultima, anche dalla ricerca', () => {
      const s = create('/search-results/2');
      s.update('/item/3');
      s.setLeafLabel('Convenzione MEF');
      s.setItemFolderPath(path);
      expect(labels(s)).toBe('Home > Cartelle > Archivio \u203A Pratiche 2026 > Convenzione MEF');
      const crumbs = s.trail$.value.filter(crumb => crumb.kind === 'folder');
      expect(crumbs.length).toBe(1);
      expect(crumbs[0].folder?.id).toBe('b');
      s.setLeafLabel('Convenzione MEF 2');
      expect(labels(s)).toBe('Home > Cartelle > Archivio \u203A Pratiche 2026 > Convenzione MEF 2');
    });

    it('senza padre resta il percorso di provenienza', () => {
      const s = create('/search-results/2');
      s.update('/item/3');
      s.setItemFolderPath(null);
      expect(labels(s)).toBe('Home > Ricerca > Risultati > Dettaglio');
    });

    it('aprendo un altro documento il percorso precedente non resta', () => {
      const s = create('/search-results/2');
      s.update('/item/3');
      s.setItemFolderPath(path);
      s.update('/item/4');
      expect(labels(s)).toBe('Home > Ricerca > Risultati > Dettaglio');
    });

    it('dalla pagina Cartelle il percorso resta quello della cartella', () => {
      const s = create('/folders');
      s.setFolderPath(path);
      s.update('/item/9');
      expect(labels(s)).toBe('Home > Cartelle > Archivio \u203A Pratiche 2026 > Dettaglio');
    });
  });
});
