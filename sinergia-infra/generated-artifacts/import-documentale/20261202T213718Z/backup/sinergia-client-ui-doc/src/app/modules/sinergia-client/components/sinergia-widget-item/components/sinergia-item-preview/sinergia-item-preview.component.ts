import {Component, EventEmitter, Input, OnChanges, OnDestroy, Output, SimpleChanges, ViewEncapsulation} from '@angular/core';
import {HttpResponse} from '@angular/common/http';
import {DomSanitizer, SafeResourceUrl} from '@angular/platform-browser';
import {Subscription} from 'rxjs';

import {SinergiaAssetHttpService} from '../../../../../sinergia-common/components/sinergia-asset/services/sinergia-asset-http.service';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaService} from '../../../../../../services/sinergia.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';
import {ASSET_PREVIEW_PATH} from '../../../../../../config/config';
import {IItem} from '../../../../../../models';

/** Riga della tabella dei metadati dell'asset. */
interface IPreviewMetadataRow {
  label: string;
  value: string;
}

/** Campi tecnici dell'asset che non sono metadati da mostrare. */
const TECHNICAL_FIELDS = ['resources', 'jcrUUID', 'itemId', 'entityName', 'entityJcrName', 'entityLabelMultilingual',
  'sinergiaAssetVersion', 'permissions', 'actions', 'owner', 'locked', 'favorite', 'repr'];

/** Proprietà di audit virtuali: mostrate solo se valorizzate. */
const AUDIT_FIELDS = ['creationDate', 'modificationDate', 'creationUser', 'modificationUser'];

/** Oltre questa dimensione il PDF non viene letto per contare le pagine. */
const MAX_PAGE_COUNT_BYTES = 30 * 1024 * 1024;

/**
 * Tab «Anteprima» della pagina del record: anteprima del documento allegato
 * (entità di tipo asset contenuta nel record) e tabella dei suoi metadati.
 * La visibilità segue i permessi del record sull'entità asset e quelli restituiti
 * dal servizio degli asset, come nel tab dei documenti.
 */
@Component({
  selector: 'sinergia-item-preview',
  templateUrl: './sinergia-item-preview.component.html',
  styleUrls: ['./sinergia-item-preview.component.scss'],
  encapsulation: ViewEncapsulation.None
})
export class SinergiaItemPreviewComponent implements OnChanges, OnDestroy {

  /** Dati originali del record (permessi completi, non quelli della modalità lettura). */
  @Input() item: IItem;
  /** Numero di documenti allegati, mostrato sul tab «Documenti e collegamenti». */
  @Output() assetCount = new EventEmitter<number>();
  /** Documenti visibili del record (con nome, descrizione e data) per il tab «Documenti e collegamenti». */
  @Output() assetsChange = new EventEmitter<any[]>();
  /** Mostra a destra i metadati del documento (tab «Anteprima»); negli altri tab a destra va il contenuto proiettato. */
  @Input() showSummary = true;

  language: string;
  isLoading = false;
  loadError = false;
  assets: any[] = [];
  selectedAsset: any = null;
  entityLabel = '';
  metadata: IPreviewMetadataRow[] = [];
  canView = false;

  previewKind: 'loading' | 'pdf' | 'image' | 'none' = 'none';
  pdfSrc: SafeResourceUrl = null;
  imageSrc = '';
  page = 1;
  pageCount: number = null;

  private loadedKey: string = null;
  private objectUrl: string = null;
  private visibleEntities: string[] = [];
  private subscriptions: Subscription[] = [];
  private previewSubscription: Subscription;
  private previewRequest = 0;

  constructor(private _zAssetHttpSrv: SinergiaAssetHttpService,
              private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zUtilitiesSrv: SinergiaUtilitiesService,
              private _sinergiaSrv: SinergiaService,
              private _sanitizer: DomSanitizer) {
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (!changes.item) {
      return;
    }
    const data: any = this.item?.data;
    if (!data?.jcrUUID) {
      this.reset();
      return;
    }
    // ricaricare solo quando cambiano il record o i suoi documenti (ad esempio dopo un salvataggio)
    const key = data.jcrUUID + '|' + JSON.stringify(data.sinergiaFileAsset ?? null) + '|' + (data.modificationDate ?? '');
    if (key !== this.loadedKey) {
      this.loadedKey = key;
      this.loadAssets();
    }
  }

  ngOnDestroy(): void {
    this.subscriptions.forEach(sub => sub.unsubscribe());
    this.previewSubscription?.unsubscribe();
    this.releaseObjectUrl();
  }

