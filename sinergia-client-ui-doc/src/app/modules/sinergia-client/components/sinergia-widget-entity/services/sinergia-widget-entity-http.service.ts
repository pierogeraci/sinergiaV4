import {Injectable} from '@angular/core';
import {HttpClient, HttpHeaders} from '@angular/common/http';
import {forkJoin, Observable, of, throwError} from 'rxjs';
import {catchError, map} from 'rxjs/operators';
import {buildDatePresetFilters} from './search-date-presets.util';
import {LookupSearchContext, lookupSearchFilters} from './lookup-search-filters.util';

// service
import {SinergiaWidgetEntityPathService} from './sinergia-widget-entity-path.service';
import {SinergiaLocaleService} from '../../../../../services/sinergia-locale.service';
import {SinergiaClientService} from '../../../services';

// models
import {IConfigProperty, IEntitysFilters, IFilter, IResultResponse} from '../../../../../models';
import {SinergiaUtilitiesService} from '../../../../sinergia-common/services/sinergia-utilities.service';
import {PAGE_STEP} from '../../../../../config/config';

const AUDIT_FIELDS = ['creationDate', 'modificationDate', 'creationUser', 'modificationUser'];

export type SearchCountScope = 'RECENT' | 'SEARCH';

/** Record su cui eseguire un'azione multipla: id dell'item e nome dell'entità a cui appartiene. */
export interface IMultiActionTarget {
  id: string;
  entityName: string;
}

/** Esito aggregato di un'azione multipla, anche quando coinvolge più tipi di entità. */
export interface IMultiActionOutcome {
  status: 'COMPLETED' | 'PARTIAL' | 'FAILED';
  requestedCount: number;
  succeededCount: number;
  failedCount: number;
  results: any[];
}

/** Errore emesso quando nessun record dell'azione multipla è stato aggiornato. */
export class MultiActionFailedError extends Error {
  constructor(public readonly outcome: IMultiActionOutcome) {
    super('Multi action failed');
  }
}

/** Gli item vivono nella collection `<entità>Instances`: mai il solo nome dell'entità. */
export function multiActionCollectionName(entityName?: string | null): string | undefined {
  const name = String(entityName ?? '').trim();
  if (!name) {
    return undefined;
  }
  return name.endsWith('Instances') ? name : `${name}Instances`;
}

@Injectable()
export class SinergiaWidgetEntityHttpService {

  /**
   * Rest services of Widget-Entity
   * @constructor
   * @param {HttpClient} http
   * @param {SinergiaWidgetEntityPathService} zwEntityPathSrv
   * @param {SinergiaLocaleService} zLocaleSrv
   * @param {SinergiaClientService} zClientSrv
   * @param {SinergiaUtilitiesService} _zUtilitiesSrv
   */
  constructor(private http: HttpClient,
              private zwEntityPathSrv: SinergiaWidgetEntityPathService,
              private zLocaleSrv: SinergiaLocaleService,
              private zClientSrv: SinergiaClientService,
              private _zUtilitiesSrv: SinergiaUtilitiesService) {
  }

  /** Method that makes the rest call to read the items according to the filters passed
   * @param {IEntitysFilters} parameters
   * @param {string} collectionName
   * @param {string} parentId - id of the folder selected in the folder tree: restricts the
   *                            result to that folder's direct content (folder entities only)
   * @returns {Observable<any>} Observable del rest di postSearchPaged
   */
  postSearchPaged(parameters: IEntitysFilters, collectionName?: string, parentId?: string,
                  lookupContext?: LookupSearchContext, additionalFilters: any[] = [],
                  requestedPageSize?: number,
                  requestOptions: {countOnly?: boolean; countScope?: SearchCountScope; entityList?: string[]} = {}): Observable<any> {
    // Anche criteri ripristinati rispettano il passo corrente; la Home può chiedere
    // una dimensione diversa per la propria paginazione esplicita.
    const pageSize = requestOptions.countOnly ? 1 :
      ([10, 20, 50, 100].includes(requestedPageSize) ? requestedPageSize : PAGE_STEP);
    parameters = {...parameters, limit: String(pageSize)};
    // get path
    const url = this.zwEntityPathSrv.getSearchPaged();

    let filters = [];
    // add params to the header
    let headers = new HttpHeaders();
    for (let [key, value] of Object.entries(parameters)) {
      if (key === 'search') {
        filters = parameters.search;
      } else {
        if (value == null) {
          continue;
        }
        headers = headers.append(key, value);
      }
    }

    // add collectionName header (required by the backend)
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }

