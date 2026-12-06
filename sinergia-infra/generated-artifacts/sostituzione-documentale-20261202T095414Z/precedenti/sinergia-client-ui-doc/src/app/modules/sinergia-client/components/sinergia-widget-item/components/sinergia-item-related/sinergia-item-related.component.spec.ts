import {of, throwError} from 'rxjs';

import {SinergiaItemRelatedComponent} from './sinergia-item-related.component';

/**
 * Il pannello degli elementi correlati è accessorio rispetto alla scheda item: viene interrogato
 * dopo ogni azione (SALVA compreso) e un suo errore non deve mai impedire il rendering del resto.
 * I test istanziano il componente direttamente perché serve solo la logica di getItemRelated.
 */
describe('SinergiaItemRelatedComponent', () => {
  let httpService: any;
  let component: SinergiaItemRelatedComponent;

  beforeEach(() => {
    httpService = {getItemRelated: jasmine.createSpy('getItemRelated')};
    const localeService: any = {getCurrentLanguage: () => 'it'};

    component = new SinergiaItemRelatedComponent(
      null as any,
      null as any,
      httpService,
      localeService,
      null as any,
      null as any,
      null as any);

    component.entityName = 'Documento';
    component.itemId = '64b64c3f1f2d4a0012345678';
  });

  it('mostra uno stato vuoto quando il documento non ha elementi correlati', () => {
    httpService.getItemRelated.and.returnValue(of([]));
    const existRelated = spyOn(component.existRelated, 'emit');

    component.getItemRelated();

    expect(component.relatedList).toEqual([]);
    expect(existRelated).toHaveBeenCalledWith(false);
  });

  it('valorizza la lista quando il servizio restituisce elementi correlati', () => {
    const related: any = [{entityJcrName: 'Documento', itemList: [{itemId: '1'}]}];
    httpService.getItemRelated.and.returnValue(of(related));
    const existRelated = spyOn(component.existRelated, 'emit');

    component.getItemRelated();

    expect(component.relatedList).toEqual(related);
    expect(existRelated).toHaveBeenCalledWith(true);
  });

  it('degrada a stato vuoto senza propagare l\'errore quando la chiamata fallisce', () => {
    httpService.getItemRelated.and.returnValue(throwError(() => ({status: 404})));
    const existRelated = spyOn(component.existRelated, 'emit');

    expect(() => component.getItemRelated()).not.toThrow();

    expect(component.relatedList).toEqual([]);
    expect(existRelated).toHaveBeenCalledWith(false);
  });
});
