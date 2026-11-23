import {Component, OnDestroy, OnInit} from '@angular/core';
import {DatePipe} from '@angular/common';
import {MatDialog} from '@angular/material/dialog';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {Subject, Subscription} from 'rxjs';
import {debounceTime, distinctUntilChanged} from 'rxjs/operators';
import {cloneDeep} from 'lodash';

import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {SinergiaClientService} from '../../services';
import {SinergiaClientHttpService} from '../../services/sinergia-client-http.service';
import {SinergiaCommonHttpService} from '../../../sinergia-common/services/sinergia-common-http.service';
import {SinergiaLookupHttpService} from '../../../sinergia-common/components/sinergia-form-wrappers/components/sinergia-lookup/services/sinergia-lookup-http.service';
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';
import {
  DEFAULT_ENTITYS_FILTERS, LOCALE_DATE_FORMATS, SINERGIA_ITEM_REFERENCE_LIMIT_FILTER
} from '../../../../config/config';
import {
  ADDITIONAL_DATE_FILTER, COND_SEARCH_MULTILINGUAL, NAME_ENTITY_SEARCH_RESULT,
  SINERGIA_FILTER_GENERAL_ASSET_TYPE, SINERGIA_FILTER_GENERAL_TAG_TYPE
} from '../../config/config';
import {IEntity, IEntityData, IEntitysFilters, IFilter, IMultilingual} from '../../../../models';
import {
  FOLDER_SCOPE_MAX, IFolderScopeDialogData, IFolderScopeEntry, SinergiaFolderScopeDialogComponent
} from './components/sinergia-folder-scope-dialog/sinergia-folder-scope-dialog.component';
import {buildFieldFilter, classifyField, FieldKind, ISearchField} from './sinergia-search-page.utils';

/** Chiave sotto cui lo store conserva i criteri della pagina, per ritrovarli al ritorno. */
export const SEARCH_PAGE_SETTINGS_KEY = 'searchPage';

/** Ambito della ricerca per cartelle: «Tutti» non pone vincoli, anche per i documenti senza cartella. */
export type FolderScopeMode = 'all' | 'folders';

interface IEntityOption {
  key: string;
  label: string;
}

/**
 * Pagina di ricerca del Documentale (voce "Ricerca"). Senza entità mostra i filtri generali della
 * ricerca avanzata; con un'entità mostra tutti i suoi campi ricercabili con i controlli della form
 * di editing. La ricerca porta alla rotta esistente dei risultati.
 */
@Component({
  selector: 'sinergia-search-page',
  templateUrl: './sinergia-search-page.component.html',
  styleUrls: ['./sinergia-search-page.component.scss']
})
export class SinergiaSearchPageComponent implements OnInit, OnDestroy {
  language: string;
  entities: IEntityOption[] = [];
  entityControl = new UntypedFormControl('');

  get entityLabel(): string {
    return this.entities.find(e => e.key === this.entityControl.value)?.label ?? '';
  }

  generalForm: UntypedFormGroup = new UntypedFormGroup({searchText: new UntypedFormControl('')});

  // filtri generali (configurazione `research`), escluso il filtro entità sostituito dalla tendina
  filters: {[name: string]: any} = {};
  filterNames: string[] = [];
  additional: {[name: string]: any} = {};

  // ambito per cartelle
  scopeModeControl = new UntypedFormControl('all');
  includeSubfoldersControl = new UntypedFormControl(false);
  folderScope: IFolderScopeEntry[] = [];

  fields: ISearchField[] = [];
  loadingEntity = false;
  entityError = '';
  submitted = false;