    // Collected while sanitizing: multi-entity global search support
    const entityList: string[] = [];
    let searchType: string | null = null;

    // Flatten and sanitize filters before sending to the backend.
    // The Angular model allows IFilter[][] (grouped arrays) and mixes:
    //   - string literals like "AND" / "OR" as logical-operator separators
    //   - RSQL-format objects (with rsqlPF/rsqlSF/operator fields) representing
    //     system/sidebar filters that are NOT compatible with the engine's SearchFilter
    //     schema (which requires fieldName/operationType/logicalCondition/value).
    // Only objects that carry a non-null "fieldName" are valid SearchFilter DTOs;
    // everything else is dropped before sending to the backend to prevent NPE on
    // SearchFilter.getFieldName().equals(...) in ItemService.
    // The free-text search box produces a "generalEntity" RSQL-style filter:
    // translate it into the engine's "sinergiaGeneralSearch" SearchFilter instead of dropping it.
    const toSearchFilter = (f: any): any | null => {
      if (f === null || typeof f !== 'object') {
        return null; // string separators ("AND"/"OR")
      }
      if (f.fieldName != null) {
        return f; // already a valid SearchFilter DTO
      }
      // Global-search system filters (produced by sinergia-search-input / advanced search)
      if (f.type === 'system' && typeof f.rsqlPF === 'string') {
        // entity selection group -> engine entityList (multi-collection Mongo search)
        if (f.rsqlPF === 'entity' && typeof f.rsqlSF === 'string' && f.rsqlSF !== '' && f.rsqlSF !== '0') {
          if (entityList.indexOf(f.rsqlSF) === -1) {
            entityList.push(f.rsqlSF);
          }
          return null;
        }
        // item scope combobox: 0=all, 1=my items, 2=team items, 3=favorites
        if (f.rsqlPF === 'item' && typeof f.rsqlSF === 'string') {
          const stMap: { [k: string]: string } = {'1': 'MY_ITEMS', '2': 'OTHER_ITEMS', '3': 'FAVORITES'};
          searchType = stMap[f.rsqlSF] || null;
          return null;
        }
        // workplace system widgets: the box itself defines the scope of the search.
        // Without this translation the engine falls back to SearchType.NORMAL and the
        // "Miei item" / "Preferiti" boxes would list every accessible item instead.
        if (f.rsqlPF === 'widget' && typeof f.rsqlSF === 'string') {
          const widgetMap: { [k: string]: string } = {
            myItems: 'MY_ITEMS',
            myFavoritesItems: 'FAVORITES'
          };
          searchType = widgetMap[f.rsqlSF] || searchType;
          return null;
        }
        // workflow state: rsqlSF 'true' = ended (Completed/Aborted), 'false' = active (not ended).
        // Items with no taskSummary are treated as active by MongoDB's NIN semantics (field absent → not in list).
        if (f.rsqlPF === 'workflow_ended') {
          const ended = String(f.rsqlSF) === 'true';
          return {
            fieldName: 'taskSummary.status',
            operationType: ended ? 'IN' : 'NIN',
            logicalCondition: 'AND',
            value: ['Completed', 'Aborted']
          };
        }
        // folder scope of the search page: rsqlSF = {folderIds: string[], includeSubfolders: boolean}.
        // The value is forwarded as-is, even if malformed: the engine rejects an invalid scope
        // (fail-closed), whereas dropping it here would silently search every folder.
        if (f.rsqlPF === 'folderScope') {
          return {
            fieldName: 'sinergiaFolderScope',
            operationType: 'EQ',
            logicalCondition: 'AND_MANDATORY',
            value: f.rsqlSF
          };
        }
        // search by reference of the search page: rsqlSF = {entityName, criteria}. As for the folder
        // scope the value is forwarded as-is: the engine validates it and rejects what is not allowed.
        if (f.rsqlPF === 'referenceSearch') {
          return {
            fieldName: 'sinergiaReferenceSearch',
            operationType: 'EQ',
            logicalCondition: 'AND',
            value: f.rsqlSF
          };
        }
        // date comboboxes / custom ranges on creationDate & lastModified
        if (f.rsqlPF === 'creationDate' || f.rsqlPF === 'lastModified') {
          const fieldName = f.rsqlPF === 'lastModified' ? 'modificationDate' : 'creationDate';
          if (f.rsqlSF === 'ANY') {
            return null;
          }
          if (f.rsqlSF === 'TODAY' || f.rsqlSF === 'YESTERDAY' || f.rsqlSF === 'LASTWEEK') {
            const presetFilters = buildDatePresetFilters(f.rsqlSF, fieldName);
            return presetFilters.length === 1 ? presetFilters[0] : presetFilters;
          }
          // custom range: operator =ge= / =le= with a date value
          const rangeOp = f.operator === '=ge=' ? 'GTE' : (f.operator === '=le=' ? 'LTE' : null);
          if (rangeOp && f.rsqlSF) {
            const d = new Date(f.rsqlSF as string);
            if (!isNaN(d.getTime())) {
              if (rangeOp === 'LTE') {
                d.setHours(23, 59, 59, 999); // include the whole "to" day
              }
              return {fieldName, operationType: rangeOp, logicalCondition: 'AND', value: d.toISOString()};
            }
          }
          return null;
        }
      }
      // free-text from the global search input ("general"; TAG/ASSET variants search the same text)
      if (f.type === 'general' && typeof f.rsqlSF === 'string' && f.rsqlSF.trim() !== '' && f.rsqlPF === 'general') {
        return {
          fieldName: 'sinergiaGeneralSearch',
          operationType: 'EQ',
          logicalCondition: 'AND',
          value: f.rsqlSF.trim()
        };
      }
      // TAG filter: backend queries tagInstances for tags whose name contains the text,
      // then returns only items linked to those tags (IN filter on _id).
      if (f.type === 'general' && f.rsqlPF === 'generalTAG' &&
          typeof f.rsqlSF === 'string' && f.rsqlSF.trim() !== '') {
        return {
          fieldName: 'sinergiaTagSearch',
          operationType: 'EQ',
          logicalCondition: 'AND',
          value: f.rsqlSF.trim()
        };
      }
      // ASSET filter: backend searches only in the entity's structured-property string fields
      // (file names, extensions, and other asset sub-document properties) rather than all
      // searchable properties, producing a narrower, asset-specific result set.
      if (f.type === 'general' && f.rsqlPF === 'generalASSET' &&
          typeof f.rsqlSF === 'string' && f.rsqlSF.trim() !== '') {
        return {
          fieldName: 'sinergiaAssetSearch',
          operationType: 'EQ',
          logicalCondition: 'AND',
          value: f.rsqlSF.trim()
        };
      }
      if (f.type === 'generalEntity' && typeof f.rsqlSF === 'string' && f.rsqlSF.trim() !== '') {
        return {
          fieldName: 'sinergiaGeneralSearch',
          operationType: 'EQ',
          logicalCondition: 'AND',
          value: f.rsqlSF.trim()
        };
      }
      // Sidebar/custom property filters: RSQL operator on a specific property.
      // Skip system-level filters (e.g. rsqlPF === 'entity': the entity selection is
      // already conveyed via the collectionName header / entityList).
      if ((f.type === 'base' || f.type === 'custom') &&
          typeof f.rsqlPF === 'string' && f.rsqlPF !== '' && f.rsqlPF !== 'entity' &&
          f.rsqlSF !== undefined && f.rsqlSF !== null && f.rsqlSF !== '') {
        const opMap: { [rsql: string]: string } = {
          '==': 'EQ',
          '!=': 'NE',
          '=gt=': 'GT',
          '=ge=': 'GTE',
          '=lt=': 'LT',
          '=le=': 'LTE',
          '=*=': 'CONTAINS'
        };
        const operationType = Array.isArray(f.rsqlSF) ? 'IN' : opMap[f.operator];
        if (operationType) {
          return {
            fieldName: (AUDIT_FIELDS.includes(f.rsqlPF) ? '' : 'data.') + f.rsqlPF, // item properties live under "data."; audit fields are top-level
            operationType,
            logicalCondition: 'AND',
            value: f.rsqlSF
          };
        }
      }
      // RSQL-format UI-model objects not compatible with the engine schema
      return null;
    };