  /** Ricarica i documenti; con selectFirst mostra il principale (primo della lista). */
  reload(selectFirst = false): void {
    this.selectFirstOnLoad = selectFirst;
    this.loadAssets();
  }

  private selectFirstOnLoad = false;

  /** Carica gli asset del record e i relativi permessi. */
  private loadAssets(): void {
    this.isLoading = true;
    this.loadError = false;
    const data = this.item.data;
    this.subscriptions.push(
      this._zAssetHttpSrv.getAssetAll(data.jcrUUID, data.entityJcrName)
        .subscribe((response: any) => {
          this.isLoading = false;
          // entità asset visibili: permesso del record e, se presente, permesso restituito dal servizio
          const itemVisible = this.item?.permissions?.visible || [];
          const assetEntities = new Set<string>([
            ...this.configuredAssetEntities(),
            ...Object.keys(response?.permissions || {})
          ]);
          this.visibleEntities = [...assetEntities]
            .filter(entity => itemVisible.includes(entity)
              && (!response?.permissions?.[entity] || (response.permissions[entity].visible || []).includes(entity)));
          this.assets = (response?.assetList || [])
            .filter(asset => this.visibleEntities.includes(asset?.entityJcrName));
          this.canView = this.visibleEntities.length > 0;
          this.assetCount.emit(this.assets.length);
          this.assetsChange.emit(this.assets.map(asset => ({
            asset,
            name: this.assetName(asset),
            description: this.assetDescription(asset),
            date: this.assetDate(asset),
            principal: this.isPrincipal(asset)
          })));
          const previousId = this.selectFirstOnLoad ? null : this.selectedAsset?.jcrUUID;
          this.selectFirstOnLoad = false;
          this.selectAsset(this.assets.find(asset => asset.jcrUUID === previousId) || this.assets[0] || null);
        }, () => {
          this.isLoading = false;
          this.loadError = true;
          this.assets = [];
          this.assetCount.emit(0);
          this.assetsChange.emit([]);
          this.selectAsset(null);
        })
    );
  }

  /** Entità di tipo asset contenute nell'entità del record. */
  private configuredAssetEntities(): string[] {
    const entityName = this.item?.data?.entityJcrName;
    const config = this._zStoreSrv.getEntityConfig(entityName) || this._zStoreSrv.getWidgetConfig(entityName);
    return (config?.entityComponentList || [])
      .filter(prop => prop.componentType === 'containedEntity' && prop.type === 'asset')
      .map(prop => prop.name);
  }

  private reset(): void {
    this.loadedKey = null;
    this.assets = [];
    this.canView = false;
    this.selectAsset(null);
  }

  /** Seleziona il documento da mostrare. */
  selectAsset(asset: any): void {
    this.selectedAsset = asset;
    this.metadata = [];
    this.entityLabel = '';
    this.page = 1;
    this.pageCount = null;
    this.previewSubscription?.unsubscribe();
    this.releaseObjectUrl();
    this.pdfSrc = null;
    this.imageSrc = '';
    this.previewKind = 'none';
    if (!asset) {
      return;
    }

    const config = this._zStoreSrv.getEntityConfig(asset.entityJcrName) || this._zStoreSrv.getWidgetConfig(asset.entityJcrName);
    this.entityLabel = this.text(asset.entityLabelMultilingual) || this.text(config?.labelMultilingual) || asset.entityJcrName;
    this.metadata = this.buildMetadata(asset, config);
    this.loadPreview(asset);
  }

  /** Metadati: campi dell'entità asset configurata, poi le informazioni del file. */
  private buildMetadata(asset: any, config: any): IPreviewMetadataRow[] {
    const rows: IPreviewMetadataRow[] = [];
    const properties = (config?.entityComponentList || [])
      .filter(prop => prop.componentType === 'property'
        && !TECHNICAL_FIELDS.includes(prop.name)
        && !prop.entityComponentRelated
        && !prop.idComponentRelated);
    for (const prop of properties) {
      const label = this.text(prop.entityComponentFormConfig?.labelMultilingual) || this.text(prop.labelMultilingual) || prop.name;
      const value = this.format(asset[prop.name] !== undefined ? asset[prop.name] : asset.data?.[prop.name], prop.type);
      // le proprietà di audit sono virtuali: senza valore nella risposta non hanno nulla da dire
      if (value === '—' && AUDIT_FIELDS.includes(prop.name)) {
        continue;
      }
      rows.push({label, value});
    }

    // proprietà valorizzate dal servizio ma assenti nella configurazione caricata
    if (properties.length === 0) {
      for (const name of Object.keys(asset)) {
        if (!TECHNICAL_FIELDS.includes(name) && typeof asset[name] !== 'object') {
          rows.push({label: name.charAt(0).toUpperCase() + name.slice(1), value: this.format(asset[name])});
        }
      }
    }

    const resources = asset.resources || {};
    const addFileRow = (label: string, value: string) => {
      if (!rows.some(row => row.label.toLowerCase() === label.toLowerCase())) {
        rows.push({label, value});
      }
    };
    addFileRow('Nome file', this.format(resources.originalFilename));
    addFileRow('Formato', this.fileFormat(resources));
    addFileRow('Dimensione', this.fileSize(resources.fileSize));
    addFileRow('Versione', this.format(resources.version || asset.sinergiaAssetVersion || '1.0'));
    return rows;
  }

