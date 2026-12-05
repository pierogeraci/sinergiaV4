import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {DatePipe} from '@angular/common';
import {Subject} from 'rxjs';
import {SinergiaSearchPageComponent} from './sinergia-search-page.component';
import {NAME_ENTITY_SEARCH_RESULT} from '../../config/config';

describe('SinergiaSearchPageComponent ricerca per referenza', () => {
  const textComponent = (name: string) => ({name, type: 'string', searchable: '1', labelMultilingual: {it: name, en: name}});
  const CATALOG = [
    {key: 'pae', labelMultilingual: {it: 'PA Estere', en: 'Foreign PA'}},
    {key: 'office', labelMultilingual: {it: 'Uffici', en: 'Offices'}}
  ];

  function createComponent(savedSettings?: any): any {
    const component: any = Object.create(SinergiaSearchPageComponent.prototype);
    component.catalog$ = new Subject<any>();
    component.entityCalls = {} as {[key: string]: Subject<any>};
    component._zStoreSrv = {
      getClientConfig: (key: string) => key === 'research' ? {} : {[NAME_ENTITY_SEARCH_RESULT]: {path: '/search-results'}},
      getAdvancedSearchSettings: () => savedSettings,
      setAdvancedSearchSettings: jasmine.createSpy('setAdvancedSearchSettings'),
      clearAdvancedSearchSettings: jasmine.createSpy('clearAdvancedSearchSettings'),
      setCurrentStateProperty: jasmine.createSpy('setCurrentStateProperty'),
      getEntitysState: (): any => undefined,
      bufferCurrentState: jasmine.createSpy('bufferCurrentState'),
      setEntitysState: jasmine.createSpy('setEntitysState')
    };
    component._zClientHttpSrv = {
      getReferenceSearchEntities: jasmine.createSpy('getReferenceSearchEntities').and.callFake(() => component.catalog$),
      getEntities: jasmine.createSpy('getEntities').and.callFake((key: string) => component.entityCalls[key] = new Subject<any>())
    };
    component._zCommonHttpSrv = {getComboPropertiesAvailableValues: jasmine.createSpy('combo')};
    component._translate = {instant: (key: string) => key};
    component._zClientSrv = {generateIdFilter: () => 0};
    component._sinergiaSrv = {executeNavigate: jasmine.createSpy('executeNavigate')};
    component._datePipe = new DatePipe('it');
    component.language = 'it';
    component.filters = {};
    component.filterNames = [];
    component.additional = {};
    component.generalForm = new UntypedFormGroup({searchText: new UntypedFormControl('')});
    component.entityControl = new UntypedFormControl('');
    component.scopeModeControl = new UntypedFormControl('all');
    component.includeSubfoldersControl = new UntypedFormControl(false);
    component.folderTypeControl = new UntypedFormControl('');
    component.folderScope = [];
    component.folderFields = [];
    component.folderTypes = [];
    component.fields = [];
    component.entities = [{key: 'project', label: 'Progetti'}];
    component.submitted = false;
    component.searching = false;
    component.subscriptions = [];
    component.refQueries = new Map();
    component.referenceEntities = [];
    component.referenceControl = new UntypedFormControl('');
    component.referenceFields = [];
    component.loadingReferenceCatalog = false;
    component.referenceCatalogError = false;
    component.loadingReference = false;
    component.referenceError = false;
    component.referenceUnavailable = false;
    component.pendingReference = null;
    component.referenceControl.valueChanges.subscribe((key: string) => component.onReferenceChanged(key, true));
    return component;
  }

  const sentSearch = (component: any): any[] => component._zStoreSrv.setEntitysState.calls.mostRecent().args[1].search;
  const tabSearch = (component: any): any[] =>
    component._zStoreSrv.setCurrentStateProperty.calls.all()
      .filter((call: any) => call.args[0] === 'searchPageResults' && call.args[1]).pop().args[1].filters.search;
  const referenceOf = (search: any[]) => search.filter((entry: any) => entry?.rsqlPF === 'referenceSearch');

  function ready(component: any, key = 'pae', fields = ['name']): void {
    component.loadReferenceCatalog();
    component.catalog$.next(CATALOG);
    component.referenceControl.setValue(key);
    component.entityCalls[key].next([{name: key, entityComponentList: fields.map(textComponent)}]);
  }

  it('senza destinazione il filtro non è attivo', () => {
    const component = createComponent();
    component.loadReferenceCatalog();
    component.catalog$.next(CATALOG);

    component.search();

    expect(referenceOf(sentSearch(component))).toEqual([]);
    expect(component.referenceEntities.map((e: any) => e.key)).toEqual(['pae', 'office']);
  });

  it('con destinazione e nessun criterio cerca comunque, con elenco criteri vuoto', () => {
    const component = createComponent();
    ready(component);

    expect(component.hasErrors()).toBeFalse();
    component.search();

    const filters = referenceOf(sentSearch(component));
    expect(filters.length).toBe(1);
    expect(filters[0].rsqlSF).toEqual({entityName: 'pae', criteria: []});
    expect(filters[0].labelDataMultilingual.it).toBe('Riferimento a PA Estere: qualsiasi istanza');
    expect(referenceOf(tabSearch(component)).length).toBe(1); // anche nei filtri delle schede e dei conteggi
  });

  it('i criteri della destinazione restano separati dai filtri dei risultati', () => {
    const component = createComponent();
    ready(component);
    component.referenceFields[0].group.get('value').setValue('rest');

    component.search();

    const search = sentSearch(component);
    expect(referenceOf(search)[0].rsqlSF).toEqual({
      entityName: 'pae', criteria: [{fieldName: 'data.name', operationType: 'CONTAINS', value: 'rest'}]
    });
    // nessun filtro "custom" sul campo della destinazione finisce fra quelli dei documenti cercati
    expect(search.some((entry: any) => entry?.type === 'custom')).toBeFalse();
    expect(search.some((entry: any) => entry?.rsqlPF === 'entity' && entry.rsqlSF === 'pae')).toBeFalse();
    expect(component.entityControl.value).toBe('');
  });

  it('cambio rapido di destinazione: una risposta in ritardo non sovrascrive i campi', () => {
    const component = createComponent();
    component.loadReferenceCatalog();
    component.catalog$.next(CATALOG);
    component.referenceControl.setValue('pae');
    const late = component.entityCalls['pae'];
    component.referenceControl.setValue('office');
    component.entityCalls['office'].next([{name: 'office', entityComponentList: [textComponent('city')]}]);
    late.next([{name: 'pae', entityComponentList: [textComponent('name')]}]);

    expect(component.referenceFields.map((f: any) => f.name)).toEqual(['city']);
    expect(component.loadingReference).toBeFalse();
  });

  it('non cerca mentre i campi sono in caricamento o non caricati', () => {
    const component = createComponent();
    component.loadReferenceCatalog();
    component.catalog$.next(CATALOG);
    component.referenceControl.setValue('pae');

    expect(component.referencePending).toBeTrue();
    component.search();
    expect(component._zStoreSrv.setEntitysState).not.toHaveBeenCalled();

    component.entityCalls['pae'].error({});
    expect(component.referenceError).toBeTrue();
    component.search();
    expect(component._zStoreSrv.setEntitysState).not.toHaveBeenCalled();

    component.referenceControl.setValue(''); // togliendo la destinazione si torna a cercare senza filtro
    expect(component.referencePending).toBeFalse();
    component.search();
    expect(referenceOf(sentSearch(component))).toEqual([]);
  });

  it('errore del catalogo: segnalato, ripetibile e la ricerca normale resta possibile', () => {
    const component = createComponent();
    component.loadReferenceCatalog();
    component.catalog$.error({});

    expect(component.referenceCatalogError).toBeTrue();
    expect(component.referencePending).toBeFalse();

    component.catalog$ = new Subject<any>();
    component.loadReferenceCatalog();
    component.catalog$.next(CATALOG);
    expect(component.referenceCatalogError).toBeFalse();
    expect(component.referenceEntities.length).toBe(2);
  });

  it('azzera toglie destinazione, criteri ed errori', () => {
    const component = createComponent();
    ready(component);
    component.referenceFields[0].group.get('value').setValue('rest');

    component.reset();

    expect(component.referenceControl.value).toBe('');
    expect(component.referenceFields).toEqual([]);
    component.search();
    expect(referenceOf(sentSearch(component))).toEqual([]);
  });

  it('salva e ripristina destinazione e criteri quando arriva il catalogo', () => {
    const component = createComponent();
    ready(component);
    component.referenceFields[0].group.get('value').setValue('rest');
    component.search();
    const saved = component._zStoreSrv.setAdvancedSearchSettings.calls.mostRecent().args[1];
    expect(saved.reference).toEqual({entity: 'pae', fields: {name: {value: 'rest'}}});
    expect(saved.entity).toBe('');

    const restored = createComponent(saved);
    restored.restoreSettings();
    restored.loadReferenceCatalog();
    expect(restored.referencePending).toBeTrue(); // non si cerca prima di sapere se la destinazione vale ancora
    restored.catalog$.next(CATALOG);
    restored.entityCalls['pae'].next([{name: 'pae', entityComponentList: [textComponent('name')]}]);

    expect(restored.referenceControl.value).toBe('pae');
    expect(restored.referenceFields[0].group.get('value').value).toBe('rest');
    expect(restored.entityControl.value).toBe('');
  });

  it('destinazione salvata non più ammessa: tolta con avviso, mai applicata', () => {
    const restored = createComponent({reference: {entity: 'gone', fields: {}}});
    restored.restoreSettings();
    restored.loadReferenceCatalog();
    restored.catalog$.next(CATALOG);

    expect(restored.referenceControl.value).toBe('');
    expect(restored.referenceUnavailable).toBeTrue();
    restored.search();
    expect(referenceOf(sentSearch(restored))).toEqual([]);
  });
});
