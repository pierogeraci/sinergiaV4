import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaSearchInputComponent } from './sinergia-search-input.component';
import { NAME_ENTITY_SEARCH_RESULT } from '../../../../config/config';

describe('SinergiaSearchInputComponent', () => {
  let component: SinergiaSearchInputComponent;
  let fixture: ComponentFixture<SinergiaSearchInputComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaSearchInputComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaSearchInputComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});

describe('SinergiaSearchInputComponent applied search preservation', () => {
  it('searches all searchable entities instead of reusing normal-tab filters', () => {
    const normalTabFilters = {
      search: [{type: 'system', rsqlPF: 'state', rsqlSF: 'published', operator: '=='}]
    };
    const searchableEntities = [
      {key: 'Documento', path: '/document'},
      {key: 'Archivio', path: '/archive'}
    ];
    let generatedFilters: any;
    const setCurrentStateProperty = jasmine.createSpy('setCurrentStateProperty');
    const store: any = {
      getCurrentStateProperty: () => 'Documento',
      getEntitysState: (entityName: string) => entityName === 'Documento' ? normalTabFilters : undefined,
      bufferCurrentState: () => undefined,
      getClientInitConfig: jasmine.createSpy().and.returnValue(searchableEntities),
      getClientConfig: (key: string) => key === 'widgets'
        ? {[NAME_ENTITY_SEARCH_RESULT]: {path: '/search'}}
        : {entity: {rsql: 'entity', labelMultilingual: {it: 'Entità', en: 'Entity'}}},
      setCurrentStateProperty,
      setEntitysState: (_entityName: string, filters: any) => generatedFilters = filters
    };
    const component: any = Object.create(SinergiaSearchInputComponent.prototype);
    component._zStoreSrv = store;
    component._zClientSrv = {generateIdFilter: () => 0};
    component._sinergiaSrv = {executeNavigate: () => undefined};
    component.searchedValue = 'search term';
    component.language = 'en';
    component.setLabelMultilingualFilter = () => ({it: '', en: ''});
    component.closeInputFilter = () => undefined;

    component.searchPaged();

    const entityTerms = generatedFilters.search[0]
      .filter((filter: any) => filter && typeof filter === 'object')
      .map((filter: any) => filter.rsqlSF);
    expect(store.getClientInitConfig).toHaveBeenCalledWith('searchableEntities');
    expect(entityTerms).toEqual(['Documento', 'Archivio']);
    expect(JSON.stringify(generatedFilters.search)).not.toContain('published');
    expect(setCurrentStateProperty).toHaveBeenCalledWith('searchPageResults', null);
  });

  it('replaces general text without flattening nested advanced filters', () => {
    const component: any = Object.create(SinergiaSearchInputComponent.prototype);
    component.searchedValue = 'replacement';
    const savedSearch = [
      [
        {type: 'system', rsqlPF: 'entity', rsqlSF: 'Document', operator: '=='},
        'OR',
        {type: 'system', rsqlPF: 'entity', rsqlSF: 'Folder', operator: '=='}
      ],
      'AND',
      [
        {type: 'system', rsqlPF: 'state', rsqlSF: 'published', operator: '=='},
        'AND',
        {type: 'general', rsqlPF: 'general', rsqlSF: 'previous', operator: '=='},
        'OR',
        {type: 'general', rsqlPF: 'general_tag', rsqlSF: 'previous', operator: '=*='}
      ]
    ];

    component.searchedValue = 'first query';
    component.replaceGeneralSearch(savedSearch, 12);
    component.searchedValue = 'replacement';
    component.replaceGeneralSearch(savedSearch, 12);

    expect(JSON.stringify(savedSearch)).toBe(JSON.stringify([
      [
        {type: 'system', rsqlPF: 'entity', rsqlSF: 'Document', operator: '=='},
        'OR',
        {type: 'system', rsqlPF: 'entity', rsqlSF: 'Folder', operator: '=='}
      ],
      'AND',
      [
        {type: 'system', rsqlPF: 'state', rsqlSF: 'published', operator: '=='},
        'AND',
        {
          type: 'general',
          rsqlPF: 'general',
          rsqlSF: 'replacement',
          operator: '==',
          labelDataMultilingual: {it: 'replacement', en: 'replacement'}
        },
        'OR',
        {
          type: 'general',
          rsqlPF: 'general_tag',
          rsqlSF: 'replacement',
          operator: '=*=',
          labelDataMultilingual: {it: 'replacement', en: 'replacement'}
        }
      ]
    ]));
  });
});