  /** Il primo documento visibile è il documento principale del record. */
  isPrincipal(asset: any): boolean {
    return !!asset && this.assets[0] === asset;
  }

  /** Pannello di anteprima: sempre visibile a sinistra in tutti i tab (senza documenti mostra lo stato vuoto). */
  get panelVisible(): boolean {
    return true;
  }

  /** «Documento principale · PDF · 1,7 MB» per l'elenco dei documenti. */
  assetDescription(asset: any): string {
    const resources = asset?.resources || {};
    return [this.isPrincipal(asset) ? 'Documento principale' : 'Documento', this.fileFormat(resources), this.fileSize(resources.fileSize)]
      .filter(part => !!part && part !== '—')
      .join(' · ');
  }

  /** Data di caricamento o ultima modifica del documento. */
  assetDate(asset: any): string {
    const value = asset?.modificationDate || asset?.creationDate || asset?.resources?.creationDate;
    const text = this.format(value, 'date');
    return text === '—' ? '' : text;
  }

  /** Scarica il contenuto originale per l'anteprima nel browser. */
  private loadPreview(asset: any): void {
    const requestId = ++this.previewRequest;
    this.previewKind = 'loading';
    this.previewSubscription =
      this._zAssetHttpSrv.getPreviewAssetFile(asset.jcrUUID, asset.resources?.version || undefined)
        .subscribe((response: HttpResponse<Blob>) => {
          if (requestId !== this.previewRequest) {
            return;
          }
          const body = response?.body;
          const contentType = (response?.headers?.get('content-type') || '').split(';')[0].trim().toLowerCase();
          if (!body || !body.size) {
            this.previewKind = 'none';
            return;
          }
          this.objectUrl = window.URL.createObjectURL(body);
          if (contentType.startsWith('image/')) {
            this.imageSrc = this.objectUrl;
            this.previewKind = 'image';
          } else if (contentType === 'application/pdf') {
            this.previewKind = 'pdf';
            this.updatePdfSrc();
            this.countPdfPages(body, requestId);
          } else {
            this.previewKind = 'none';
          }
        }, () => {
          if (requestId === this.previewRequest) {
            this.previewKind = 'none';
          }
        });
  }

  /** Conta le pagine del PDF leggendo gli oggetti /Type /Page (indicativo, solo per la navigazione). */
  private countPdfPages(blob: Blob, requestId: number): void {
    if (blob.size > MAX_PAGE_COUNT_BYTES) {
      return;
    }
    blob.text().then(content => {
      if (requestId !== this.previewRequest) {
        return;
      }
      // il nodo radice /Pages dichiara il totale in /Count; in mancanza si contano gli oggetti /Page
      const counts = [
        ...Array.from(content.matchAll(/\/Type\s*\/Pages\b[^>]*?\/Count\s+(\d+)/g)),
        ...Array.from(content.matchAll(/\/Count\s+(\d+)[^>]*?\/Type\s*\/Pages\b/g))
      ].map(match => Number(match[1]));
      const pageObjects = content.match(/\/Type\s*\/Page(?![a-zA-Z])/g)?.length || 0;
      this.pageCount = counts.length > 0 ? Math.max(...counts) : (pageObjects || null);
    }).catch(() => this.pageCount = null);
  }

  private updatePdfSrc(): void {
    if (!this.objectUrl) {
      return;
    }
    this.pdfSrc = this._sanitizer.bypassSecurityTrustResourceUrl(`${this.objectUrl}#page=${this.page}&toolbar=0&navpanes=0&view=FitH`);
  }

  changePage(delta: number): void {
    const next = this.page + delta;
    if (next < 1 || (!!this.pageCount && next > this.pageCount)) {
      return;
    }
    this.page = next;
    this.updatePdfSrc();
  }

