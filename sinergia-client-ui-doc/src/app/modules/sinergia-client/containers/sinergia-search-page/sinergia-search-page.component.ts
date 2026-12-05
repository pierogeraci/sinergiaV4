import {Component, OnDestroy, OnInit} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';
import {DatePipe} from '@angular/common';
import {MatDialog} from '@angular/material/dialog';
import {UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {EMPTY, Observable, Subject, Subscription} from 'rxjs';
import {debounceTime, distinctUntilChanged, expand, map, reduce} from 'rxjs/operators';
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
import {SinergiaWidgetEntityHttpService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';
import {buildFieldFilter, buildReferenceCriteria, classifyField, FieldKind, ISearchField} from './sinergia-search-page.utils';

/** Chiave sotto cui lo store conserva i criteri della pagina, per ritrovarli al ritorno. */
export const SEARCH_PAGE_SETTINGS_KEY = 'searchPage';

/** Ambito della ricerca per cartelle: «Tutti» non pone vincoli, anche per i documenti senza cartella. */
export type FolderScopeMode = 'all' | 'folders' | 'type';

/** Cartelle trovate per tipo: pagine da 100, fino a FOLDER_TYPE_MAX_PAGES pagine. */
const FOLDER_TYPE_PAGE_SIZE = 100;
const FOLDER_TYPE_MAX_PAGES = 100;

/** Campi di audit: non sono campi dell'entità e il motore non li accetta come criteri sulla destinazione. */
const REFERENCE_EXCLUDED_FIELDS = ['creationDate', 'modificationDate', 'creationUser', 'modificationUser'];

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

  // ambito per tipo di cartella: metadati del tipo scelto, risolti in cartelle al momento della ricerca
  folderTypes: IEntityOption[] = [];
  folderTypeControl = new UntypedFormControl('');
  folderFields: ISearchField[] = [];
  loadingFolderType = false;
  folderTypeError = '';
  searching = false;

  get folderTypeLabel(): string {
    return this.folderTypes.find(e => e.key === this.folderTypeControl.value)?.label ?? '';
  }

  fields: ISearchField[] = [];
  loadingEntity = false;
  entityError = '';
  submitted = false;

  // ricerca per referenza: entità destinazione (catalogo deciso dal server) e criteri sui suoi campi.
  // È indipendente dall'entità dei risultati: senza destinazione il filtro non è attivo.
  referenceEntities: IEntityOption[] = [];
  referenceControl = new UntypedFormControl('');
  referenceFields: ISearchField[] = [];
  loadingReferenceCatalog = false;
  referenceCatalogError = false;
  loadingReference = false;
  referenceError = false;
  referenceUnavailable = false;
  /** Scelta salvata da riapplicare quando arriva il catalogo. */
  private pendingReference: {entity: string, fields: {[name: string]: any}} | null = null;

  get referenceLabel(): string {
    return this.referenceEntities.find(e => e.key === this.referenceControl.value)?.label ?? '';
  }

  private subscriptions: Subscription[] = [];
  // una coda per campo (non per nome): entità dei risultati e destinazione possono avere campi omonimi
  private refQueries = new Map<ISearchField, Subject<string>>();

  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _sinergiaSrv: SinergiaService,
              private _zClientSrv: SinergiaClientService,
              private _zClientHttpSrv: SinergiaClientHttpService,
              private _zCommonHttpSrv: SinergiaCommonHttpService,
              private _zLookupHttpSrv: SinergiaLookupHttpService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _datePipe: DatePipe,
              private _dialog: MatDialog,
              private _translate: TranslateService,
              private _zWidgetEntityHttpSrv: SinergiaWidgetEntityHttpService) {
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  ngOnInit(): void {
    this.buildEntityOptions();
    this.buildFolderTypeOptions();
    this.buildGeneralFilters();
    this.restoreSettings();
    this.loadReferenceCatalog();
    this.subscriptions.push(
      this.entityControl.valueChanges.subscribe(key => this.onEntityChanged(key, true)),
      this.referenceControl.valueChanges.subscribe(key => this.onReferenceChanged(key, true)),
      this.folderTypeControl.valueChanges.subscribe(key => this.onFolderTypeChanged(key, true)),
      this.scopeModeControl.valueChanges.subscribe(mode => this.onScopeModeChanged(mode)));
  }

  ngOnDestroy(): void {
    this.subscriptions.forEach(s => s.unsubscribe());
    this.refQueries.forEach(q => q.complete());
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

  /**
   * Filtro di sistema `folderScope`: il motore lo traduce in un vincolo obbligatorio sulla gerarchia.
   * Per tipo di cartella le sottocartelle sono sempre incluse, a qualsiasi livello.
   */
  private buildFolderScopeFilter(id: number, byType?: IFolderScopeEntry[]): IFilter {
    const folders = byType ?? this.activeFolderScope();
    const include = byType ? true : !!this.includeSubfoldersControl.value;
    const suffix = {it: include ? ' (con sottocartelle)' : '', en: include ? ' (with subfolders)' : ''};
    const names = byType ? '' : folders.map(folder => folder.title || folder.id).join(', ');
    const label = byType ?
      {it: `Cartelle ${this.folderTypeLabel}: ${folders.length}${suffix.it}`, en: `${this.folderTypeLabel} folders: ${folders.length}${suffix.en}`} :
      {it: 'Cartelle: ' + names + suffix.it, en: 'Folders: ' + names + suffix.en};
    return {
      id, type: 'system', rsqlPF: 'folderScope', operator: '==',
      rsqlSF: {folderIds: folders.map(folder => folder.id), includeSubfolders: include},
      labelDataMultilingual: label
    } as unknown as IFilter;
  }

  // ------------------------------------------------------------ folder type

  /**
   * Tipi di cartella: le entità cartella visibili nel Client (stesso elenco dell'albero Cartelle),
   * più quelle del catalogo marcate come cartella.
   */
  private buildFolderTypeOptions(): void {
    const catalog: IEntity[] = this._zStoreSrv.getClientInitConfig('entities') || [];
    const apply = (entities: IEntity[]) => {
      const byKey = new Map<string, IEntityOption>();
      for (const entity of entities) {
        byKey.set(entity.key, {key: entity.key, label: entity.labelMultilingual?.[this.language] ?? entity.key});
      }
      this.folderTypes = Array.from(byKey.values()).sort((a, b) => a.label.localeCompare(b.label));
    };
    const flagged = catalog.filter(entity => entity.sinergiaFolder === true ||
      this._zStoreSrv.getEntityConfig(entity.key)?.sinergiaFolder === true);
    apply(flagged);
    this._zClientHttpSrv.getHierarchyRootEntities().subscribe({
      next: (roots: IEntity[]) => {
        apply([...flagged, ...(roots ?? [])]);
        // ripristino dei criteri salvati, se il tipo non era ancora noto
        const saved = this._zStoreSrv.getAdvancedSearchSettings(SEARCH_PAGE_SETTINGS_KEY)?.folderScope;
        if (saved?.mode === 'type' && saved.folderType && this.folderFields.length === 0 &&
            !this.folderTypeControl.value && this.folderTypes.some(t => t.key === saved.folderType)) {
          this.scopeModeControl.setValue('type', {emitEvent: false});
          this.folderTypeControl.setValue(saved.folderType, {emitEvent: false});
          this.onFolderTypeChanged(saved.folderType, false, saved.folderFields ?? {});
        }
      },
      error: () => this.folderTypeError = this._translate.instant('sinergia-client.folders.scope.type-load-error')
    });
  }

  private onFolderTypeChanged(key: string, resetCriteria: boolean, restored?: {[name: string]: any}): void {
    this.folderTypeError = '';
    this.submitted = false;
    if (resetCriteria || !key) {
      this.folderFields = [];
    }
    if (!key) {
      return;
    }
    this.loadingFolderType = true;
    this._zClientHttpSrv.getEntities(key).subscribe({
      next: (entities: IEntityData[]) => {
        const entity = entities?.find(e => e.name === key) ?? entities?.[0];
        if (this.folderTypeControl.value !== key) {
          return;
        }
        this.folderFields = this.buildFields(key, entity?.entityComponentList ?? []);
        this.loadFieldOptions(key, this.folderFields);
        if (restored) {
          for (const field of this.folderFields) {
            if (restored[field.name] !== undefined) {
              field.group.patchValue(restored[field.name]);
            }
          }
        }
        this.loadingFolderType = false;
      },
      error: () => {
        this.loadingFolderType = false;
        this.folderTypeError = this._translate.instant('sinergia-client.folders.scope.type-load-error');
      }
    });
  }

  /** Fase 1: le cartelle del tipo scelto i cui metadati corrispondono (tutte le pagine). */
  private findFoldersByType(typeKey: string, nextId: () => number): Observable<IFolderScopeEntry[]> {
    const criteria: any[] = [];
    for (const field of this.folderFields) {
      const built = buildFieldFilter(field, this._datePipe, nextId);
      if (built) {
        criteria.push(criteria.length > 0 ? ['AND', built] : built);
      }
    }
    const page = (index: number) => {
      const parameters = cloneDeep(DEFAULT_ENTITYS_FILTERS);
      parameters.search = criteria.length ? [criteria.reduce((all, c) => all.concat(c), [])] : [];
      parameters.offset = String(index * FOLDER_TYPE_PAGE_SIZE);
      parameters.orderBy = 'creationDate';
      parameters.type = 'ASC';
      return this._zWidgetEntityHttpSrv.postSearchPaged(parameters, typeKey, undefined, undefined, [], FOLDER_TYPE_PAGE_SIZE)
        .pipe(map((rows: any) => ({index, rows: Array.isArray(rows) ? rows : []})));
    };
    return page(0).pipe(
      expand(result => result.rows.length >= FOLDER_TYPE_PAGE_SIZE && result.index + 1 < FOLDER_TYPE_MAX_PAGES ?
        page(result.index + 1) : EMPTY),
      reduce((acc: {folders: IFolderScopeEntry[], truncated: boolean}, result: any) => {
        if (result) {
          for (const row of result.rows) {
            const id = row?.data?.jcrUUID ?? row?.data?.itemId;
            if (id) {
              acc.folders.push({id, title: row.data.title ?? id} as IFolderScopeEntry);
            }
          }
          acc.truncated = result.rows.length >= FOLDER_TYPE_PAGE_SIZE && result.index + 1 >= FOLDER_TYPE_MAX_PAGES;
        }
        return acc;
      }, {folders: [], truncated: false}),
      map(acc => {
        if (acc.truncated) {
          throw new Error('too-many');
        }
        return Array.from(new Map(acc.folders.map(f => [f.id, f])).values());
      })
    );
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
        component,
        entityName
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
  private loadFieldOptions(entityName: string, fields: ISearchField[] = this.fields): void {
    const listFields = fields.filter(field => field.kind === 'list');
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
    this.refQueries.set(field, query);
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
    this.refQueries.get(field)?.next(field.refInput.value && typeof field.refInput.value === 'string' ? field.refInput.value : '');
    if (field.suggestions.length === 0) {
      this._zLookupHttpSrv
        .getItemReferenceSearch('', field.entityName, field.name, SINERGIA_ITEM_REFERENCE_LIMIT_FILTER, [])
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

  // --------------------------------------------------------------- reference

  /** Catalogo delle destinazioni: letto a ogni apertura della pagina, mai dedotto dalle entità dei risultati. */
  loadReferenceCatalog(): void {
    this.loadingReferenceCatalog = true;
    this.referenceCatalogError = false;
    this._zClientHttpSrv.getReferenceSearchEntities().subscribe({
      next: (entities: IEntity[]) => {
        this.loadingReferenceCatalog = false;
        this.referenceEntities = (Array.isArray(entities) ? entities : [])
          .filter(entity => !!entity?.key)
          .map(entity => ({key: entity.key, label: entity.labelMultilingual?.[this.language] ?? entity.key}))
          .sort((a, b) => a.label.localeCompare(b.label));
        const pending = this.pendingReference;
        this.pendingReference = null;
        if (pending && !this.referenceControl.value) {
          if (this.referenceEntities.some(e => e.key === pending.entity)) {
            this.referenceControl.setValue(pending.entity, {emitEvent: false});
            this.onReferenceChanged(pending.entity, false, pending.fields);
          } else {
            // la destinazione salvata non è più ammessa: va detto, non ignorato in silenzio
            this.referenceUnavailable = true;
          }
        }
      },
      error: () => {
        this.loadingReferenceCatalog = false;
        this.referenceCatalogError = true;
      }
    });
  }

  private onReferenceChanged(key: string, resetCriteria: boolean, restored?: {[name: string]: any}): void {
    this.referenceError = false;
    this.referenceUnavailable = false;
    this.submitted = false;
    if (resetCriteria || !key) {
      this.referenceFields = [];
    }
    if (!key) {
      this.loadingReference = false;
      return;
    }
    this.loadingReference = true;
    this._zClientHttpSrv.getEntities(key).subscribe({
      next: (entities: IEntityData[]) => {
        if (this.referenceControl.value !== key) {
          return; // destinazione cambiata nel frattempo: questa risposta non la riguarda
        }
        const entity = entities?.find(e => e.name === key);
        if (!entity) {
          this.loadingReference = false;
          this.referenceError = true;
          return;
        }
        this.referenceFields = this.buildFields(key, entity.entityComponentList ?? [])
          .filter(field => !REFERENCE_EXCLUDED_FIELDS.includes(field.name));
        this.loadFieldOptions(key, this.referenceFields);
        if (restored) {
          for (const field of this.referenceFields) {
            if (restored[field.name] !== undefined) {
              field.group.patchValue(restored[field.name]);
            }
          }
        }
        this.loadingReference = false;
      },
      error: () => {
        if (this.referenceControl.value !== key) {
          return;
        }
        this.loadingReference = false;
        this.referenceError = true;
      }
    });
  }

  /** La ricerca non parte con una destinazione ancora in caricamento o non caricata: mai un ripiego silenzioso. */
  get referencePending(): boolean {
    return this.loadingReference || this.referenceError || (this.loadingReferenceCatalog && !!this.pendingReference);
  }

  /** Testo da mostrare nei risultati: entità referenziata e criteri, senza ricostruirli dai filtri del motore. */
  private buildReferenceSummary(): {entityLabel: IMultilingual, criteria: IMultilingual[]} {
    const entity = this.referenceEntities.find(e => e.key === this.referenceControl.value);
    return {
      entityLabel: {it: entity?.label ?? this.referenceControl.value, en: entity?.label ?? this.referenceControl.value},
      criteria: buildReferenceCriteria(this.referenceFields, this._datePipe).labels
    };
  }

  /** Filtro di sistema `referenceSearch`: il motore lo valida e lo applica come vincolo obbligatorio. */
  private buildReferenceFilter(id: number): IFilter {
    const {criteria, labels} = buildReferenceCriteria(this.referenceFields, this._datePipe);
    const words = {
      it: {prefix: 'Riferimento a ', any: 'qualsiasi istanza'},
      en: {prefix: 'Reference to ', any: 'any instance'}
    };
    const text = (lang: 'it' | 'en') => words[lang].prefix + this.referenceLabel + ': ' +
      (labels.length ? labels.map(label => label[lang]).join('; ') : words[lang].any);
    return {
      id, type: 'system', rsqlPF: 'referenceSearch', operator: '==',
      rsqlSF: {entityName: this.referenceControl.value, criteria},
      labelDataMultilingual: {it: text('it'), en: text('en')}
    } as unknown as IFilter;
  }

  // ---------------------------------------------------------- general filters

  private buildGeneralFilters(): void {
    const research = cloneDeep(this._zStoreSrv.getClientConfig('research') || {});
    delete research['entity']; // sostituito dalla tendina Entità
    // l'etichetta del filtro "Item" arriva dalla configurazione del server: qui si mostra "Istanze"
    if (research['item']?.labelMultilingual) {
      research['item'].labelMultilingual.it = 'Istanze';
    }
    // voci del filtro "Item" (rsql ==0..==3): testo preso dai file i18n nella lingua corrente
    const itemOptionKeys: {[rsql: string]: string} = {
      '==0': 'sinergia-client.search.item-option.all',
      '==1': 'sinergia-client.search.item-option.mine',
      '==2': 'sinergia-client.search.item-option.team',
      '==3': 'sinergia-client.search.item-option.favorites'
    };
    for (const option of research['item']?.filterDataList ?? []) {
      const key = itemOptionKeys[option.filterDataCatalog?.rsql];
      if (key && option.filterDataCatalog.labelDataMultilingual) {
        option.filterDataCatalog.labelDataMultilingual[this.language] = this._translate.instant(key);
      }
    }
    this.filters = research;
    this.filterNames = Object.keys(research);
    for (const name of this.filterNames) {
      const filter = research[name];
      if (filter.type === 'checkbox') {
        for (const voice of filter.filterDataList) {
          this.generalForm.addControl(this.checkboxName(name, voice), new UntypedFormControl(
            this.isRequiredWorkflowState(name, voice) || voice.filterDataCatalog.selected === '1'
          ));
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

  /** Gli stati sono riconosciuti dai codici RSQL di configurazione, non dalle etichette tradotte. */
  isRequiredWorkflowState(filterName: string, voice: any): boolean {
    const filter = this.filters[filterName];
    const rsql = voice?.filterDataCatalog?.rsql;
    return filter?.rsql === 'workflow_ended' && (rsql === '==false' || rsql === '==true');
  }

  private ensureRequiredWorkflowStatesSelected(): void {
    for (const name of this.filterNames) {
      const filter = this.filters[name];
      if (filter.type !== 'checkbox') {
        continue;
      }
      for (const voice of filter.filterDataList) {
        if (this.isRequiredWorkflowState(name, voice)) {
          this.generalForm.get(this.checkboxName(name, voice))?.setValue(true, {emitEvent: false});
        }
      }
    }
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
    this.folderTypeControl.setValue('', {emitEvent: false});
    this.folderFields = [];
    this.folderTypeError = '';
    this.fields = [];
    this.pendingReference = null;
    this.referenceControl.setValue('', {emitEvent: false});
    this.referenceFields = [];
    this.loadingReference = false;
    this.referenceError = false;
    this.referenceUnavailable = false;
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
    this.ensureRequiredWorkflowStatesSelected();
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
      (this.scopeModeControl.value === 'type' && (!this.folderTypeControl.value || this.folderFields.some(field => this.rangeError(field)))) ||
      this.fields.some(field => this.rangeError(field)) ||
      this.referenceFields.some(field => this.rangeError(field));
  }

  search(): void {
    this.submitted = true;
    if (this.hasErrors() || this.searching || this.referencePending) {
      return;
    }
    if (this.scopeModeControl.value !== 'type') {
      this.runSearch();
      return;
    }
    // per tipo di cartella: prima si trovano le cartelle, poi si cercano le istanze al loro interno
    this.searching = true;
    this.folderTypeError = '';
    let counter = 100000;
    this.findFoldersByType(this.folderTypeControl.value, () => counter++).subscribe({
      next: folders => {
        this.searching = false;
        if (folders.length === 0) {
          this.folderTypeError = this._translate.instant('sinergia-client.folders.scope.type-none');
          return;
        }
        this.runSearch(folders);
      },
      error: error => {
        this.searching = false;
        this.folderTypeError = this._translate.instant(error?.message === 'too-many' ?
          'sinergia-client.folders.scope.type-too-many' : 'sinergia-client.folders.scope.type-search-error');
      }
    });
  }

  private runSearch(typeFolders?: IFolderScopeEntry[]): void {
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

    // I due stati devono essere un solo gruppo OR obbligatorio rispetto agli altri filtri.
    // SearchLogicalCondition.OR unirebbe il gruppo al blocco AND legacy, mentre OR_GROUPED
    // conserva i filtri di entità, testo, date e campi come vincoli aggiuntivi.
    this.ensureRequiredWorkflowStatesSelected();
    for (const name of this.filterNames) {
      const filter = this.filters[name];
      if (filter.type !== 'checkbox' || filter.rsql !== 'workflow_ended') {
        continue;
      }
      const workflowStates = filter.filterDataList
        .filter((voice: any) => this.isRequiredWorkflowState(name, voice))
        .map((voice: any) => {
          const ended = voice.filterDataCatalog.rsql === '==true';
          return {
            id: nextId(),
            type: 'system',
            rsqlPF: filter.rsql,
            rsqlSF: ended ? 'true' : 'false',
            operator: '==',
            fieldName: 'taskSummary.status',
            operationType: ended ? 'IN' : 'NIN',
            logicalCondition: 'OR_GROUPED',
            value: ['Completed', 'Aborted'],
            labelDataMultilingual: {
              it: filter.labelMultilingual.it + COND_SEARCH_MULTILINGUAL['=='].it +
                voice.filterDataCatalog.labelDataMultilingual.it,
              en: filter.labelMultilingual.en + COND_SEARCH_MULTILINGUAL['=='].en +
                voice.filterDataCatalog.labelDataMultilingual.en
            }
          };
        });
      if (workflowStates.length > 1) {
        pushSearchCriteria(workflowStates);
      } else if (workflowStates.length === 1) {
        // Mantieni la condizione configurata disponibile se un ambiente ha un catalogo incompleto.
        pushSearchCriteria({...workflowStates[0], logicalCondition: 'AND'});
      }
    }

    // filtri generali
    for (const name of this.filterNames) {
      const filter = this.filters[name];
      if (filter.type === 'checkbox') {
        for (const voice of filter.filterDataList) {
          const rsql: string = voice.filterDataCatalog.rsql;
          if (this.isRequiredWorkflowState(name, voice)) {
            continue; // aggiunti sopra come un unico gruppo OR
          }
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
    if (typeFolders) {
      pushSearchCriteria(this.buildFolderScopeFilter(nextId(), typeFolders));
    } else if (this.activeFolderScope().length > 0) {
      pushSearchCriteria(this.buildFolderScopeFilter(nextId()));
    }

    // campi dell'entità
    for (const field of this.fields) {
      const built = buildFieldFilter(field, this._datePipe, nextId);
      if (built) {
      pushSearchCriteria(built);
      }
    }

    // ricerca per referenza: attiva solo con una destinazione scelta, anche senza criteri
    if (this.referenceControl.value) {
      pushSearchCriteria(this.buildReferenceFilter(nextId()));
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
      filters: tabFilters,
      referenceSummary: this.referenceControl.value ? this.buildReferenceSummary() : null
    });
    this._zStoreSrv.setEntitysState(entityName, filters);
    this._zStoreSrv.setCurrentStateProperty('entityName', entityName);
    this._sinergiaSrv.executeNavigate(widgets[entityName].path);
  }

  // ----------------------------------------------------------------- settings

  private saveSettings(): void {
    this.ensureRequiredWorkflowStatesSelected();
    const fields: {[name: string]: any} = {};
    for (const field of this.fields) {
      fields[field.name] = field.group.getRawValue();
    }
    const folderFields: {[name: string]: any} = {};
    for (const field of this.folderFields) {
      folderFields[field.name] = field.group.getRawValue();
    }
    const referenceFields: {[name: string]: any} = {};
    for (const field of this.referenceFields) {
      referenceFields[field.name] = field.group.getRawValue();
    }
    this._zStoreSrv.setAdvancedSearchSettings(SEARCH_PAGE_SETTINGS_KEY, {
      reference: {entity: this.referenceControl.value || '', fields: referenceFields},
      entity: this.entityControl.value,
      general: this.generalForm.getRawValue(),
      folderScope: {
        mode: this.scopeModeControl.value,
        folders: this.folderScope,
        includeSubfolders: !!this.includeSubfoldersControl.value,
        folderType: this.folderTypeControl.value,
        folderFields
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
    this.ensureRequiredWorkflowStatesSelected();
    const scope = saved.folderScope;
    if (scope?.mode === 'folders' && Array.isArray(scope.folders) && scope.folders.length > 0) {
      this.folderScope = scope.folders.slice(0, FOLDER_SCOPE_MAX);
      this.scopeModeControl.setValue('folders', {emitEvent: false});
      this.includeSubfoldersControl.setValue(!!scope.includeSubfolders);
    }
    if (scope?.mode === 'type' && scope.folderType && this.folderTypes.some(t => t.key === scope.folderType)) {
      this.scopeModeControl.setValue('type', {emitEvent: false});
      this.folderTypeControl.setValue(scope.folderType, {emitEvent: false});
      this.onFolderTypeChanged(scope.folderType, false, scope.folderFields ?? {});
    }
    if (saved.reference?.entity && typeof saved.reference.entity === 'string') {
      this.pendingReference = {entity: saved.reference.entity, fields: saved.reference.fields ?? {}};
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
