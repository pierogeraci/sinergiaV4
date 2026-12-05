import {CommonModule} from '@angular/common';
import {NO_ERRORS_SCHEMA} from '@angular/core';
import {ComponentFixture, TestBed} from '@angular/core/testing';
import {of, throwError} from 'rxjs';
import {By} from '@angular/platform-browser';

import {SinergiaSearchResultsComponent} from './sinergia-search-results.component';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaWidgetEntityHttpService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';

describe('SinergiaSearchResultsComponent', () => {
  let fixture: ComponentFixture<SinergiaSearchResultsComponent>;
  let component: SinergiaSearchResultsComponent;
  let savedResults: any;
  let counts: jasmine.Spy;
  let setCurrentStateProperty: jasmine.Spy;
  const catalog = [
    {key: 'protocollo', labelMultilingual: {it: 'Protocolli'}},
    {key: 'documento', labelMultilingual: {it: 'Documenti'}}
  ];
  const filters = {limit: '10', search: [{fieldName: 'data.titolo', operationType: 'CONTAINS', logicalCondition: 'AND', value: 'test'}]};

  const createFixture = () => {
    fixture = TestBed.createComponent(SinergiaSearchResultsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  };

  beforeEach(async () => {
    savedResults = {entityKeys: ['protocollo', 'documento'], filters};
    counts = jasmine.createSpy('postEntitySearchCounts').and.returnValue(of({documento: 8, protocollo: 3}));
    setCurrentStateProperty = jasmine.createSpy('setCurrentStateProperty');

    await TestBed.configureTestingModule({
      imports: [CommonModule],
      declarations: [SinergiaSearchResultsComponent],
      providers: [
        {
          provide: SinergiaStoreService,
          useValue: {
            getCurrentStateProperty: () => savedResults,
            getClientInitConfig: (key: string) => key === 'entities' ? catalog : catalog,
            getEntityConfig: () => ({}),
            setCurrentStateProperty
          }
        },
        {provide: SinergiaLocaleService, useValue: {getCurrentLanguage: () => 'it'}},
        {provide: SinergiaWidgetEntityHttpService, useValue: {postEntitySearchCounts: counts}}
      ],
      schemas: [NO_ERRORS_SCHEMA]
    }).compileComponents();
  });

  it('shows all requested entity tabs, their totals, and the shared search filters', () => {
    createFixture();

    expect(component.entities.map(entity => entity.key)).toEqual(['documento', 'protocollo']);
    expect(component.counts).toEqual({documento: 8, protocollo: 3});
    expect(counts).toHaveBeenCalledOnceWith(['documento', 'protocollo'], jasmine.any(Object), 'SEARCH');
    expect(component.activeMode?.title).toBe('Documenti');
    expect(component.activeFilters?.search).toEqual(filters.search);
    expect(component.activeFilters?.limit).toBe('10');
    expect(fixture.nativeElement.querySelectorAll('[role=\"tab\"]').length).toBe(2);
    expect(fixture.nativeElement.querySelector('sinergia-widget-entity')).not.toBeNull();
  });

  it('preserves the selected-folder scope in tab filters and entity totals', () => {
    const folderScope = {
      type: 'system',
      rsqlPF: 'folderScope',
      operator: '==',
      rsqlSF: {folderIds: ['folder-a', 'folder-b'], includeSubfolders: true},
      labelDataMultilingual: {it: 'Cartelle: A, B (con sottocartelle)', en: 'Folders: A, B (with subfolders)'}
    };
    const searchFilters = {
      ...filters,
      search: [...filters.search, folderScope]
    };
    savedResults = {entityKeys: ['protocollo', 'documento'], filters: searchFilters};

    createFixture();

    expect(counts).toHaveBeenCalledOnceWith(['documento', 'protocollo'], searchFilters, 'SEARCH');
    expect(component.activeFilters?.search).toEqual(searchFilters.search);
    expect((component.activeFilters?.search as any[]).find(filter => filter.rsqlPF === 'folderScope'))
      .toEqual(folderScope);
  });

  it('restores the selected entity and its pagination', () => {
    savedResults = {
      entityKeys: ['protocollo', 'documento'],
      filters,
      activeEntityKey: 'protocollo',
      entityPageStates: {protocollo: {pageIndex: 2, pageSize: 20}}
    };
    createFixture();

    expect(component.entities.map(entity => entity.key)).toEqual(['documento', 'protocollo']);
    expect(counts).toHaveBeenCalledOnceWith(['documento', 'protocollo'], jasmine.any(Object), 'SEARCH');
    expect(fixture.nativeElement.querySelectorAll('[role=\"tab\"]').length).toBe(2);
    expect(component.activeMode?.title).toBe('Protocolli');
    expect(component.activePageIndex).toBe(2);
    expect(component.activePageSize).toBe(20);
    expect(component.activeFilters?.limit).toBe('20');
  });

  it('saves the selected entity and current pagination for a later return', () => {
    savedResults = {entityKeys: ['protocollo', 'documento'], filters};
    createFixture();

    component.selectEntity(component.entities.find(entity => entity.key === 'protocollo'));
    component.savePageState({pageIndex: 3, pageSize: 50});

    expect(setCurrentStateProperty).toHaveBeenCalledWith('searchPageResults', jasmine.objectContaining({
      activeEntityKey: 'protocollo',
      entityPageStates: {protocollo: {pageIndex: 3, pageSize: 50}}
    }));
  });

  it('keeps the existing shared results list when the search page did not create tabs', () => {
    savedResults = null;
    createFixture();

    expect(component.isPageSearchResults).toBeFalse();
    expect(fixture.nativeElement.querySelector('.search-results__tabs')).toBeNull();
    expect(fixture.nativeElement.querySelector('sinergia-widget-entity')).not.toBeNull();
    expect(counts).not.toHaveBeenCalled();
  });

  it('recreates the entity table when changing tabs instead of retaining previous rows', () => {
    createFixture();
    const firstTable = fixture.debugElement.query(By.css('sinergia-widget-entity')).nativeElement;
    component.selectEntity(component.entities[1]);
    fixture.detectChanges();
    const secondTable = fixture.debugElement.query(By.css('sinergia-widget-entity')).nativeElement;
    expect(secondTable).not.toBe(firstTable);
    expect(component.activeMode?.entityName).toBe('protocollo');
    expect(component.activeFilters?.search).toEqual(filters.search);

    component.selectEntity(component.entities[0]);
    fixture.detectChanges();
    expect(fixture.debugElement.query(By.css('sinergia-widget-entity')).nativeElement).not.toBe(secondTable);
  });

  it('mostra il criterio di referenza e lo conserva al cambio di scheda', () => {
    savedResults = {
      entityKeys: ['protocollo', 'documento'], filters,
      referenceSummary: {entityLabel: {it: 'Uffici', en: 'Offices'}, criteria: [{it: 'Città contiene Roma', en: 'City contains Roma'}]}
    };
    createFixture();

    const chip = fixture.nativeElement.querySelector('.search-results__chip');
    expect(chip.textContent.trim()).toBe('Riferimento a Uffici: Città contiene Roma');
    component.selectEntity(component.entities[1]);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.search-results__chip')).not.toBeNull();
    expect(setCurrentStateProperty.calls.mostRecent().args[1].referenceSummary.entityLabel.it).toBe('Uffici');
  });

  it('senza criteri la referenza dice «qualsiasi istanza»; senza referenza non c’è alcun riquadro', () => {
    savedResults = {entityKeys: ['documento'], filters, referenceSummary: {entityLabel: {it: 'Uffici', en: 'Offices'}, criteria: []}};
    createFixture();
    expect(component.referenceChipText).toBe('Riferimento a Uffici: qualsiasi istanza');
  });

  it('nessun riquadro quando la ricerca non usa la referenza', () => {
    createFixture();
    expect(fixture.nativeElement.querySelector('.search-results__criteria')).toBeNull();
  });

  it('un codice di limite del server invita a restringere i criteri', () => {
    counts.and.returnValue(throwError(() => ({error: {message: 'REFERENCE_SEARCH_TOO_MANY_TARGETS'}})));
    createFixture();
    fixture.detectChanges();

    expect(component.countError).toBeTrue();
    expect(component.referenceLimitCode).toBe('REFERENCE_SEARCH_TOO_MANY_TARGETS');
    expect(fixture.nativeElement.querySelector('.search-results__limit').textContent).toContain('restringi i criteri');
  });

  it('un errore qualsiasi non viene scambiato per un limite', () => {
    counts.and.returnValue(throwError(() => ({error: {message: 'altro errore'}})));
    createFixture();

    expect(component.countError).toBeTrue();
    expect(component.referenceLimitCode).toBeNull();
    expect(fixture.nativeElement.querySelector('.search-results__limit')).toBeNull();
  });
});