    const flattenInput = (items: any[]): any[] => items.reduce((acc: any[], item: any) =>
      acc.concat(Array.isArray(item) ? flattenInput(item) : [item]), []);

    let lookupFilters: any[];
    if (lookupContext) {
      if (!lookupContext.entityType || !lookupContext.propertyName) {
        return throwError(() => new Error('Missing lookup context'));
      }
      try {
        lookupFilters = lookupSearchFilters(filters as any[], toSearchFilter);
      } catch (error) {
        return throwError(() => error);
      }
    }
    const flatFilters = lookupContext ? [] : flattenInput(filters as any[]).reduce((acc: any[], item: any) => {
      const mapped = toSearchFilter(item);
      if (mapped === null) {
        return acc;
      }
      return acc.concat(Array.isArray(mapped) ? mapped : [mapped]);
    }, []);

    // Folder hierarchy: when a folder is selected in the tree panel the list must show that
    // folder's direct content. The engine expands 'sinergiaParentSearch' into a filter on the
    // item's parent and widens the search to every entity that can live inside a folder,
    // so the filter is added here instead of being modelled as a sidebar/property filter.
    // Checked against null/undefined, not truthiness: an empty id means "a folder is selected
    // but its id is unusable", and it must reach the engine to be rejected there (fail-closed)
    // instead of silently turning into "no folder filter", i.e. the whole list.
    if (parentId !== null && parentId !== undefined) {
      flatFilters.push({
        fieldName: 'sinergiaParentSearch',
        operationType: 'EQ',
        logicalCondition: 'AND',
        value: parentId
      });
    }

