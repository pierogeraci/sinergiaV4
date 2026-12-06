import {Component, Input, OnChanges} from '@angular/core';

// services
import {TranslateService} from '@ngx-translate/core';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';

// models
import {IFolderEntityComponent, IFolderEntityConfig, IFolderItem, IFolderNode, IFolderPathNode} from '../../sinergia-folders.models';

/** Proprietà di sistema di creazione e modifica: mostrate a parte, non fra i campi. */
export const FOLDER_AUDIT_FIELDS = ['creationDate', 'creationUser', 'modificationDate', 'modificationUser'];

export type FolderFieldKind = 'date' | 'datetime' | 'text';

export interface IFolderDetailField {
  name: string;
  label: string;
  kind: FolderFieldKind;
  /** Testo per i campi non data; valore grezzo per le date (formattate nel template). */
  value: unknown;
  datePattern: string | null;
  empty: boolean;
}

/**
 * Scheda Dettaglio della pagina Cartelle: dati generali della cartella e campi
 * della sua entità che il profilo può vedere. Componente di sola presentazione:
 * la lettura avviene nella pagina, che la condivide con l'intestazione.
 */
@Component({
  selector: 'sinergia-folder-detail',
  templateUrl: './sinergia-folder-detail.component.html',
  styleUrls: ['./sinergia-folder-detail.component.scss']
})
export class SinergiaFolderDetailComponent implements OnChanges {

  @Input() node: IFolderNode;
  @Input() entityLabel = '';
  @Input() path: IFolderPathNode[] | null = null;
  @Input() pathError = false;
  @Input() item: IFolderItem | null = null;
  @Input() itemLoading = false;
  @Input() itemError = false;
  /** null = configurazione dell'entità non disponibile. */
  @Input() config: IFolderEntityConfig | null = null;

  fields: IFolderDetailField[] = [];
  /** I campi non sono determinabili (permessi o configurazione assenti). */
  fieldsUnavailable = false;

  constructor(private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _translate: TranslateService) {
  }

  ngOnChanges(): void {
    this.buildFields();
  }

  pathText(): string {
    return (this.path || []).map(step => step.title).join(' › ');
  }

  auditValue(name: string): unknown {
    return this.item?.data?.[name] ?? null;
  }

  /**
   * Solo le proprietà dell'entità visibili al profilo, nell'ordine configurato.
   * Senza elenco dei campi visibili o senza configurazione non si mostra nulla (mai tutto).
   */
  private buildFields(): void {
    this.fields = [];
    this.fieldsUnavailable = false;
    if (!this.item) {
      return;
    }
    const visible = this.item.permissions?.visible;
    const components = this.config?.entityComponentList;
    if (!Array.isArray(visible) || !Array.isArray(components)) {
      this.fieldsUnavailable = true;
      return;
    }
    this.fields = components
      .filter(component => component?.componentType === 'property'
        && !FOLDER_AUDIT_FIELDS.includes(component.name)
        && visible.includes(component.name))
      .sort((a, b) => (a.order ?? 0) - (b.order ?? 0))
      .map(component => this.toField(component));
  }

  private toField(component: IFolderEntityComponent): IFolderDetailField {
    const raw = this.item?.data?.[component.name];
    const kind: FolderFieldKind = component.type === 'datetime' ? 'datetime' : component.type === 'date' ? 'date' : 'text';
    const value = kind === 'text' ? this.toText(raw) : raw;
    return {
      name: component.name,
      label: this.label(component.labelMultilingual) || component.name,
      kind,
      value,
      datePattern: component.entityComponentWidget?.datePattern || null,
      empty: value === null || value === undefined || value === ''
    };
  }

  private toText(raw: unknown): string {
    if (raw === null || raw === undefined) {
      return '';
    }
    if (typeof raw === 'boolean') {
      return this._translate.instant(raw ? 'sinergia-client.folders.yes' : 'sinergia-client.folders.no');
    }
    const text = this._zUtilitiesSrv.getObjValue(raw);
    return typeof text === 'boolean' ? this._translate.instant(text ? 'sinergia-client.folders.yes' : 'sinergia-client.folders.no') : String(text ?? '').trim();
  }

  private label(labels: {it?: string; en?: string} | null | undefined): string {
    const language = this._zLocaleSrv.getCurrentLanguage();
    return (language === 'en' ? labels?.en : labels?.it) || labels?.it || labels?.en || '';
  }
}
