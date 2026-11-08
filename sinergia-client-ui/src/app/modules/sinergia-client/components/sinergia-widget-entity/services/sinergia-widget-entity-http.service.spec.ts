import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';

import { SinergiaWidgetEntityHttpService } from './sinergia-widget-entity-http.service';
import { SinergiaWidgetEntityPathService } from './sinergia-widget-entity-path.service';
import { SinergiaLocaleService } from '../../../../../services/sinergia-locale.service';
import { SinergiaClientService } from '../../../services';
import { SinergiaUtilitiesService } from '../../../../sinergia-common/services/sinergia-utilities.service';

import { IEntitysFilters } from '../../../../../models';

describe('SinergiaWidgetEntityHttpService', () => {
  let service: SinergiaWidgetEntityHttpService;
  let httpMock: HttpTestingController;

  const SEARCH_URL = '/test/search/paged';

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
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        SinergiaWidgetEntityHttpService,
        { provide: SinergiaWidgetEntityPathService, useValue: { getSearchPaged: () => SEARCH_URL } },
        { provide: SinergiaLocaleService, useValue: { getCurrentLanguage: () => 'it-IT' } },
        { provide: SinergiaClientService, useValue: {} },
        { provide: SinergiaUtilitiesService, useValue: { viewSnackBar: () => undefined } }
      ]
    });
    service = TestBed.inject(SinergiaWidgetEntityHttpService);
    httpMock = TestBed.inject(HttpTestingController);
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
});