    // Home feeds can add server-enforced scope filters without writing temporary
    // searches into the user's saved filters for the regular entity page.
    flatFilters.push(...additionalFilters);

    // Engine-native search reads pagination from JSON, not the legacy headers.
    const body: any = {
      filters: flatFilters,
      pageNumber: Math.floor(Math.max(0, Number(parameters.offset) || 0) / pageSize),
      pageSize
    };
    if (parameters.orderBy && parameters.type) {
      body.sortOrder = {
        fieldName: AUDIT_FIELDS.includes(parameters.orderBy) ?
          parameters.orderBy : 'data.' + parameters.orderBy,
        direction: parameters.type
      };
    }
    if (lookupContext) {
      body.lookupContext = {...lookupContext, filters: lookupFilters};
      if (parameters.orderBy && parameters.type) {
        body.sortOrder = {
          fieldName: AUDIT_FIELDS.includes(parameters.orderBy) ?
            parameters.orderBy : 'data.' + parameters.orderBy,
          direction: parameters.type
        };
      }
    }
    if (!lookupContext && requestOptions.entityList?.length) {
      body.entityList = requestOptions.entityList;
    } else if (!lookupContext && entityList.length > 0) {
      body.entityList = entityList; // multi-entity global search: overrides collectionName on the engine
    }
    if (searchType) {
      body.searchType = searchType;
    }
    if (requestOptions.countOnly) {
      body.countOnly = true;
      body.countScope = requestOptions.countScope;
    }

