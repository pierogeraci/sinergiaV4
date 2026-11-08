import { TestBed } from '@angular/core/testing';

import { SinergiaStoreService } from './sinergia-store.service';

describe('SinergiaStoreService', () => {
  let service: SinergiaStoreService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(SinergiaStoreService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('adds a folder child not listed in the initial app entities as an external tab', () => {
    service.setClientInitConfig('entities', []);
    service.setCurrentStateProperty('app', {entityList: []} as any);
    const fascicolo = {
      key: 'Fascicolo',
      labelMultilingual: {it: 'Fascicolo', en: 'Folder'},
      type: 'entity',
      sinergiaFolder: true
    };

    service.updateCurrentAppEntitiesList('Fascicolo', 'add', fascicolo);
    service.updateCurrentAppEntitiesList('Fascicolo', 'add', fascicolo);

    expect((service.getCurrentStateProperty('app') as any).entityList).toEqual([
      {...fascicolo, external: true}
    ]);
    expect((fascicolo as any).external).toBeUndefined();
  });

  it('keeps active search filters unchanged when buffering navigation state', () => {
    const appliedSearch = [
      {type: 'generalEntity', rsqlPF: 'general', rsqlSF: 'term'},
      {type: 'system', rsqlPF: 'state', rsqlSF: 'published'}
    ];
    service.setCurrentStateProperty('entityName', 'SearchResult');
    service.setEntitysState('SearchResult', {
      limit: '20',
      searchId: null,
      search: appliedSearch
    });

    service.bufferCurrentState();

    expect(service.getEntitysState('SearchResult').search).toEqual(appliedSearch);
    expect(service.getClientState('stateBuffer').state.entitysState.SearchResult.search).toEqual([
      {type: 'system', rsqlPF: 'state', rsqlSF: 'published'}
    ]);
  });
});
