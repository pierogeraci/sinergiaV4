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
});
