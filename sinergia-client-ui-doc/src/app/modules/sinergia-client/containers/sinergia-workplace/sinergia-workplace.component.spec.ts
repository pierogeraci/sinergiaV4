import {NO_ERRORS_SCHEMA} from '@angular/core';
import {ComponentFixture, TestBed, waitForAsync} from '@angular/core/testing';
import {BehaviorSubject, of} from 'rxjs';
import {MatMenuModule} from '@angular/material/menu';

import {SinergiaWorkplaceComponent} from './sinergia-workplace.component';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {KeycloakAuthService} from '../../../../services/keycloak-auth-service.service';
import {SinergiaWidgetEntityHttpService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';

describe('WorkplaceComponent', () => {
  let component: SinergiaWorkplaceComponent;
  let fixture: ComponentFixture<SinergiaWorkplaceComponent>;

  const subjects: {[key: string]: BehaviorSubject<any>} = {};
  const subjectFor = (path: string[]) => {
    const key = path.join('.');
    if (!subjects[key]) {
      subjects[key] = new BehaviorSubject<any>(null);
    }
    return subjects[key];
  };
  const storeStub: any = {
    getAuth: () => ({firstName: 'Luca'}),
    getPropertySubject$: (path: string[]) => subjectFor(path).asObservable(),
    bufferCurrentState: jasmine.createSpy('bufferCurrentState'),
    setItemState: jasmine.createSpy('setItemState')
  };
  const recentCountsStub = {
    postEntitySearchCounts: jasmine.createSpy('postEntitySearchCounts')
  };

  beforeEach(waitForAsync(() => {
    Object.keys(subjects).forEach(key => delete subjects[key]);
    recentCountsStub.postEntitySearchCounts.calls.reset();
    recentCountsStub.postEntitySearchCounts.and.returnValue(of({documento: 17, protocollo: 4}));
    TestBed.configureTestingModule({
      imports: [MatMenuModule],
      declarations: [SinergiaWorkplaceComponent],
      providers: [
        {provide: SinergiaStoreService, useValue: storeStub},
        {provide: SinergiaLocaleService, useValue: {getCurrentLanguage: () => 'it-IT'}},
        {provide: SinergiaService, useValue: {executeNavigate: jasmine.createSpy('executeNavigate')}},
        {provide: KeycloakAuthService, useValue: {getUsernameFromToken: () => 'luca'}},
        {provide: SinergiaWidgetEntityHttpService, useValue: recentCountsStub}
      ],
      schemas: [NO_ERRORS_SCHEMA]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaWorkplaceComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('builds a 30-day audit query for the selected visible entity', () => {
    subjectFor(['clientConfig', 'initConfig', 'entities']).next([
      {key: 'documento', type: 'entity', labelMultilingual: {'it-IT': 'Documenti'}}
    ]);
    subjectFor(['clientConfig', 'entities']).next({
      documento: {icon: 'description', color: '#005aa9', creatable: '1'}
    });
    fixture.detectChanges();

    expect(component.activeRecentMode?.entityName).toBe('documento');
    expect(component.activeRecentMode?.title).toBe('Documenti');
    expect(component.activeRecentMode?.subtitle).toBe('');
    expect(component.recentFixedFilters.map(filter => filter.fieldName)).toEqual([
      'modificationUser',
      'modificationDate'
    ]);
    expect(component.recentFixedFilters[0].value).toBe('luca');
    expect(component.initialRecentFilters?.orderBy).toBe('modificationDate');
    expect(component.createEntities.map(entity => entity.key)).toEqual(['documento']);
  });

  it('loads totals for every recent-entity tab in one count-only request', () => {
    subjectFor(['clientConfig', 'initConfig', 'entities']).next([
      {key: 'documento', type: 'entity'},
      {key: 'protocollo', type: 'entity'}
    ]);
    fixture.detectChanges();

    expect(recentCountsStub.postEntitySearchCounts).toHaveBeenCalledTimes(1);
    expect(recentCountsStub.postEntitySearchCounts).toHaveBeenCalledWith(
      ['documento', 'protocollo'], component.recentFixedFilters, 'RECENT');
    expect(component.recentCounts).toEqual({documento: 17, protocollo: 4});
    expect(component.recentCountsLoading).toBeFalse();
  });

  it('shows featured items without a workflow-status filter', () => {
    component.selectWorkflow('featured');

    expect(component.activeWorkflow).toBe('featured');
    expect(component.workflowFixedFilters).toEqual([]);

    component.selectWorkflow('closed');
    expect(component.workflowFixedFilters[0].operationType).toBe('IN');
  });

  it('excludes folders from recent tabs and creation even when creatable', () => {
    subjectFor(['clientConfig', 'initConfig', 'entities']).next([
      {key: 'cartella', type: 'ENTITY', sinergiaFolder: true},
      {key: 'documento', type: 'ENTITY', sinergiaFolder: false}
    ]);
    subjectFor(['clientConfig', 'entities']).next({
      cartella: {creatable: '1'},
      documento: {creatable: '1'}
    });
    fixture.detectChanges();

    expect(component.entities.map(entity => entity.key)).toEqual(['documento']);
    expect(component.activeRecentEntity?.key).toBe('documento');
    expect(component.createEntities.map(entity => entity.key)).toEqual(['documento']);
  });

  it('clears a selected entity when it becomes a folder', () => {
    subjectFor(['clientConfig', 'initConfig', 'entities']).next([
      {key: 'documento', type: 'entity', sinergiaFolder: false}
    ]);
    expect(component.activeRecentEntity?.key).toBe('documento');

    subjectFor(['clientConfig', 'initConfig', 'entities']).next([
      {key: 'documento', type: 'entity', sinergiaFolder: true}
    ]);
    fixture.detectChanges();

    expect(component.entities).toEqual([]);
    expect(component.activeRecentEntity).toBeNull();
    expect(component.activeRecentMode).toBeNull();
    expect(component.createEntities).toEqual([]);
  });
});