  /** Scarica il file completo. */
  download(asset: any = this.selectedAsset): void {
    if (!asset) {
      return;
    }
    this._zAssetHttpSrv.getDownloadAssets(asset.jcrUUID, asset.resources?.version || undefined)
      .subscribe((blob: Blob) => {
        const url = window.URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = asset.resources?.originalFilename || asset.titolo || 'documento';
        document.body.appendChild(anchor);
        anchor.click();
        anchor.remove();
        setTimeout(() => window.URL.revokeObjectURL(url), 1000);
        this._zUtilitiesSrv.viewSnackBar('done', {it: 'Download avviato', en: 'Download started'});
      }, () => {
        this._zUtilitiesSrv.viewSnackBar('error', {it: 'Impossibile scaricare il documento', en: 'Unable to download the document'});
      });
  }

  /** Stampa il documento mostrato in anteprima. */
  print(): void {
    if (!this.objectUrl || (this.previewKind !== 'pdf' && this.previewKind !== 'image')) {
      return;
    }
    const frame = document.createElement('iframe');
    frame.style.position = 'fixed';
    frame.style.width = '0';
    frame.style.height = '0';
    frame.style.border = '0';
    frame.src = this.objectUrl;
    frame.onload = () => {
      try {
        frame.contentWindow.focus();
        frame.contentWindow.print();
      } catch (error) {
        window.open(this.objectUrl, '_blank');
      }
      setTimeout(() => frame.remove(), 60000);
    };
    document.body.appendChild(frame);
  }

  /** Apre la pagina di anteprima completa con versioni e operazioni sul documento. */
  openFullPreview(asset: any = this.selectedAsset): void {
    if (!asset) {
      return;
    }
    const permissions: any = {};
    for (const [key, value] of Object.entries(this.item.permissions || {})) {
      permissions[key] = (value as string[] || []).includes(asset.entityJcrName);
    }
    const collectionName = (this.item?.data?.entityJcrName || '') + 'Instances';
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setCurrentStateProperty('assetState', {
      idAsset: asset.jcrUUID,
      collectionName,
      permissions,
      consultation: !!this._zStoreSrv.getAssetsState('consultation'),
      assetChanged: false
    });
    this._sinergiaSrv.executeNavigateToPreview(ASSET_PREVIEW_PATH, asset.jcrUUID, {collectionName});
  }

  get fileSummary(): string {
    const resources = this.selectedAsset?.resources || {};
    return [resources.originalFilename || this.selectedAsset?.titolo, this.fileFormat(resources), this.pageCount ? `${this.pageCount} pagine` : null]
      .filter(part => !!part && part !== '—')
      .join(' · ');
  }

  assetName(asset: any): string {
    return asset?.titolo || asset?.resources?.originalFilename || this.text(asset?.entityLabelMultilingual) || 'Documento';
  }

  private fileFormat(resources: any): string {
    const ext = (resources?.fileExtension || '').replace('.', '').toUpperCase();
    return ext || '—';
  }

  private fileSize(size: any): string {
    const bytes = Number(size?.$numberLong ?? size);
    if (!bytes || isNaN(bytes)) {
      return '—';
    }
    const units = ['B', 'KB', 'MB', 'GB'];
    let value = bytes;
    let unit = 0;
    while (value >= 1024 && unit < units.length - 1) {
      value /= 1024;
      unit++;
    }
    return `${value.toLocaleString('it-IT', {maximumFractionDigits: unit === 0 ? 0 : 1})} ${units[unit]}`;
  }

  private text(value: any): string {
    if (!value) {
      return '';
    }
    if (typeof value === 'string') {
      return value;
    }
    return value[this.language] || value.it || value.en || '';
  }

  /** Rende leggibile il valore di un metadato. */
  private format(value: any, type?: string): string {
    if (value === null || value === undefined || value === '' || (Array.isArray(value) && value.length === 0)) {
      return '—';
    }
    if (typeof value === 'boolean') {
      return value ? 'Sì' : 'No';
    }
    if (Array.isArray(value)) {
      return value.map(elem => this.format(elem)).join(', ');
    }
    if (typeof value === 'object') {
      if (value.repr) {
        return this.text(value.repr) || '—';
      }
      if (value.value) {
        return this.format(value.value);
      }
      if (value.it || value.en) {
        return this.text(value);
      }
      return '—';
    }
    const text = String(value);
    if ((type === 'date' || type === 'datetime' || /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/.test(text)) && !isNaN(Date.parse(text))) {
      const date = new Date(text);
      const day = date.toLocaleDateString('it-IT');
      return type === 'date' ? day : `${day} ${date.toLocaleTimeString('it-IT', {hour: '2-digit', minute: '2-digit'})}`;
    }
    return text;
  }

  private releaseObjectUrl(): void {
    if (!!this.objectUrl) {
      window.URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
    }
  }
}
