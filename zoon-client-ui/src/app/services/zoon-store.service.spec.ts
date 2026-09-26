import { TestBed } from '@angular/core/testing';

import { ZoonStoreService } from './zoon-store.service';

describe('ZoonStoreService', () => {
  let service: ZoonStoreService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ZoonStoreService);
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
      zoonFolder: true
    };

    service.updateCurrentAppEntitiesList('Fascicolo', 'add', fascicolo);
    service.updateCurrentAppEntitiesList('Fascicolo', 'add', fascicolo);

    expect((service.getCurrentStateProperty('app') as any).entityList).toEqual([
      {...fascicolo, external: true}
    ]);
    expect((fascicolo as any).external).toBeUndefined();
  });
});
