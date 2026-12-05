import {Component, OnDestroy, OnInit} from '@angular/core';
import {Subscription} from 'rxjs';
import {cloneDeep} from 'lodash';

import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaWidgetEntityHttpService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';
import {IEntity, IEntitysFilters, IMultilingual, IUncleanMode, ISearchPageResultsState} from '../../../../models';
import {PAGE_STEP} from '../../../../config/config';

@Component({
  selector: 'sinergia-search-results',
  templateUrl: './sinergia-search-results.component.html',
  styleUrls: ['./sinergia-search-results.component.scss']
})
export class SinergiaSearchResultsComponent implements OnInit, OnDestroy {
  isPageSearchResults = false;
  entities: IEntity[] = [];
  activeEntity: IEntity | null = null;
  activeMode: IUncleanMode | null = null;
  activeFilters: IEntitysFilters | null = null;
  activePageIndex = 0;
  activePageSize = PAGE_STEP;
  counts: {[entityName: string]: number | null} = {};
  countsLoading = false;
  countError = false;
  /** Codice di limite della ricerca per referenza (REFERENCE_SEARCH_*) se il server ha rifiutato la richiesta. */
  referenceLimitCode: string | null = null;
  referenceSummary: {entityLabel: IMultilingual; criteria: IMultilingual[]} | null = null;
  language: string;

  private filters: IEntitysFilters | null = null;
  private pageResults: ISearchPageResultsState | null = null;
  private countSubscription?: Subscription;

  constructor(private store: SinergiaStoreService,
              private locale: SinergiaLocaleService,
              private entityHttp: SinergiaWidgetEntityHttpService) {
    this.language = this.locale.getCurrentLanguage();
  }

  ngOnInit(): void {
    const pageResults = this.store.getCurrentStateProperty('searchPageResults') as ISearchPageResultsState | null;
    if (!pageResults || !Array.isArray(pageResults.entityKeys) || !pageResults.filters) {
      return;
    }

    this.isPageSearchResults = true;
    this.referenceSummary = pageResults.referenceSummary ?? null;
    this.pageResults = cloneDeep(pageResults);
    this.filters = cloneDeep(pageResults.filters);
    const catalog: IEntity[] = this.store.getClientInitConfig('entities') || [];
    const searchable: IEntity[] = this.store.getClientInitConfig('searchableEntities') || [];
    const searchableKeys = new Set(searchable.map(entity => entity.key));
    const requestedKeys = new Set(pageResults.entityKeys);
    this.entities = catalog.filter(entity =>
      requestedKeys.has(entity.key) &&
      entity.sinergiaFolder !== true &&
      this.store.getEntityConfig(entity.key)?.sinergiaFolder !== true &&
      (searchableKeys.size === 0 || searchableKeys.has(entity.key))
    ).sort((a, b) => this.getEntityPluralLabel(a).localeCompare(this.getEntityPluralLabel(b), this.language));

    this.counts = Object.fromEntries(this.entities.map(entity => [entity.key, null]));
    if (this.entities.length === 0) {
      return;
    }

    const savedEntity = this.entities.find(entity => entity.key === pageResults.activeEntityKey);
    this.selectEntity(savedEntity || this.entities[0]);
    this.loadCounts();
  }

  ngOnDestroy(): void {
    this.countSubscription?.unsubscribe();
  }

  selectEntity(entity: IEntity): void {
    if (this.activeEntity?.key === entity.key || !this.filters) {
      return;
    }

    this.activeEntity = entity;
    const config = this.store.getEntityConfig(entity.key);
    this.activeMode = {
      entityName: entity.key,
      color: config?.color || '',
      icon: config?.icon || 'description',
      title: this.getEntityPluralLabel(entity),
      subtitle: ''
    };
    const pageState = this.pageResults?.entityPageStates?.[entity.key];
    this.activePageIndex = Number.isInteger(pageState?.pageIndex) && pageState.pageIndex >= 0
      ? pageState.pageIndex
      : 0;
    this.activePageSize = [10, 20, 50, 100].includes(pageState?.pageSize) ? pageState.pageSize : PAGE_STEP;
    this.activeFilters = cloneDeep(this.filters);
    this.activeFilters.limit = String(this.activePageSize);
    this.activeFilters.offset = '0';
    this.persistPageResults({activeEntityKey: entity.key});
  }

  savePageState(state: {pageIndex: number; pageSize: number}): void {
    if (!this.activeEntity || !Number.isInteger(state?.pageIndex) || state.pageIndex < 0 ||
        ![10, 20, 50, 100].includes(state.pageSize)) {
      return;
    }
    this.activePageIndex = state.pageIndex;
    this.activePageSize = state.pageSize;
    this.persistPageResults({
      activeEntityKey: this.activeEntity.key,
      entityPageStates: {
        ...this.pageResults?.entityPageStates,
        [this.activeEntity.key]: state
      }
    });
  }

  private persistPageResults(update: Partial<ISearchPageResultsState>): void {
    if (!this.pageResults) {
      return;
    }
    this.pageResults = {...this.pageResults, ...update};
    this.store.setCurrentStateProperty('searchPageResults', cloneDeep(this.pageResults));
  }

  getEntityPluralLabel(entity: IEntity): string {
    const baseLanguage = (this.language || 'it').split('-')[0];
    return entity.labelMultilingual?.[this.language] ??
      entity.labelMultilingual?.[baseLanguage] ??
      entity.labelMultilingual?.it ??
      entity.key;
  }

  private text(label: IMultilingual | undefined): string {
    return label?.[(this.language || 'it').split('-')[0]] ?? label?.it ?? '';
  }

  /** Testo del criterio di referenza mostrato sopra i risultati. */
  get referenceChipText(): string {
    if (!this.referenceSummary) {
      return '';
    }
    const english = this.language.startsWith('en');
    const criteria = this.referenceSummary.criteria.map(c => this.text(c)).join('; ');
    return (english ? 'Reference to ' : 'Riferimento a ') + this.text(this.referenceSummary.entityLabel) + ': ' +
      (criteria || (english ? 'any instance' : 'qualsiasi istanza'));
  }

  get referenceLimitMessage(): string {
    const english = this.language.startsWith('en');
    return english ?
      'Too many results to count for this reference search: narrow the criteria of the referenced entity.' :
      'La ricerca per referenza coinvolge troppi elementi: restringi i criteri dell’entità referenziata.';
  }

  hasCount(entityName: string): boolean {
    return Object.prototype.hasOwnProperty.call(this.counts, entityName);
  }

  private loadCounts(): void {
    const entityNames = this.entities.map(entity => entity.key);
    if (!this.filters || entityNames.length === 0) {
      return;
    }

    this.countsLoading = true;
    this.countError = false;
    this.countSubscription = this.entityHttp.postEntitySearchCounts(entityNames, this.filters, 'SEARCH')
      .subscribe({
        next: values => {
          this.countsLoading = false;
          for (const entityName of entityNames) {
            const count = Number(values?.[entityName]);
            this.counts[entityName] = Number.isFinite(count) && count >= 0 ? count : null;
            this.countError ||= this.counts[entityName] === null;
          }
        },
        error: (err: any) => {
          this.countsLoading = false;
          this.countError = true;
          const code = [err?.error?.message, err?.message].find(
            (message: any) => typeof message === 'string' && /^REFERENCE_SEARCH_[A-Z_]+$/.test(message));
          this.referenceLimitCode = code ?? null;
        }
      });
  }
}