  private subscriptions: Subscription[] = [];
  private refQueries: {[name: string]: Subject<string>} = {};

  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _sinergiaSrv: SinergiaService,
              private _zClientSrv: SinergiaClientService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zLookupHttpSrv: SinergiaLookupHttpService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _datePipe: DatePipe,
              private _dialog: MatDialog) {
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  ngOnInit(): void {
    this.buildEntityOptions();
    this.buildGeneralFilters();
    this.restoreSettings();
    this.subscriptions.push(
      this.entityControl.valueChanges.subscribe(key => this.onEntityChanged(key, true)),
      this.scopeModeControl.valueChanges.subscribe(mode => this.onScopeModeChanged(mode)));
  }

  ngOnDestroy(): void {
    this.subscriptions.forEach(s => s.unsubscribe());
    Object.values(this.refQueries).forEach(q => q.complete());
  }

  // ----------------------------------------------------------- folder scope

  /** Scegliendo «Cartelle selezionate» senza cartelle si apre subito la scelta; se annullata si torna a «Tutti». */
  private onScopeModeChanged(mode: FolderScopeMode): void {
    if (mode === 'folders' && this.folderScope.length === 0) {
      this.chooseFolders();
    }
  }

  chooseFolders(): void {
    this._dialog.open<SinergiaFolderScopeDialogComponent, IFolderScopeDialogData, IFolderScopeEntry[]>(
      SinergiaFolderScopeDialogComponent, {data: {selected: this.folderScope}, autoFocus: false}
    ).afterClosed().subscribe(result => {
      if (result && result.length > 0) {
        this.folderScope = result.slice(0, FOLDER_SCOPE_MAX);
      }
      if (this.folderScope.length === 0) {
        this.scopeModeControl.setValue('all', {emitEvent: false});
      }
    });
  }

  removeFolder(id: string): void {
    this.folderScope = this.folderScope.filter(entry => entry.id !== id);
    if (this.folderScope.length === 0) {
      this.scopeModeControl.setValue('all', {emitEvent: false});
    }
  }

  /** Cartelle effettivamente applicate alla ricerca: nessuna in modalità «Tutti». */
  private activeFolderScope(): IFolderScopeEntry[] {
    return this.scopeModeControl.value === 'folders' ? this.folderScope : [];
  }

  /** Filtro di sistema `folderScope`: il motore lo traduce in un vincolo obbligatorio sulla gerarchia. */
  private buildFolderScopeFilter(id: number): IFilter {
    const folders = this.activeFolderScope();
    const names = folders.map(folder => folder.title || folder.id).join(', ');
    const include = !!this.includeSubfoldersControl.value;
    const suffix = {it: include ? ' (con sottocartelle)' : '', en: include ? ' (with subfolders)' : ''};
    return {
      id, type: 'system', rsqlPF: 'folderScope', operator: '==',
      rsqlSF: {folderIds: folders.map(folder => folder.id), includeSubfolders: include},
      labelDataMultilingual: {it: 'Cartelle: ' + names + suffix.it, en: 'Folders: ' + names + suffix.en}
    } as unknown as IFilter;
  }

  // ---------------------------------------------------------------- entities

  /** Solo le entità del catalogo del Documentale (già filtrato) non cartella e ricercabili. */
  private buildEntityOptions(): void {
    const catalog: IEntity[] = this._zStoreSrv.getClientInitConfig('entities') || [];
    const searchable: IEntity[] = this._zStoreSrv.getClientInitConfig('searchableEntities') || [];
    const searchableKeys = new Set(searchable.map(entity => entity.key));
    this.entities = catalog
      .filter(entity => entity.sinergiaFolder !== true &&
        this._zStoreSrv.getEntityConfig(entity.key)?.sinergiaFolder !== true &&
        (searchableKeys.size === 0 || searchableKeys.has(entity.key)))
      .map(entity => ({key: entity.key, label: entity.labelMultilingual?.[this.language] ?? entity.key}))
      .sort((a, b) => a.label.localeCompare(b.label));
  }

  private onEntityChanged(key: string, resetCriteria: boolean, restored?: {[name: string]: any}): void {
    this.entityError = '';
    this.submitted = false;
    if (resetCriteria || !key) {
      this.fields = [];
    }
    if (!key) {
      return;
    }
    this.loadingEntity = true;
    this._zClientHttpSrv.getEntities(key).subscribe({
      next: (entities: IEntityData[]) => {
        const entity = entities?.find(e => e.name === key) ?? entities?.[0];
        if (this.entityControl.value !== key) {
          return; // selezione cambiata nel frattempo
        }
        this.fields = this.buildFields(key, entity?.entityComponentList ?? []);
        this.loadFieldOptions(key);
        if (restored) {
          for (const field of this.fields) {
            if (restored[field.name] !== undefined) {
              field.group.patchValue(restored[field.name]);
            }
          }
        }
        this.loadingEntity = false;
      },
      error: () => {
        this.loadingEntity = false;
        this.entityError = 'Impossibile caricare i campi dell’entità.';
      }
    });
  }

  private buildFields(entityName: string, components: any[]): ISearchField[] {
    const fields: ISearchField[] = [];
    for (const component of components) {
      if (component.searchable !== '1' || !!component.idComponentRelated) {
        continue;
      }
      const kind = classifyField(component);
      if (!kind) {
        continue;
      }
      const label: IMultilingual = component.labelMultilingual ?? component.entityComponentFormConfig?.labelMultilingual ?? {it: component.name, en: component.name};
      const group = new UntypedFormGroup({});
      if (kind === 'date' || kind === 'datetime') {
        group.addControl('from', new UntypedFormControl(null));
        group.addControl('to', new UntypedFormControl(null));
      } else if (kind === 'ref') {
        group.addControl('value', new UntypedFormControl([]));
      } else if (kind === 'boolean') {
        group.addControl('value', new UntypedFormControl(''));
      } else {
        group.addControl('value', new UntypedFormControl(null));
      }
      const field: ISearchField = {
        name: component.name, kind, label, group, options: [], suggestions: [], refInput: new UntypedFormControl(''),
        datePattern: component.entityComponentWidget?.datePattern ?? 'L',
        component
      };
      field.dateSettings = this.dateSettings(field);
      if (kind === 'ref') {
        this.watchRefInput(entityName, field);
      }
      fields.push(field);
    }
    return fields;
  }

  private dateSettings(field: ISearchField): {[bound: string]: any} {
    const settings = (suffix: IMultilingual) => ({
      locale: this.language,
      datePattern: field.kind === 'date' ? 'L' : field.datePattern,
      date: {labels: {input: {it: `${field.label.it} – ${suffix.it}`, en: `${field.label.en} – ${suffix.en}`}}}
    });
    return {from: settings({it: 'Da', en: 'From'}), to: settings({it: 'A', en: 'To'})};
  }

  /** Liste statiche (combobox / autocomplete) dell'entità selezionata. */
  private loadFieldOptions(entityName: string): void {
    const listFields = this.fields.filter(field => field.kind === 'list');
    if (listFields.length === 0) {
      return;
    }
    this._zCommonHttpSrv.getComboPropertiesAvailableValues({
      entityType: entityName,
      propertyNameList: listFields.map(field => field.name).join(','),
      itemJCRUUID: null
    }).subscribe({
      next: (response: any) => {
        for (const field of listFields) {
          const entry = Object.entries(response ?? {}).find(([key]) => key === field.name || key.split('_').pop() === field.name);
          field.options = ((entry?.[1] as any[]) ?? []);
        }
      },
      error: () => this._zUtilitiesSrv.viewSnackBar('error', {
        it: 'Impossibile caricare le opzioni di alcuni campi.',
        en: 'Unable to load the options of some fields.'
      })
    });
  }

  private watchRefInput(entityName: string, field: ISearchField): void {
    const query = new Subject<string>();
    this.refQueries[field.name] = query;
    this.subscriptions.push(
      field.refInput.valueChanges.subscribe(value => query.next(typeof value === 'string' ? value : '')),
      query.pipe(debounceTime(250), distinctUntilChanged()).subscribe(text => {
        this._zLookupHttpSrv
          .getItemReferenceSearch(text, entityName, field.name, SINERGIA_ITEM_REFERENCE_LIMIT_FILTER, [])
          .subscribe({
            next: (items: any[]) => field.suggestions = items ?? [],
            error: () => field.suggestions = []
          });
      }));
  }

  refText(item: any): string {
    return item?.repr?.[this.language] ?? item?.repr?.it ?? item?.repr ?? '';
  }

  loadRefSuggestions(field: ISearchField): void {
    this.refQueries[field.name]?.next(field.refInput.value && typeof field.refInput.value === 'string' ? field.refInput.value : '');
    if (field.suggestions.length === 0) {
      this._zLookupHttpSrv
        .getItemReferenceSearch('', this.entityControl.value, field.name, SINERGIA_ITEM_REFERENCE_LIMIT_FILTER, [])
        .subscribe({next: (items: any[]) => field.suggestions = items ?? [], error: () => field.suggestions = []});
    }
  }

  addRef(field: ISearchField, item: any): void {
    const current: any[] = field.group.get('value').value ?? [];
    if (!current.some(selected => selected.itemId === item.itemId)) {
      field.group.get('value').setValue([...current, item]);
    }
    field.refInput.setValue('');
  }

  removeRef(field: ISearchField, item: any): void {
    field.group.get('value').setValue((field.group.get('value').value ?? []).filter((x: any) => x.itemId !== item.itemId));
  }

  // ---------------------------------------------------------- general filters

  private buildGeneralFilters(): void {
    const research = cloneDeep(this._zStoreSrv.getClientConfig('research') || {});
    delete research['entity']; // sostituito dalla tendina Entità
    this.filters = research;
    this.filterNames = Object.keys(research);
    for (const name of this.filterNames) {
      const filter = research[name];
      if (filter.type === 'checkbox') {
        for (const voice of filter.filterDataList) {
          this.generalForm.addControl(this.checkboxName(name, voice), new UntypedFormControl(voice.filterDataCatalog.selected === '1'));
        }
      } else {
        const preset = filter.filterDataList.find((e: any) => e.filterDataCatalog.selected === '1');
        this.generalForm.addControl(filter.filterName, new UntypedFormControl(preset?.filterDataCatalog.id ?? null));
        if (filter.filterDataList.some((e: any) => e.filterDataCatalog.rsql.includes('dateFrom') && e.filterDataCatalog.rsql.includes('dateTo'))) {
          const additional = cloneDeep(ADDITIONAL_DATE_FILTER);
          for (const field of additional.fields) {
            field.key += '_' + filter.filterName;
            field.name += '_' + filter.filterName;
            this.generalForm.addControl(field.key, new UntypedFormControl(''));
          }
          this.additional[name] = additional;
        }
      }
    }
  }

  checkboxName(filterName: string, voice: any): string {
    return this.filters[filterName].filterName + '_' + voice.filterDataCatalog.key;
  }

  isRangeSelected(name: string): boolean {
    const id = this.generalForm.get(this.filters[name].filterName)?.value;
    const option = this.filters[name].filterDataList.find((e: any) => e.filterDataCatalog.id === id);
    return !!option && option.filterDataCatalog.rsql.includes('dateFrom') && option.filterDataCatalog.rsql.includes('dateTo');
  }

  /** Impostazioni del date picker dei filtri generali, come nella ricerca avanzata. */
  rangeSettings(record: any): any {
    return record;
  }

  // ------------------------------------------------------------------ actions

  reset(): void {
    this._zStoreSrv.clearAdvancedSearchSettings(SEARCH_PAGE_SETTINGS_KEY);
    this._zStoreSrv.setCurrentStateProperty('searchPageResults', null);
    this.submitted = false;
    this.entityControl.setValue('', {emitEvent: false});
    this.scopeModeControl.setValue('all', {emitEvent: false});
    this.includeSubfoldersControl.setValue(false);
    this.folderScope = [];
    this.fields = [];
    this.generalForm.reset({searchText: ''});
    for (const name of this.filterNames) {
      const filter = this.filters[name];
      if (filter.type === 'checkbox') {
        for (const voice of filter.filterDataList) {
          this.generalForm.get(this.checkboxName(name, voice)).setValue(voice.filterDataCatalog.selected === '1');
        }
      } else {
        const preset = filter.filterDataList.find((e: any) => e.filterDataCatalog.selected === '1');
        this.generalForm.get(filter.filterName).setValue(preset?.filterDataCatalog.id ?? null);
      }
    }
  }

  /** Errore "Da successivo ad A" del campo data. */
  rangeError(field: ISearchField): boolean {
    if (field.kind !== 'date' && field.kind !== 'datetime') {
      return false;
    }
    const from = field.group.get('from').value;
    const to = field.group.get('to').value;
    return !!from && !!to && new Date(from).getTime() > new Date(to).getTime();
  }

  hasErrors(): boolean {
    return (this.scopeModeControl.value === 'folders' && this.folderScope.length === 0) ||
      this.fields.some(field => this.rangeError(field));
  }

  search(): void {
    this.submitted = true;
    if (this.hasErrors()) {
      return;
    }
    const widgets = this._zStoreSrv.getClientConfig('widgets');
    const entityName = NAME_ENTITY_SEARCH_RESULT;
    const filters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
    filters.search = [];
    const tabFilters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
    tabFilters.search = [];
    const previous = this._zStoreSrv.getEntitysState(entityName);
    let id = this._zClientSrv.generateIdFilter(!!previous ? cloneDeep(previous.search) : undefined);
    const nextId = () => id++;
    const append = (target: IEntitysFilters, group: any) => {
      target.search = target.search.length > 0 ? target.search.concat(['AND', group]) : target.search.concat(group);
    };
    const push = (group: any) => append(filters, group);
    const pushSearchCriteria = (group: any) => {
      append(filters, group);
      append(tabFilters, group);
    };

    // entità
    const entityKey: string = this.entityControl.value;
    const entityRsql = this._zStoreSrv.getClientConfig('research')?.['entity']?.rsql ?? 'entity';
    const entityLabel = this._zStoreSrv.getClientConfig('research')?.['entity']?.labelMultilingual ?? {it: 'Entità', en: 'Entity'};
    const entityFilter = (option: IEntityOption): IFilter => ({
      id: nextId(), type: 'system', rsqlPF: entityRsql, rsqlSF: option.key, operator: '==',
      labelDataMultilingual: {
        it: entityLabel.it + COND_SEARCH_MULTILINGUAL['=='].it + option.label,
        en: entityLabel.en + COND_SEARCH_MULTILINGUAL['=='].en + option.label
      }
    } as IFilter);
    if (entityKey) {
      push(entityFilter(this.entities.find(e => e.key === entityKey)));
    } else if (this.entities.length > 0) {
      const group: Array<IFilter | string> = [];
      this.entities.forEach((option, index) => {
        group.push(entityFilter(option));
        if (index < this.entities.length - 1) {
          group.push('OR');
        }
      });
      push([group]);
    }

    // filtri generali
    for (const name of this.filterNames) {
      const filter = this.filters[name];
      if (filter.type === 'checkbox') {
        for (const voice of filter.filterDataList) {
          const rsql: string = voice.filterDataCatalog.rsql;
          if (rsql.includes(SINERGIA_FILTER_GENERAL_TAG_TYPE) || rsql.includes(SINERGIA_FILTER_GENERAL_ASSET_TYPE)) {
            continue; // combinati con il testo libero
          }
          if (this.generalForm.get(this.checkboxName(name, voice)).value) {
            const operator = rsql.match(/(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g)[0];
            pushSearchCriteria({
              id: nextId(), type: 'system', rsqlPF: filter.rsql, rsqlSF: rsql.split(operator)[1], operator,
              labelDataMultilingual: {
                it: filter.labelMultilingual.it + COND_SEARCH_MULTILINGUAL[operator].it + voice.filterDataCatalog.labelDataMultilingual.it,
                en: filter.labelMultilingual.en + COND_SEARCH_MULTILINGUAL[operator].en + voice.filterDataCatalog.labelDataMultilingual.en
              }
            });
          }
        }
        continue;
      }
      const selectedId = this.generalForm.get(filter.filterName).value;
      const option = filter.filterDataList.find((e: any) => e.filterDataCatalog.id === selectedId);
      if (!option) {
        continue;
      }
      const rsql: string = option.filterDataCatalog.rsql;
      if (rsql.includes('dateFrom') && rsql.includes('dateTo')) {
        const [from, to] = this.additional[name].fields.map((f: any) => this.generalForm.get(f.key).value);
        if (!from || !to) {
          continue;
        }
        const range: Array<IFilter | string> = [];
        this.additional[name].fields.forEach((f: any, index: number) => {
          const value = this.generalForm.get(f.key).value as string;
          range.push({
            id: nextId(), type: 'system', rsqlPF: filter.rsql, rsqlSF: value.substr(0, 10), operator: f.operator,
            labelDataMultilingual: {
              it: filter.labelMultilingual.it + COND_SEARCH_MULTILINGUAL[f.operator].it + this._datePipe.transform(value, LOCALE_DATE_FORMATS['it-IT']),
              en: filter.labelMultilingual.en + COND_SEARCH_MULTILINGUAL[f.operator].en + this._datePipe.transform(value, LOCALE_DATE_FORMATS['en-GB'])
            }
          } as IFilter);
          if (index === 0) {
            range.push('AND');
          }
        });
        pushSearchCriteria(range);
        continue;
      }
      const operator = rsql.match(/(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g)[0];
      pushSearchCriteria({
        id: nextId(), type: 'system', rsqlPF: filter.rsql, rsqlSF: rsql.split(operator)[1], operator,
        labelDataMultilingual: {
          it: filter.labelMultilingual.it + COND_SEARCH_MULTILINGUAL[operator].it + option.filterDataCatalog.labelDataMultilingual.it,
          en: filter.labelMultilingual.en + COND_SEARCH_MULTILINGUAL[operator].en + option.filterDataCatalog.labelDataMultilingual.en
        }
      });
    }

    // ambito per cartelle
    if (this.activeFolderScope().length > 0) {
      pushSearchCriteria(this.buildFolderScopeFilter(nextId()));
    }

    // campi dell'entità
    for (const field of this.fields) {
      const built = buildFieldFilter(field, this._datePipe, nextId);
      if (built) {
      pushSearchCriteria(built);
      }
    }

    // testo libero (con le varianti TAG / ASSET)
    const text = (this.generalForm.get('searchText').value || '').trim();
    if (text) {
      let general: any[] = [{
        id: nextId(), type: 'general', rsqlPF: 'general', rsqlSF: text, operator: '==',
        labelDataMultilingual: {it: text, en: text}
      }];
      for (const name of this.filterNames.filter(n => this.filters[n].type === 'checkbox')) {
        for (const voice of this.filters[name].filterDataList) {
          const rsql: string = voice.filterDataCatalog.rsql;
          if ((rsql.includes(SINERGIA_FILTER_GENERAL_TAG_TYPE) || rsql.includes(SINERGIA_FILTER_GENERAL_ASSET_TYPE)) &&
            this.generalForm.get(this.checkboxName(name, voice)).value) {
            const found = rsql.match(/(==|!=|=gt=|=ge=|=le=|=lt=|=gle=|=\*=|=!\*=)/g);
            general = general.concat(['OR', {
              id: nextId(), type: 'general', rsqlPF: rsql.split(found[0])[0], rsqlSF: text, operator: found[0]
            }]);
          }
        }
      }
      pushSearchCriteria(general);
    }

    this.saveSettings();
    this._zStoreSrv.bufferCurrentState();
    const entityKeys = entityKey ? [entityKey] : this.entities.map(entity => entity.key);
    this._zStoreSrv.setCurrentStateProperty('searchPageResults', {
      entityKeys,
      filters: tabFilters
    });
    this._zStoreSrv.setEntitysState(entityName, filters);
    this._zStoreSrv.setCurrentStateProperty('entityName', entityName);
    this._sinergiaSrv.executeNavigate(widgets[entityName].path);
  }

  // ----------------------------------------------------------------- settings

  private saveSettings(): void {
    const fields: {[name: string]: any} = {};
    for (const field of this.fields) {
      fields[field.name] = field.group.getRawValue();
    }
    this._zStoreSrv.setAdvancedSearchSettings(SEARCH_PAGE_SETTINGS_KEY, {
      entity: this.entityControl.value,
      general: this.generalForm.getRawValue(),
      folderScope: {
        mode: this.scopeModeControl.value,
        folders: this.folderScope,
        includeSubfolders: !!this.includeSubfoldersControl.value
      },
      fields
    });
  }

  private restoreSettings(): void {
    const saved = this._zStoreSrv.getAdvancedSearchSettings(SEARCH_PAGE_SETTINGS_KEY);
    if (!saved) {
      return;
    }
    this.generalForm.patchValue(saved.general ?? {});
    const scope = saved.folderScope;
    if (scope?.mode === 'folders' && Array.isArray(scope.folders) && scope.folders.length > 0) {
      this.folderScope = scope.folders.slice(0, FOLDER_SCOPE_MAX);
      this.scopeModeControl.setValue('folders', {emitEvent: false});
      this.includeSubfoldersControl.setValue(!!scope.includeSubfolders);
    }
    if (saved.entity && this.entities.some(e => e.key === saved.entity)) {
      this.entityControl.setValue(saved.entity, {emitEvent: false});
      this.onEntityChanged(saved.entity, false, saved.fields ?? {});
    }
  }

  trackByName(_: number, item: {name: string}): string {
    return item.name;
  }

  kind(field: ISearchField): FieldKind {
    return field.kind;
  }
}
