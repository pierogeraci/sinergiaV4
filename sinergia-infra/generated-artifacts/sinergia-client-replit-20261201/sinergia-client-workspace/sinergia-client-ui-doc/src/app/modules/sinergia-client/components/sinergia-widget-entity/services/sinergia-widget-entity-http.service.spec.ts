import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';

import {
  MultiActionFailedError,
  multiActionCollectionName,
  SinergiaWidgetEntityHttpService
} from './sinergia-widget-entity-http.service';
import { SinergiaWidgetEntityPathService } from './sinergia-widget-entity-path.service';
import { SinergiaLocaleService } from '../../../../../services/sinergia-locale.service';
import { SinergiaClientService } from '../../../services';
import { SinergiaUtilitiesService } from '../../../../sinergia-common/services/sinergia-utilities.service';

import { IEntitysFilters } from '../../../../../models';

describe('SinergiaWidgetEntityHttpService', () => {
  let service: SinergiaWidgetEntityHttpService;
  let httpMock: HttpTestingController;
  let viewSnackBarSpy: jasmine.Spy;

  const SEARCH_URL = '/test/search/paged';
  const ACTION_URL = '/test/actions';

  /**
   * Build the minimal filter object the widgets send to postSearchPaged.
   * @param search the raw (possibly grouped) filter list
   */
  const buildFilters = (search: any[]): IEntitysFilters => ({
    search,
    searchId: null,
    orderBy: null,
    type: null
  } as any as IEntitysFilters);

  beforeEach(() => {
    const utilities = jasmine.createSpyObj('SinergiaUtilitiesService', ['viewSnackBar']);
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        SinergiaWidgetEntityHttpService,
        { provide: SinergiaWidgetEntityPathService, useValue: {
          getSearchPaged: () => SEARCH_URL,
          getEntitiesAction: () => ACTION_URL
        } },
        { provide: SinergiaLocaleService, useValue: { getCurrentLanguage: () => 'it-IT' } },
        { provide: SinergiaClientService, useValue: {} },
        { provide: SinergiaUtilitiesService, useValue: utilities }
      ]
    });
    service = TestBed.inject(SinergiaWidgetEntityHttpService);
    httpMock = TestBed.inject(HttpTestingController);
    viewSnackBarSpy = utilities.viewSnackBar;
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('translates the "myItems" workplace widget filter into searchType MY_ITEMS', () => {
    service.postSearchPaged(buildFilters([
      [{ type: 'system', rsqlPF: 'widget', rsqlSF: 'myItems', operator: '==' }],
      'AND',
      []
    ]), 'myItems').subscribe();

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.body.searchType).toBe('MY_ITEMS');
    // the widget marker itself must not reach the engine as a SearchFilter
    expect(JSON.stringify(req.request.body.searchFilters || [])).not.toContain('widget');
    req.flush([]);
  });

  it('translates the "myFavoritesItems" workplace widget filter into searchType FAVORITES', () => {
    service.postSearchPaged(buildFilters([
      [{ type: 'system', rsqlPF: 'widget', rsqlSF: 'myFavoritesItems', operator: '==' }],
      'AND',
      []
    ]), 'myFavoritesItems').subscribe();

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.body.searchType).toBe('FAVORITES');
    req.flush([]);
  });

  it('leaves searchType unset for a widget with no scope of its own', () => {
    service.postSearchPaged(buildFilters([
      [{ type: 'system', rsqlPF: 'widget', rsqlSF: 'someOtherWidget', operator: '==' }]
    ]), 'someOtherWidget').subscribe();

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.body.searchType).toBeFalsy();
    req.flush([]);
  });

  it('keeps the explicit item-scope combobox working alongside the widget filter', () => {
    service.postSearchPaged(buildFilters([
      [{ type: 'system', rsqlPF: 'item', rsqlSF: '3', operator: '==' }]
    ]), 'searchResults').subscribe();

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.body.searchType).toBe('FAVORITES');
    req.flush([]);
  });

  it('still forwards real property filters together with the widget scope', () => {
    service.postSearchPaged(buildFilters([
      [{ type: 'system', rsqlPF: 'widget', rsqlSF: 'myItems', operator: '==' }],
      'AND',
      [{ type: 'custom', rsqlPF: 'titolo', rsqlSF: 'contratto', operator: '=*=' }]
    ]), 'myItems').subscribe();

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.body.searchType).toBe('MY_ITEMS');
    const sent = JSON.stringify(req.request.body);
    expect(sent).toContain('data.titolo');
    expect(sent).toContain('CONTAINS');
    req.flush([]);
  });

  it('sends folder bulk actions with their entity collection', () => {
    service.getEntitiesAction('ELIMINA', ['item-1', 'item-2'], 'documento', true).subscribe();

    const req = httpMock.expectOne(ACTION_URL);
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('actionName')).toBe('ELIMINA');
    expect(req.request.headers.get('collectionName')).toBe('documento');
    expect(req.request.headers.get('reportMultiActionOutcome')).toBe('true');
    expect(req.request.body).toEqual(['item-1', 'item-2']);
    req.flush({messageMultilingual: {it: 'Azione eseguita'}});
  });

  it('shows a warning with counts when a multi-action is partially successful', () => {
    let result: any;
    service.getEntitiesAction('APPROVA', ['item-1', 'item-2', 'item-3'], 'documento', true)
      .subscribe(value => result = value);

    const req = httpMock.expectOne(ACTION_URL);
    req.flush({
      messageMultilingual: {it: 'Azione completata solo in parte'},
      data: {status: 'PARTIAL', requestedCount: 3, succeededCount: 2, failedCount: 1, results: []}
    });

    expect(viewSnackBarSpy).toHaveBeenCalledWith('warning', {
      it: 'Azione completata solo in parte: aggiornati 2 di 3 record; 1 non aggiornati.',
      en: 'Action partially completed: 2 of 3 records updated; 1 not updated.'
    });
    expect(result.succeededCount).toBe(2);
  });

  it('shows an error and no success notice when all selected records fail', () => {
    service.getEntitiesAction('APPROVA', ['item-1', 'item-2'], 'documento', true).subscribe();

    const req = httpMock.expectOne(ACTION_URL);
    req.flush({
      messageMultilingual: {it: 'Azione non completata'},
      data: {status: 'FAILED', requestedCount: 2, succeededCount: 0, failedCount: 2, results: []}
    });

    expect(viewSnackBarSpy).toHaveBeenCalledOnceWith('error', {
      it: 'Azione non completata: nessuno dei 2 record è stato aggiornato.',
      en: 'Action failed: none of the 2 records were updated.'
    });
  });

  it('keeps the success notice when every selected record succeeds', () => {
    const message = {it: 'Operazione eseguita con successo', en: 'Operation completed successfully'};
    service.getEntitiesAction('APPROVA', ['item-1', 'item-2'], 'documento', true).subscribe();

    const req = httpMock.expectOne(ACTION_URL);
    req.flush({
      messageMultilingual: message,
      data: {status: 'COMPLETED', requestedCount: 2, succeededCount: 2, failedCount: 0, results: []}
    });

    expect(viewSnackBarSpy).toHaveBeenCalledOnceWith('done', message);
  });

  it('preserves the existing success notification outside opt-in multi-actions', () => {
    service.getEntitiesAction('APPROVA', ['item-1'], 'documento').subscribe();

    const req = httpMock.expectOne(ACTION_URL);
    const message = {it: 'Operazione eseguita con successo', en: 'Operation completed successfully'};
    req.flush({
      messageMultilingual: message,
      data: {status: 'FAILED', requestedCount: 1, succeededCount: 0, failedCount: 1, results: []}
    });

    expect(viewSnackBarSpy).toHaveBeenCalledOnceWith('done', message);
  });

  it('maps entity names to their Instances collection', () => {
    expect(multiActionCollectionName('document')).toBe('documentInstances');
    expect(multiActionCollectionName('documentInstances')).toBe('documentInstances');
    expect(multiActionCollectionName('  ')).toBeUndefined();
  });

  it('sends one multi-action per collection and aggregates the outcomes', () => {
    let result: any;
    service.runMultiAction('ELIMINA', [
      {id: 'a', entityName: 'document'},
      {id: 'b', entityName: 'fascicolo'},
      {id: 'c', entityName: 'document'}
    ]).subscribe(value => result = value);

    const reqs = httpMock.match(ACTION_URL);
    expect(reqs.length).toBe(2);
    const docs = reqs.find(r => r.request.headers.get('collectionName') === 'documentInstances')!;
    const folders = reqs.find(r => r.request.headers.get('collectionName') === 'fascicoloInstances')!;
    expect(docs.request.body).toEqual(['a', 'c']);
    expect(docs.request.headers.get('actionName')).toBe('ELIMINA');
    expect(docs.request.headers.get('reportMultiActionOutcome')).toBe('true');
    expect(folders.request.body).toEqual(['b']);
    docs.flush({data: {status: 'COMPLETED', requestedCount: 2, succeededCount: 2, failedCount: 0, results: [{}, {}]}});
    folders.flush({data: {status: 'FAILED', requestedCount: 1, succeededCount: 0, failedCount: 1, results: []}});

    expect(result.status).toBe('PARTIAL');
    expect(result.succeededCount).toBe(2);
    expect(result.failedCount).toBe(1);
    expect(viewSnackBarSpy).toHaveBeenCalledOnceWith('warning', jasmine.any(Object));
  });

  it('keeps the other groups when one collection call fails', () => {
    let result: any;
    service.runMultiAction('ELIMINA', [
      {id: 'a', entityName: 'document'},
      {id: 'b', entityName: 'fascicolo'}
    ]).subscribe(value => result = value);

    const reqs = httpMock.match(ACTION_URL);
    reqs.find(r => r.request.headers.get('collectionName') === 'documentInstances')!
      .flush({data: {status: 'COMPLETED', requestedCount: 1, succeededCount: 1, failedCount: 0, results: [{}]}});
    reqs.find(r => r.request.headers.get('collectionName') === 'fascicoloInstances')!
      .flush({}, {status: 500, statusText: 'Server Error'});

    expect(result.status).toBe('PARTIAL');
    expect(result.succeededCount).toBe(1);
  });

  it('errors and reports when no record was updated', () => {
    let error: any;
    service.runMultiAction('ELIMINA', [{id: 'a', entityName: 'document'}])
      .subscribe({error: err => error = err});

    httpMock.expectOne(ACTION_URL)
      .flush({data: {status: 'FAILED', requestedCount: 1, succeededCount: 0, failedCount: 1, results: []}});

    expect(error instanceof MultiActionFailedError).toBeTrue();
    expect(viewSnackBarSpy).toHaveBeenCalledOnceWith('error', jasmine.any(Object));
  });

  it('does not call the server when a record has no entity', () => {
    let error: any;
    service.runMultiAction('ELIMINA', [{id: 'a', entityName: ''}]).subscribe({error: err => error = err});

    httpMock.expectNone(ACTION_URL);
    expect(error).toBeTruthy();
    expect(viewSnackBarSpy).toHaveBeenCalledOnceWith('error', jasmine.any(Object));
  });

  it('keeps ordinary lists at ten rows and allows the explicit Home paginator size', () => {
    const ordinary = buildFilters([]);
    ordinary.limit = '100';
    service.postSearchPaged(ordinary, 'myItems').subscribe();
    const ordinaryRequest = httpMock.expectOne(SEARCH_URL);
    expect(ordinaryRequest.request.body.pageSize).toBe(10);
    ordinaryRequest.flush([]);

    const home = buildFilters([]);
    home.limit = '20';
    service.postSearchPaged(home, 'myItems', undefined, undefined, [], 20).subscribe();
    const homeRequest = httpMock.expectOne(SEARCH_URL);
    expect(homeRequest.request.body.pageSize).toBe(20);
    homeRequest.flush([]);
  });

  it('requests only aggregate counts for the recent-entity tabs', () => {
    const filters = [
      {fieldName: 'modificationUser', operationType: 'EQ', logicalCondition: 'AND_MANDATORY', value: 'luca'},
      {fieldName: 'modificationDate', operationType: 'GTE', logicalCondition: 'AND_MANDATORY', value: '2026-10-08T12:00:00.000Z'}
    ];
    let result: any;
    service.postEntitySearchCounts(['documento', 'protocollo'], filters, 'RECENT').subscribe(value => result = value);

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('collectionName')).toBe('documento');
    expect(req.request.body.countOnly).toBeTrue();
    expect(req.request.body.countScope).toBe('RECENT');
    expect(req.request.body.entityList).toEqual(['documento', 'protocollo']);
    expect(req.request.body.filters).toEqual(filters);
    expect(req.request.body.pageSize).toBe(1);
    req.flush({data: {documento: 17, protocollo: 4}});

    expect(result).toEqual({documento: 17, protocollo: 4});
  });

  it('normalizes search-page filters before requesting count-only entity totals', () => {
    const parameters: any = {
      limit: '10',
      search: [{type: 'general', rsqlPF: 'general', rsqlSF: 'protocollo'}]
    };
    let result: any;
    service.postEntitySearchCounts(['documento', 'protocollo'], parameters, 'SEARCH').subscribe(value => result = value);

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.body.countOnly).toBeTrue();
    expect(req.request.body.countScope).toBe('SEARCH');
    expect(req.request.body.pageSize).toBe(1);
    expect(req.request.body.entityList).toEqual(['documento', 'protocollo']);
    expect(req.request.body.filters).toEqual([{
      fieldName: 'sinergiaGeneralSearch',
      operationType: 'EQ',
      logicalCondition: 'AND',
      value: 'protocollo'
    }]);
    req.flush({data: {documento: 8, protocollo: 3}});
    expect(result).toEqual({documento: 8, protocollo: 3});
  });

  it('sends the folder scope of the search page as a mandatory engine filter, even if malformed', () => {
    for (const scope of [{folderIds: ['a1'], includeSubfolders: true}, {folderIds: [], includeSubfolders: 'x'}]) {
      service.postEntitySearchCounts(['documento'], {
        limit: '10',
        search: [{type: 'system', rsqlPF: 'folderScope', rsqlSF: scope}]
      } as any, 'SEARCH').subscribe();
      const req = httpMock.expectOne(SEARCH_URL);
      expect(req.request.body.filters).toEqual([{
        fieldName: 'sinergiaFolderScope',
        operationType: 'EQ',
        logicalCondition: 'AND_MANDATORY',
        value: scope
      }]);
      req.flush({data: {documento: 0}});
    }
  });

  it('adds fixed homepage filters without changing the stored UI search filters', () => {
    const fixedFilters = [
      {
        fieldName: 'modificationUser',
        operationType: 'EQ',
        logicalCondition: 'AND_MANDATORY',
        value: 'luca'
      },
      {
        fieldName: 'modificationDate',
        operationType: 'GTE',
        logicalCondition: 'AND_MANDATORY',
        value: '2026-10-01T00:00:00.000Z'
      }
    ];
    const parameters = buildFilters([]);

    service.postSearchPaged(parameters, 'documento', undefined, undefined, fixedFilters).subscribe();

    const req = httpMock.expectOne(SEARCH_URL);
    expect(req.request.body.filters).toEqual(fixedFilters);
    expect(parameters.search).toEqual([]);
    req.flush([]);
  });
});