    return this.http.post<any>(url, body, {headers})
      .pipe(
        map((response: IResultResponse) => {
          // Two backend contracts exist:
          //  - JCR flow: data = { searchId } -> caller continues with count/paged by searchId
          //  - engine-native flow: data = direct list of items (no searchId)
          // Return data as-is; the caller distinguishes by presence of searchId.
          return response ? response.data : null;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /**
   * Count matching records for several entity tabs without returning item rows.
   * `scope` tells the engine which list is counted: the Home "recently modified by me" list
   * (strict user/date scope) or the global search results (the caller's own filters).
   */
  postEntitySearchCounts(entityNames: string[], filters: any[] | IEntitysFilters,
                         scope: SearchCountScope): Observable<{[entityName: string]: number}> {
    if (!Array.isArray(entityNames) || entityNames.length === 0) {
      return throwError(() => new Error('At least one entity is required for search counts'));
    }
    if (scope !== 'RECENT' && scope !== 'SEARCH') {
      return throwError(() => new Error('A count scope is required for search counts'));
    }
    const parameters: IEntitysFilters = Array.isArray(filters)
      ? {limit: '1', offset: '0', orderBy: 'modificationDate', type: 'DESC', search: filters} as IEntitysFilters
      : {...filters, limit: '1'};
    return this.postSearchPaged(parameters, entityNames[0], undefined, undefined, [], 1, {
      countOnly: true,
      countScope: scope,
      entityList: entityNames
    })
      .pipe(
        map((response: any) =>
          response && typeof response === 'object' ? response : {}),
        catchError(err => throwError(err))
      );
  }

  /** Method that makes the rest call to read the count according to the filters passed
   * @param {string} searchId
   * @returns {Observable<any>} Observable del rest di getSearchCount
   */
  getSearchCount(searchId: string): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getSearchCount();
    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('searchId', searchId);

    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /** Method that makes the rest call to read the count according to the filters passed
   * @param {string} searchId
   * @returns {Observable<any>} Observable del rest di getSearchPaged
   */
  getSearchPaged(searchId: string): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getSearchPaged();
    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('searchId', searchId);

    return this.http.get<any>(url, {headers})
      .pipe(
        map((response: IResultResponse) => {
          return response.data;
        }),
        catchError(err => {
          return throwError(err);
        })
      );
  }

  /**
   * Call wsRest for execute action from item list
   * @param {string[]} actionName
   * @param {string} jcrUUID
   * @returns {Observable<any>} Observable del rest di getEntitiesAction
   */
  getEntitiesAction(actionName: string, jcrUUID: string[], collectionName?: string,
                    reportMultiActionOutcome = false): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getEntitiesAction();

    // add params to the header
    let headers = new HttpHeaders();
    headers = headers.append('actionName', actionName);
    if (collectionName) {
      headers = headers.append('collectionName', collectionName);
    }
    if (reportMultiActionOutcome) {
      headers = headers.append('reportMultiActionOutcome', 'true');
    }

    return this.http.post<any>(url, jcrUUID, {headers})
      .pipe(
        map((response: IResultResponse) => {
          if (reportMultiActionOutcome && response?.data?.status) {
            const requested = Number(response.data.requestedCount) || jcrUUID.length;
            const succeeded = Number(response.data.succeededCount) || 0;
            const failed = Number(response.data.failedCount) || Math.max(0, requested - succeeded);
            if (response.data.status === 'PARTIAL') {
              this._zUtilitiesSrv.viewSnackBar('warning', {
                it: `Azione completata solo in parte: aggiornati ${succeeded} di ${requested} record; ${failed} non aggiornati.`,
                en: `Action partially completed: ${succeeded} of ${requested} records updated; ${failed} not updated.`
              });
              return response.data;
            }
            if (response.data.status === 'FAILED') {
              this._zUtilitiesSrv.viewSnackBar('error', {
                it: `Azione non completata: nessuno dei ${requested} record è stato aggiornato.`,
                en: `Action failed: none of the ${requested} records were updated.`
              });
              return response.data;
            }
          }
          if (!!response.messageMultilingual) {
            this._zUtilitiesSrv.viewSnackBar('done', response.messageMultilingual);
          }
          return reportMultiActionOutcome ? response?.data : undefined;
        }),
        catchError(err => {
          if (!!err?.error?.messageMultilingual &&
              !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }

  /**
   * Esegue un'azione su più record, anche di entità diverse (es. risultati di ricerca).
   * I record sono raggruppati per collection, perché il server legge gli item da una sola
   * collection per chiamata; gli esiti dei gruppi vengono sommati in un unico riepilogo e
   * l'utente riceve un solo messaggio coerente con l'esito reale.
   * Se un record non ha l'entità di appartenenza la richiesta non parte affatto: inviarla
   * con una collection indovinata farebbe fallire o colpire i record sbagliati.
   * Emette errore (MultiActionFailedError) quando nessun record è stato aggiornato.
   */
  runMultiAction(actionName: string, targets: IMultiActionTarget[]): Observable<IMultiActionOutcome> {
    const groups = new Map<string, string[]>();
    for (const target of targets || []) {
      const collectionName = multiActionCollectionName(target?.entityName);
      if (!target?.id || !collectionName) {
        const message = {
          it: 'Azione non eseguita: impossibile determinare il tipo di uno o più record selezionati.',
          en: 'Action not executed: the type of one or more selected records could not be determined.'
        };
        this._zUtilitiesSrv.viewSnackBar('error', message);
        return throwError(() => new Error(message.en));
      }
      const ids = groups.get(collectionName) || [];
      if (!ids.includes(target.id)) {
        ids.push(target.id);
      }
      groups.set(collectionName, ids);
    }
    if (!groups.size) {
      return throwError(() => new Error('No records selected'));
    }

    const url = this.zwEntityPathSrv.getEntitiesAction();
    const calls = Array.from(groups.entries()).map(([collectionName, ids]) => {
      const headers = new HttpHeaders()
        .append('actionName', actionName)
        .append('collectionName', collectionName)
        .append('reportMultiActionOutcome', 'true');
      return this.http.post<IResultResponse>(url, ids, {headers}).pipe(
        map(response => this.toGroupOutcome(response, ids.length)),
        // Un gruppo in errore non deve far perdere l'esito degli altri gruppi già eseguiti.
        catchError(err => of({
          requestedCount: ids.length, succeededCount: 0, failedCount: ids.length,
          results: [] as any[], message: undefined, errorMessage: err?.error?.messageMultilingual
        }))
      );
    });

    return forkJoin(calls).pipe(
      map(groupOutcomes => {
        const outcome: IMultiActionOutcome = {
          status: 'COMPLETED', requestedCount: 0, succeededCount: 0, failedCount: 0, results: []
        };
        for (const group of groupOutcomes) {
          outcome.requestedCount += group.requestedCount;
          outcome.succeededCount += group.succeededCount;
          outcome.failedCount += group.failedCount;
          outcome.results.push(...group.results);
        }
        outcome.status = outcome.succeededCount === 0 ? 'FAILED'
          : outcome.failedCount > 0 ? 'PARTIAL' : 'COMPLETED';

        if (outcome.status === 'COMPLETED') {
          this._zUtilitiesSrv.viewSnackBar('done', groupOutcomes.find(g => !!g.message)?.message || {
            it: 'Operazione eseguita con successo', en: 'Operation completed successfully'
          });
          return outcome;
        }
        if (outcome.status === 'PARTIAL') {
          this._zUtilitiesSrv.viewSnackBar('warning', {
            it: `Azione completata solo in parte: aggiornati ${outcome.succeededCount} di ${outcome.requestedCount} record; ${outcome.failedCount} non aggiornati.`,
            en: `Action partially completed: ${outcome.succeededCount} of ${outcome.requestedCount} records updated; ${outcome.failedCount} not updated.`
          });
          return outcome;
        }
        // Se il server ha spiegato il motivo (es. permesso negato) è più utile del conteggio.
        const serverMessage = groupOutcomes.length === 1 ? groupOutcomes[0].errorMessage : undefined;
        this._zUtilitiesSrv.viewSnackBar('error',
          serverMessage && serverMessage[this.zLocaleSrv.getCurrentLanguage()] ? serverMessage : {
            it: `Azione non completata: nessuno dei ${outcome.requestedCount} record è stato aggiornato.`,
            en: `Action failed: none of the ${outcome.requestedCount} records were updated.`
          });
        throw new MultiActionFailedError(outcome);
      })
    );
  }

  /** Riepilogo di una chiamata: conteggi del server, o ricavati dai risultati se mancanti. */
  private toGroupOutcome(response: IResultResponse, requested: number): {
    requestedCount: number; succeededCount: number; failedCount: number; results: any[];
    message: any; errorMessage: any;
  } {
    const data: any = response?.data;
    const results: any[] = Array.isArray(data?.results) ? data.results : Array.isArray(data) ? data : [];
    const requestedCount = Math.max(requested, Number(data?.requestedCount) || 0);
    const succeededCount = Math.min(requestedCount,
      Number.isFinite(Number(data?.succeededCount)) && data?.succeededCount != null
        ? Number(data.succeededCount) : results.length);
    return {
      requestedCount,
      succeededCount,
      failedCount: requestedCount - succeededCount,
      results,
      message: response?.messageMultilingual,
      errorMessage: undefined
    };
  }

  /**
   * Call wsRest for send table configuration
   * @param {IConfigProperty[]} payload
   * @param {string} entityType
   * @returns {Observable<any>} Observable del rest di getConfigProperties
   */
  getConfigProperties(payload: IConfigProperty[], entityType: string): Observable<any> {
    // get path
    const url = this.zwEntityPathSrv.getConfigProperties();

    let headers = new HttpHeaders();
    headers = headers.append('entityType', entityType);

    return this.http.post<any>(url, payload, {headers})
      .pipe(
        catchError(err => {
          if (!!err.error.messageMultilingual && !!err.error.messageMultilingual[this.zLocaleSrv.getCurrentLanguage()]) {
            this._zUtilitiesSrv.viewSnackBar('error', err.error.messageMultilingual);
          }
          return throwError(err);
        })
      );
  }
}
