import {ChangeDetectorRef, Component, HostListener, OnDestroy, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {Observable} from 'rxjs';
import {map} from 'rxjs/operators';
import {CdkDragDrop} from '@angular/cdk/drag-drop';
import {
  WidgetInsertNewAccordionComponent
} from "./components/widget-insert-new-accordion/widget-insert-new-accordion.component";
import {ENTITY_MANAGE, Z_CONFIRM_DIALOG_CONFIG, ZW_NEW_ACCORDION_DIALOG_CONFIG} from "../../../shared/models/settings";
import {IAccordionComponent, IComponents, IEntity, ILayout} from "../../models/interfaces";
import {MatDialog} from "@angular/material/dialog";
import {MAT_TOOLTIP_DEFAULT_OPTIONS, MatTooltipDefaultOptions} from "@angular/material/tooltip";
import {SYSTEM_PERMISSION} from "../../models/settings";
import {ActivatedRoute, Router} from "@angular/router";
import {HttpEntityService} from "../../services/http-entity.service";
import {HttpLayoutService} from "../../services/http-layout.service";
import {ManageEntityMenuService} from "../../services/manage-entity-menu.service";
import {SnackbarService} from "../../../shared/components/widget-snackbar/services/snackbar.service";
import {
  DEFAULT_FIELD_WIDTH, fieldsInRow, getRows, GRID_COLUMNS, GridErrorCode, GridIssue, GridResult, insertField,
  insertRowAt, LAYOUT_DEVICES,
  moveToRow, nextRow, normalizeRows, placeAt, removeField, resizeField, setSpan, validateLayout, widthOf
} from "../../utils/layout-grid";
import {
  WidgetConfirmDialogComponent
} from "../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component";
import {EditorSection, LayoutDevice, LayoutEditorStore} from "./layout-editor.store";
import {HasUnsavedChanges} from "../../utils/unsaved-changes.guard";

/** Riga di destinazione di un rilascio: una riga esistente o una riga nuova in fondo alla sezione */
/** Riga di destinazione: esistente, nuova in fondo alla sezione, oppure nuova inserita prima di una riga */
export type DropRow = number | 'new' | { before: number };

/** Campo selezionato nella tela: sezione e componente (gli oggetti campo cambiano a ogni modifica) */
interface FieldSelection {
    section: number;
    componentId: string;
}

/** Anteprima di un ridimensionamento in corso con il mouse */
interface ResizePreview extends FieldSelection {
    endingCol: number;
}

/**
 * Stato di un campo nel pannello dei campi disponibili, per il dispositivo selezionato:
 * - here: già nella tela (non trascinabile, un clic lo seleziona);
 * - other: collocato solo su altri dispositivi (si può aggiungere, ma solo nella stessa sezione: D6);
 * - new: non collocato su nessun dispositivo;
 * - auto: contenuto o asset (D4), gestito automaticamente dal Client fuori dalla griglia, mai collocabile.
 */
export type PaletteState = 'here' | 'other' | 'new' | 'auto';

export interface PaletteEntry {
    component: IComponents;
    state: PaletteState;
    /** Sezione in cui il campo è collocato (su qualsiasi dispositivo), se c'è */
    section: number | null;
    /** Dispositivi su cui il campo è collocato */
    devices: LayoutDevice[];
}

/** Larghezza del campo selezionato su un altro dispositivo (null = non collocato in questa sezione) */
export interface DeviceWidth {
    device: LayoutDevice;
    width: number | null;
}

interface PaletteCache {
    key: unknown[];
    all: PaletteEntry[];
    entries: PaletteEntry[];
    inUse: number;
}

/** Larghezza della tela per dispositivo: un valore dentro la fascia di finestra del Client (D1) */
const CANVAS_WIDTH: Record<string, number> = {mobile: 375, tablet: 680, laptop: 900, desktop: 1140};

@Component({
    selector: 'app-widget-layout-form',
    templateUrl: './widget-layout-form.component.html',
    styleUrls: ['./widget-layout-form.component.scss'],
    standalone: false,
    providers: [
        LayoutEditorStore,
        // i suggerimenti non devono intercettare il puntatore: durante un trascinamento coprirebbero
        // la zona di rilascio sottostante (es. il suggerimento della maniglia di sezione sulla «nuova riga»)
        {
            provide: MAT_TOOLTIP_DEFAULT_OPTIONS,
            useValue: {showDelay: 0, hideDelay: 0, touchendHideDelay: 1500, disableTooltipInteractivity: true} as MatTooltipDefaultOptions
        }
    ]
})
export class WidgetLayoutFormComponent implements OnInit, OnDestroy, HasUnsavedChanges {
    layoutForm!: FormGroup;
    layoutObj: ILayout;
    isLoading = false;
    entityId: string;
    idLayout: string;
    systemEntityFlg: boolean;

    // dispositivi disponibili
    devices: any = {'xs': 'mobile', 'sm': 'tablet', 'md': 'laptop', 'lg': 'desktop'}; // todo export in const

    // dispositivo selezionato
    selectedDevice: any = 'md';

    // colore di background per device
    deviceColor = {
        xs: '#f8d7da',
        sm: '#d1ecf1',
        md: '#d4edda',
        lg: '#fff3cd',
    };

    // colonne della griglia (guida visiva delle righe)
    columnArray = Array.from({length: GRID_COLUMNS});
    allComponents: IComponents[];
    /** Tutti i componenti, comprese le figlie delle strutture (per risalire al campo collocabile) */
    private rawComponents: IComponents[] = [];
    /** Nomi dei campi obbligatori per almeno un'azione dell'entità */
    private requiredNames: string[] = [];

    /** Campo selezionato nella tela */
    selection: FieldSelection | null = null;

    /** Ridimensionamento in corso: mostrato sulla tela, salvato nello store solo al rilascio */
    resizePreview: ResizePreview | null = null;
    private stopResize: (() => void) | null = null;

    /** Testo della ricerca nei campi disponibili */
    fieldSearch = '';

    /** Le modifiche di larghezza valgono anche sugli altri dispositivi dove il campo è collocato */
    applyAllDevices = false;

    /** Elenco del pannello, ricalcolato solo quando cambiano sezioni, dispositivo, ricerca o componenti */
    private paletteCache: PaletteCache | null = null;

    /** Riquadro dei problemi del layout, aperto da un tentativo di salvataggio */
    showIssues = false;

    /** Problemi del layout, ricalcolati solo quando cambiano le sezioni */
    private issuesCache: {sections: readonly EditorSection[]; required: string[]; issues: GridIssue[]} | null = null;

    /**
     * Constructor layout form
     * @param route
     * @param _router
     * @param fb
     * @param _matDialog
     * @param cdRef
     * @param _httpEntitySrv
     * @param _httpLayoutSrv
     * @param _manageEntityMenuSrv
     */
    constructor(private route: ActivatedRoute,
                private _router: Router,
                private fb: FormBuilder,
                private _matDialog: MatDialog,
                private cdRef: ChangeDetectorRef,
                private _httpEntitySrv: HttpEntityService,
                private _httpLayoutSrv: HttpLayoutService,
                private _manageEntityMenuSrv: ManageEntityMenuService,
                private _snackbarSrv: SnackbarService,
                readonly store: LayoutEditorStore
    ) {
        // init var
        this.layoutObj = {} as ILayout;
        this.isLoading = false;
        this.allComponents = [];
        this.idLayout = '';
        this.entityId = '';
        this.systemEntityFlg = false;

    }

    ngOnInit(): void {
        // le sezioni vivono nello store; la form contiene solo il nome
        this.layoutForm = this.fb.group({
            name: [{value: '', disabled: !!this.systemEntityFlg}, Validators.required]
        });


        this.route.paramMap.subscribe(params => {
            this.entityId = params.get('entityId') || '';
            this.idLayout = params.get('id');
            // set systemEntity flag
            this.systemEntityFlg = this._router.url.includes(SYSTEM_PERMISSION);
            // I componenti servono prima del layout: il caricamento distingue i contenuti incorporati
            // (collocabili) da quelli per riferimento (esclusi dalla griglia).
            this.loadRequiredFields();
            this.getAllComponents(() => {
                if (this.idLayout) {
                    this.getLayout();
                } else {
                    this.layoutForm.reset();
                    this.store.load([]);
                }
            });
        });
    }

    /** Sezioni correnti (sola lettura: ogni modifica passa dallo store) */
    get sections(): readonly EditorSection[] {
        return this.store.sections;
    }

    /** Dispositivo modificato in questo momento */
    get currentDevice(): LayoutDevice {
        return this.devices[this.selectedDevice];
    }

    /** Vero se il nome o le sezioni differiscono dall'ultimo stato caricato o salvato */
    hasUnsavedChanges(): boolean {
        return this.store.isDirty || this.layoutForm?.get('name')?.dirty === true;
    }

    /** Chiede conferma prima di lasciare la pagina con modifiche non salvate */
    canDeactivate(): boolean | Observable<boolean> {
        if (!this.hasUnsavedChanges()) {
            return true;
        }
        const dialogRef = this._matDialog.open(WidgetConfirmDialogComponent, {
            ...Z_CONFIRM_DIALOG_CONFIG,
            data: {...Z_CONFIRM_DIALOG_CONFIG.data, message: 'dialog.confirm-dialog.unsaved-layout-message'}
        });
        return dialogRef.afterClosed().pipe(map((response: boolean) => response === true));
    }

    /** Chiusura o ricarica della scheda con modifiche non salvate: avviso del browser */
    @HostListener('window:beforeunload', ['$event'])
    onBeforeUnload(event: BeforeUnloadEvent): void {
        if (this.hasUnsavedChanges()) {
            event.preventDefault();
            event.returnValue = '';
        }
    }

    /** Ctrl/Cmd+Z annulla, Ctrl/Cmd+Shift+Z o Ctrl+Y ripete (non dentro i campi di testo) */
    @HostListener('document:keydown', ['$event'])
    onKeydown(event: KeyboardEvent): void {
        if (this.isTextInput(event.target)) {
            return;
        }
        if (event.key === 'Escape' && this.selection && !this._matDialog.openDialogs.length) {
            this.selection = null;
            return;
        }
        if (!(event.ctrlKey || event.metaKey)) {
            return;
        }
        const key = event.key.toLowerCase();
        if (key === 'z' && !event.shiftKey) {
            event.preventDefault();
            this.undo();
        } else if ((key === 'z' && event.shiftKey) || key === 'y') {
            event.preventDefault();
            this.redo();
        }
    }

    undo(): void {
        if (this.store.undo()) {
            this.selection = null;
            this.cdRef.detectChanges();
        }
    }

    redo(): void {
        if (this.store.redo()) {
            this.selection = null;
            this.cdRef.detectChanges();
        }
    }

    private isTextInput(target: EventTarget | null): boolean {
        const element = target as HTMLElement | null;
        if (!element) {
            return false;
        }
        const tag = element.tagName?.toLowerCase();
        return tag === 'input' || tag === 'textarea' || tag === 'select' || element.isContentEditable === true;
    }

    ngOnDestroy(): void {
        this.stopResize?.();
    }

    /** Larghezza della tela per il dispositivo selezionato */
    get canvasWidth(): number {
        return CANVAS_WIDTH[this.currentDevice];
    }

    /** Restituisce le chiavi di un oggetto (per ngFor) */
    objectKeys(obj: any): string[] {
        return Object.keys(obj);
    }

    /** Ritorna le righe uniche da un array di fields, in ordine */
    getUniqueRows(fields: any[]): number[] {
        return getRows(fields);
    }

    /** Campi di una riga, ordinati per colonna iniziale */
    getFieldsByRow(fields: any[], row: number): any[] {
        return fieldsInRow(fields, row);
    }

    /** Liste a cui una riga può essere collegata: tutte le righe e la palette */
    getRowConnections(): string[] {
        return [...this.getConnectedDropLists(), 'availableList'];
    }

    getConnectedDropLists(): string[] {
        const connected: string[] = [];

        this.sections.forEach((section, ai) => {
            const rows = this.getUniqueRows(section[this.currentDevice]);
            rows.forEach(r => connected.push(`accordion-${ai}-row-${r}`, `accordion-${ai}-gap-${r}`));
            // zona «nuova riga» in fondo a ogni sezione (anche vuota)
            connected.push(`accordion-${ai}-row-new`);
        });

        return connected;
    }


    /** Cambia dispositivo attivo; la selezione resta se il campo è collocato anche lì, nella stessa sezione */
    setDevice(device: string) {
        this.selectedDevice = device;
        const selection = this.selection;
        if (selection && !this.deviceFields(selection.section).some(f => f.componentId === selection.componentId)) {
            this.selection = null;
        }
    }

    /** Posizione del campo nella griglia CSS della riga (con l'eventuale ridimensionamento in corso) */
    gridColumn(sectionIndex: number, field: IAccordionComponent): string {
        return `${field.startingCol} / ${this.displayEndingCol(sectionIndex, field) + 1}`;
    }

    /** Larghezza mostrata del campo, in colonne */
    displayWidth(sectionIndex: number, field: IAccordionComponent): number {
        return this.displayEndingCol(sectionIndex, field) - field.startingCol + 1;
    }

    private displayEndingCol(sectionIndex: number, field: IAccordionComponent): number {
        const preview = this.resizePreview;
        return preview && preview.section === sectionIndex && preview.componentId === field.componentId
            ? preview.endingCol
            : field.endingCol;
    }

    isSelected(sectionIndex: number, field: IAccordionComponent): boolean {
        return this.selection?.section === sectionIndex && this.selection.componentId === field.componentId;
    }

    selectField(sectionIndex: number, field: IAccordionComponent): void {
        this.selection = {section: sectionIndex, componentId: field.componentId};
    }

    /** Icona del tipo di campo */
    fieldIcon(field: IAccordionComponent): string {
        if (field.structProperty) {
            return 'account_tree';
        }
        return field.content ? 'inventory_2' : 'text_fields';
    }

    /** Chiave di traduzione del tipo di campo */
    fieldTypeKey(field: IAccordionComponent): string {
        if (field.structProperty) {
            return 'form.layout.field-type.structure';
        }
        return field.content ? 'form.layout.field-type.content' : 'form.layout.field-type.property';
    }

    /** Toglie un campo dalla sezione per il dispositivo selezionato */
    removeFieldAt(sectionIndex: number, field: IAccordionComponent): void {
        const result = removeField(this.deviceFields(sectionIndex), field);
        if (!result.ok) {
            return;
        }
        if (this.isSelected(sectionIndex, field)) {
            this.selection = null;
        }
        this.applyFields({[sectionIndex]: result.fields});
    }

    /** Frecce sinistra/destra sulla maniglia: larghezza ±1 colonna */
    onResizeKey(event: KeyboardEvent, sectionIndex: number, field: IAccordionComponent): void {
        const delta = event.key === 'ArrowRight' ? 1 : event.key === 'ArrowLeft' ? -1 : 0;
        if (delta !== 0) {
            event.preventDefault();
            event.stopPropagation();
            this.resizeField(sectionIndex, field, delta);
        }
    }

    /**
     * Ridimensionamento con il mouse dalla maniglia destra del campo: la larghezza segue il puntatore
     * a scatti di una colonna, solo dentro lo spazio libero della riga. Un solo passo di annulla al rilascio.
     */
    startResize(event: PointerEvent, sectionIndex: number, field: IAccordionComponent, rowElement: HTMLElement): void {
        if (event.button !== 0) {
            return;
        }
        event.preventDefault();
        event.stopPropagation();
        this.stopResize?.();

        const columnWidth = rowElement.getBoundingClientRect().width / GRID_COLUMNS;
        const startX = event.clientX;
        const fields = this.deviceFields(sectionIndex);
        this.resizePreview = {section: sectionIndex, componentId: field.componentId, endingCol: field.endingCol};

        const move = (e: PointerEvent) => {
            const target = field.endingCol + Math.round((e.clientX - startX) / columnWidth);
            if (target !== this.resizePreview?.endingCol && resizeField(fields, field, target).ok) {
                this.resizePreview = {section: sectionIndex, componentId: field.componentId, endingCol: target};
                this.cdRef.detectChanges();
            }
        };
        const end = () => {
            this.stopResize?.();
        };
        document.addEventListener('pointermove', move);
        document.addEventListener('pointerup', end);
        document.addEventListener('pointercancel', end);

        this.stopResize = () => {
            document.removeEventListener('pointermove', move);
            document.removeEventListener('pointerup', end);
            document.removeEventListener('pointercancel', end);
            this.stopResize = null;
            const preview = this.resizePreview;
            this.resizePreview = null;
            if (preview && preview.endingCol !== field.endingCol) {
                this.resizeField(sectionIndex, field, preview.endingCol - field.endingCol);
            } else {
                this.cdRef.detectChanges();
            }
        };
    }

    /** Riordina le sezioni trascinandole dalla maniglia */
    dropSection(event: CdkDragDrop<readonly EditorSection[]>): void {
        this.selection = null;
        this.store.moveSection(event.previousIndex, event.currentIndex);
    }

    /** Modifica nome ed etichette di una sezione */
    editSection(index: number): void {
        const section = this.sections[index];
        if (!section) {
            return;
        }
        const dialogRef = this._matDialog.open(WidgetInsertNewAccordionComponent, {
            ...ZW_NEW_ACCORDION_DIALOG_CONFIG,
            data: {name: section.name, labelIT: section.labelIT, labelEN: section.labelEN}
        });
        dialogRef.afterClosed().subscribe(result => {
            if (result && (result.name !== section.name || result.labelIT !== section.labelIT || result.labelEN !== section.labelEN)) {
                this.store.updateSections({[index]: {name: result.name, labelIT: result.labelIT, labelEN: result.labelEN}});
                this.cdRef.detectChanges();
            }
        });
    }

    /** Aggiunge una sezione (accordion) */
    addSection(): void {
        const dialogRef = this._matDialog.open(
            WidgetInsertNewAccordionComponent,
            ZW_NEW_ACCORDION_DIALOG_CONFIG
        );

        dialogRef.afterClosed().subscribe(result => {
            if (result) {
                const currentIndex = this.sections.length;

                const newAccordion: EditorSection = {
                    id: null,
                    name: result.name,
                    labelIT: result.labelIT,
                    labelEN: result.labelEN,
                    row: currentIndex,
                    mobile: [],
                    tablet: [],
                    laptop: [],
                    desktop: []
                };

                this.store.addSection(newAccordion);
                this.cdRef.detectChanges();
            }
        });
    }

    /** Rimuove una sezione */
    removeAccordion(index: number): void {
        this.selection = null;
        this.store.removeSection(index);
    }

    /** Sposta sezione su */
    moveAccordionUp(index: number): void {
        this.selection = null;
        this.store.moveSection(index, index - 1);
    }

    /** Sposta sezione giù */
    moveAccordionDown(index: number): void {
        this.selection = null;
        this.store.moveSection(index, index + 1);
    }

    /** Ridimensiona un campo (aumenta/diminuisce la colonna finale) */
    resizeField(sectionIndex: number, fieldRef: any, delta: number): void {
        this.setFieldWidth(sectionIndex, fieldRef, widthOf(fieldRef) + delta);
    }

    /**
     * Imposta la larghezza di un campo tenendo ferma la colonna iniziale. Con «applica a tutti i dispositivi»
     * la stessa larghezza va anche dove il campo è collocato nella stessa sezione su altri dispositivi;
     * dove non entra resta invariata e viene segnalato. Un solo passo di annulla.
     */
    setFieldWidth(sectionIndex: number, field: IAccordionComponent, width: number): void {
        const section = this.sections[sectionIndex];
        if (!section || width === widthOf(field)) {
            return;
        }
        const result = setSpan(this.deviceFields(sectionIndex), field, field.startingCol, field.startingCol + width - 1);
        if (!result.ok) {
            this.notifyGridError(result.error);
            return;
        }
        const change: Partial<EditorSection> = {[this.currentDevice]: normalizeRows(result.fields)};
        let skipped = false;
        if (this.applyAllDevices) {
            LAYOUT_DEVICES.filter(device => device !== this.currentDevice).forEach(device => {
                const fields = section[device] ?? [];
                const other = fields.find(f => f.componentId === field.componentId);
                if (!other || widthOf(other) === width) {
                    return;
                }
                // prima con la stessa colonna iniziale, poi con la stessa colonna finale (campi allineati a destra)
                let applied = setSpan(fields, other, other.startingCol, other.startingCol + width - 1);
                if (!applied.ok) {
                    applied = setSpan(fields, other, other.endingCol - width + 1, other.endingCol);
                }
                if (applied.ok) {
                    change[device] = normalizeRows(applied.fields);
                } else {
                    skipped = true;
                }
            });
        }
        this.store.updateSections({[sectionIndex]: change});
        this.cdRef.detectChanges();
        if (skipped) {
            this._snackbarSrv.viewNotice('info', 'LAYOUT_GRID_APPLY_PARTIAL');
        }
    }

    /** Campo selezionato nel dispositivo corrente */
    get selectedField(): IAccordionComponent | null {
        const selection = this.selection;
        return selection
            ? this.deviceFields(selection.section).find(f => f.componentId === selection.componentId) ?? null
            : null;
    }

    /** Larghezza massima del campo senza spostarne l'inizio né sovrapporsi al campo successivo della riga */
    maxWidth(sectionIndex: number, field: IAccordionComponent): number {
        const nextStart = fieldsInRow(this.deviceFields(sectionIndex), field.row)
            .filter(f => f.componentId !== field.componentId && f.startingCol > field.startingCol)
            .reduce((min, f) => Math.min(min, f.startingCol), GRID_COLUMNS + 1);
        return nextStart - field.startingCol;
    }

    /** Larghezza del campo selezionato sugli altri dispositivi, nella stessa sezione */
    otherDeviceWidths(sectionIndex: number, componentId: string): DeviceWidth[] {
        const section = this.sections[sectionIndex];
        return LAYOUT_DEVICES.filter(device => device !== this.currentDevice).map(device => {
            const field = (section?.[device] ?? []).find(f => f.componentId === componentId);
            return {device, width: field ? widthOf(field) : null};
        });
    }

    /** Chiave di traduzione del nome di un dispositivo */
    deviceLabelKey(device: LayoutDevice): string {
        const key = Object.keys(this.devices).find(k => this.devices[k] === device);
        return 'form.layout.device.' + key;
    }

    /** Campi disponibili filtrati dalla ricerca, con il loro stato */
    get paletteEntries(): PaletteEntry[] {
        return this.palette().entries;
    }

    /** Campi disponibili già collocati sul dispositivo corrente */
    get paletteInUse(): number {
        return this.palette().inUse;
    }

    private palette(): PaletteCache {
        const key = [this.sections, this.currentDevice, this.fieldSearch, this.allComponents];
        if (this.paletteCache && this.paletteCache.key.every((value, i) => value === key[i])) {
            return this.paletteCache;
        }
        const placed = new Map<string, {section: number; devices: Set<LayoutDevice>}>();
        this.sections.forEach((section, si) => LAYOUT_DEVICES.forEach(device => (section[device] ?? []).forEach(f => {
            const entry = placed.get(f.componentId) ?? {section: si, devices: new Set<LayoutDevice>()};
            entry.devices.add(device);
            placed.set(f.componentId, entry);
        })));

        const all = this.allComponents.map((component): PaletteEntry => {
            const where = placed.get(component.id);
            const devices = where ? LAYOUT_DEVICES.filter(d => where.devices.has(d)) : [];
            // D4: solo i contenuti per riferimento restano fuori dalla griglia (sono item della cartella)
            const state: PaletteState = component.content && component.byReference ? 'auto'
                : devices.includes(this.currentDevice) ? 'here' : devices.length ? 'other' : 'new';
            return {component, state, section: where?.section ?? null, devices};
        });
        const query = this.fieldSearch.trim().toLowerCase();
        const entries = query
            ? all.filter(e => [e.component.name, e.component.subName, e.component.enLabel]
                .some(text => (text ?? '').toLowerCase().includes(query)))
            : all;
        this.paletteCache = {key, all, entries, inUse: all.filter(e => e.state === 'here').length};
        return this.paletteCache;
    }

    /** Icona del tipo di un componente disponibile */
    componentIcon(component: IComponents): string {
        if (component.structuredProperties) {
            return 'account_tree';
        }
        return component.content ? 'inventory_2' : 'text_fields';
    }

    /** Clic su un campo già nella tela: lo seleziona e lo porta in vista */
    focusPlaced(entry: PaletteEntry): void {
        if (entry.state !== 'here') {
            return;
        }
        const section = this.sections.findIndex(s => (s[this.currentDevice] ?? []).some(f => f.componentId === entry.component.id));
        if (section < 0) {
            return;
        }
        this.selection = {section, componentId: entry.component.id};
        this.cdRef.detectChanges();
        const element = document.querySelector<HTMLElement>(`[data-field="${section}:${CSS.escape(entry.component.id)}"]`);
        element?.scrollIntoView({block: 'nearest', behavior: 'smooth'});
        element?.focus({preventScroll: true});
    }

    trackByEntry(index: number, entry: PaletteEntry): string {
        return entry.component.id;
    }

    /** Icona del dispositivo */
    getDeviceIcon(device: string): string {
        switch (device) {
            case 'desktop':
                return 'desktop_windows';
            case 'laptop':
                return 'laptop';
            case 'tablet':
                return 'tablet';
            case 'mobile':
                return 'smartphone';
            default:
                return 'devices';
        }
    }

    /**
     * Get layout by id
     */
    getLayout(): void {
        this.isLoading = true;
        this._httpLayoutSrv.getLayout(this.entityId, this.idLayout)
            .subscribe({
                next: (response: ILayout) => {
                    this.layoutObj = response;
                    this.setFormField();
                    this.isLoading = false;
                },
                error: (error: any) => {
                    this.isLoading = false;
                    // visualizzazione errore gestito nel service
                }
            });
    }

    /**
     * Set form field
     * @private
     */
    private setFormField(): void {
        // disabled username field
      this.layoutForm.get('name')?.disable();
      this.layoutForm.get('name')?.setValue(this.layoutObj.name ?? '');
      this.layoutForm.markAsPristine();

      // id della sezione non conservato: il salvataggio lo ha sempre inviato null.
      // Ordine delle sezioni = quello del Client: per `row`, a parità nell'ordine ricevuto
      // (i layout salvati prima dell'editor possono avere `row` non allineato alla lista).
      // D4: i contenuti incorporati si collocano come i campi; quelli per riferimento (o non più
      // presenti nell'entità) non si caricano nella tela, quindi il prossimo salvataggio li toglie.
      const embedded = new Set(this.allComponents.filter(c => c.content && !c.byReference).map(c => c.id));
      const keep = (f: IAccordionComponent) => !f.content || embedded.has(f.componentId);
      const accordions = (this.layoutObj.accordions ?? [])
          .map((accordion, idx) => ({accordion, idx}))
          .sort((a, b) => (a.accordion.row ?? a.idx) - (b.accordion.row ?? b.idx) || a.idx - b.idx)
          .map(entry => entry.accordion);
      this.store.load(accordions.map((accordion, idx): EditorSection => ({
          id: null,
          name: accordion.name ?? '',
          labelIT: accordion.labelIT ?? '',
          labelEN: accordion.labelEN ?? '',
          row: accordion.row ?? idx,
          mobile: (accordion.mobile ?? []).filter(keep),
          tablet: (accordion.tablet ?? []).filter(keep),
          laptop: (accordion.laptop ?? []).filter(keep),
          desktop: (accordion.desktop ?? []).filter(keep)
      })));
    }

    /** Problemi del layout corrente (D5, D6 e geometria), errori prima degli avvisi */
    get layoutIssues(): GridIssue[] {
        if (this.issuesCache?.sections !== this.sections || this.issuesCache?.required !== this.requiredNames) {
            const issues = [...validateLayout(this.sections as EditorSection[]), ...this.requiredNotPlacedIssues()];
            this.issuesCache = {
                sections: this.sections,
                required: this.requiredNames,
                issues: [...issues.filter(i => i.severity === 'error'), ...issues.filter(i => i.severity === 'warning')]
            };
        }
        return this.issuesCache.issues;
    }

    get layoutErrorCount(): number {
        return this.layoutIssues.filter(i => i.severity === 'error').length;
    }

    get layoutWarningCount(): number {
        return this.layoutIssues.length - this.layoutErrorCount;
    }

    /** Vero se la sezione ha errori da mostrare nella tela */
    sectionHasError(index: number): boolean {
        return this.showIssues && this.layoutIssues.some(i => i.severity === 'error'
            && (i.section === index || (i.sections ?? []).includes(index)));
    }

    /** Nome della sezione per i messaggi */
    sectionLabel(index: number): string {
        const section = this.sections[index];
        return section ? (section.labelIT || section.name || `#${index + 1}`) : `#${index + 1}`;
    }

    /** Elenco dei nomi delle sezioni per i messaggi */
    sectionLabels(indexes: number[] | undefined): string {
        return (indexes ?? []).map(i => this.sectionLabel(i)).join(', ');
    }

    /** Nome del campo per i messaggi: dalla configurazione del layout, poi dai componenti dell'entità */
    fieldLabel(componentId: string | undefined): string {
        if (!componentId) {
            return '';
        }
        for (const section of this.sections) {
            for (const device of LAYOUT_DEVICES) {
                const field = (section[device] ?? []).find(f => f.componentId === componentId);
                if (field?.componentName) {
                    return field.componentName;
                }
            }
        }
        return this.allComponents.find(c => c.id === componentId)?.name ?? componentId;
    }

    /** Porta in vista il punto del layout a cui si riferisce un problema (dispositivo, sezione, campo) */
    goToIssue(issue: GridIssue): void {
        const section = this.sections[issue.section];
        if (!section) {
            return;
        }
        const hasField = (device: LayoutDevice) => !!issue.field
            && (section[device] ?? []).some(f => f.componentId === issue.field);
        const device = (issue.device as LayoutDevice | undefined)
            ?? (hasField(this.currentDevice) ? this.currentDevice : LAYOUT_DEVICES.find(hasField));
        if (device && device !== this.currentDevice) {
            this.setDevice(Object.keys(this.devices).find(k => this.devices[k] === device)!);
        }
        this.selection = issue.field && hasField(this.currentDevice)
            ? {section: issue.section, componentId: issue.field}
            : null;
        this.cdRef.detectChanges();
        const target = this.selection
            ? document.querySelector<HTMLElement>(`[data-field="${issue.section}:${CSS.escape(issue.field!)}"]`)
            : document.querySelector<HTMLElement>(`[data-section="${issue.section}"]`);
        target?.scrollIntoView({block: 'nearest', behavior: 'smooth'});
        if (this.selection) {
            target?.focus({preventScroll: true});
        }
    }

    trackByIssue(index: number, issue: GridIssue): string {
        return `${issue.code}:${issue.section}:${issue.device ?? ''}:${issue.field ?? ''}:${issue.row ?? ''}`;
    }

    /**
     * Salva il layout. Gli errori (campi sovrapposti o fuori griglia, doppioni, campo in più sezioni)
     * bloccano il salvataggio; gli avvisi (sezioni senza campi, righe vuote) chiedono conferma.
     */
    saveLayout(): void {
        if (this.layoutForm.invalid || !!this.systemEntityFlg) return;
        if (this.layoutIssues.length) {
            this.showIssues = true;
            return;
        }
        this.persistLayout();
    }

    /** Salva nonostante gli avvisi; mai in presenza di errori */
    saveAnyway(): void {
        if (this.layoutErrorCount > 0) {
            return;
        }
        this.persistLayout();
    }

    /**
     * Invio al server: `row` della sezione = posizione nella lista, righe dei campi compattate (D5).
     * Le stesse correzioni vanno nello store (un passo di annulla), così la tela coincide con il salvato.
     */
    private persistLayout(): void {
        if (this.layoutForm.invalid || !!this.systemEntityFlg) return;

        const normalized = this.sections.map((section: EditorSection, index: number): EditorSection => ({
            ...section,
            row: index,
            mobile: normalizeRows(section.mobile),
            tablet: normalizeRows(section.tablet),
            laptop: normalizeRows(section.laptop),
            desktop: normalizeRows(section.desktop)
        }));
        if (JSON.stringify(normalized) !== JSON.stringify(this.sections)) {
            this.store.commit(normalized);
        }

        const layoutObj: ILayout = {
            id: this.idLayout,
            entityId: this.entityId,
            name: this.layoutForm.get('name')?.value,
            accordions: normalized.map((section: EditorSection) => ({
                id: section.id,
                name: section.name,
                labelIT: section.labelIT,
                labelEN: section.labelEN,
                row: section.row,
                mobile: this.transformComponents(section.mobile),
                tablet: this.transformComponents(section.tablet),
                laptop: this.transformComponents(section.laptop),
                desktop: this.transformComponents(section.desktop)
            }))
        }

        this.showIssues = false;
        this.isLoading = true;
        const request$ = this.idLayout
            ? this._httpLayoutSrv.updateLayout(this.entityId!, layoutObj)
            : this._httpLayoutSrv.saveNewLayout(this.entityId!, layoutObj);

        request$.subscribe({
            next: (response: ILayout) => {
                this.isLoading = false;

                this.entityId = response.entityId;
                this.idLayout = response.id;
                // salvato: la navigazione successiva non deve chiedere conferma
                this.store.markSaved();
                this.layoutForm.markAsPristine();
                this.refreshEntityMenu();
                this._router.navigate([
                    ENTITY_MANAGE + `/${this.entityId}/layout/${this.idLayout}`
                ]);
            },
            error: (error) => {
                this.isLoading = false;
            }
        });
    }

    transformComponents(components: any[]): IAccordionComponent[] {
        return components.map((component, index) => ({
            id: component.id,
            componentId: component.componentId,
            componentName: component.componentName,
            row: component.row,
            startingCol: component.startingCol,
            endingCol: component.endingCol,
            content: component.content,
            property: component.property,
            structProperty: component.structProperty
        }));
    }

    /**
     * Propagate event for refresh menu
     */
    refreshEntityMenu(): void {
        // propagate event for load children property's tree
        const loadChilEntityMenu = {
            action: 'refresh'
        };
        this._manageEntityMenuSrv.setEntityMenu$(loadChilEntityMenu);
    }

    /**
     * Campi obbligatori dell'entità: quelli richiesti da almeno un'azione. Con un layout la form mostra
     * solo i campi collocati, quindi un obbligatorio lasciato fuori bloccherebbe il salvataggio
     * dell'item senza che l'utente lo veda.
     */
    private loadRequiredFields(): void {
        if (!this.entityId) {
            this.requiredNames = [];
            return;
        }
        this._httpEntitySrv.getEntity(this.entityId).subscribe({
            next: (entity: IEntity) => {
                const names = new Set<string>();
                for (const action of entity?.actions ?? []) {
                    for (const component of action?.components ?? []) {
                        if (component?.name) {
                            names.add(component.name);
                        }
                    }
                }
                this.requiredNames = [...names];
                this.cdRef.markForCheck();
            },
            error: () => {
                // errore già notificato dal service: senza azioni non si possono segnalare obbligatori
                this.requiredNames = [];
            }
        });
    }

    /** Avvisi per i campi obbligatori non collocati in alcuna sezione (figlie: conta la struttura) */
    private requiredNotPlacedIssues(): GridIssue[] {
        if (!this.requiredNames.length) {
            return [];
        }
        const placed = new Set<string>();
        for (const section of this.sections) {
            for (const device of LAYOUT_DEVICES) {
                for (const field of section[device] ?? []) {
                    const name = field.componentName
                        ?? this.rawComponents.find(c => c.id === field.componentId)?.name;
                    if (name) {
                        placed.add(name);
                    }
                }
            }
        }
        const issues: GridIssue[] = [];
        for (const name of this.requiredNames) {
            const component = this.rawComponents.find(c => c.name === name);
            // Contenuti incorporati non collocati finiscono comunque nella sezione degli allegati.
            if (component?.content) {
                continue;
            }
            const parent = component?.structuredPropertyParentId
                ? this.rawComponents.find(c => c.id === component.structuredPropertyParentId)
                : undefined;
            const placeableName = parent?.name ?? name;
            if (!placed.has(placeableName)) {
                issues.push({code: 'REQUIRED_NOT_PLACED', severity: 'warning', section: -1,
                    field: (parent ?? component)?.id ?? placeableName});
            }
        }
        return issues;
    }

    /**
     * Loads available components from backend to populate components selection dropdown writable and readable.
     */
    getAllComponents(onLoaded?: () => void): void {
        this.isLoading = true;
        // includeSystem: i campi di audit (creato/modificato il/da) si collocano come gli altri campi
        this._httpEntitySrv.getAllComponentsReadWrite(this.entityId, true)
            .subscribe({
                next: (response: IComponents[]) => {
                    // TODO: deve essere create lato BE un apposito rest che mi restituisca tutte le prop - le figlie di structured, tutte le structured e i contents
                    this.rawComponents = response;
                    this.allComponents = response.filter((elem: IComponents) => !elem.structuredPropertyParentId);

                    this.isLoading = false;
                    onLoaded?.();
                },
                error: (error: any) => {
                    this.isLoading = false;
                    // visualizzazione errore gestito nel service
                }
            });
    }

    /** Mostra il motivo per cui un'operazione sulla griglia non è stata eseguita */
    private notifyGridError(code?: GridErrorCode): void {
        const key = code === 'COLLISION'
            ? 'LAYOUT_GRID_COLLISION'
            : (code === 'OUT_OF_RANGE' || code === 'INVALID_SPAN') ? 'LAYOUT_GRID_OUT_OF_RANGE' : 'LAYOUT_GRID_NO_SPACE';
        this._snackbarSrv.viewNotice('error', key);
    }

    /** Elenco completo dei campi della sezione per il dispositivo selezionato */
    private deviceFields(sectionIndex: number): any[] {
        return this.sections[sectionIndex]?.[this.currentDevice] ?? [];
    }

    /**
     * Scrive i campi del dispositivo selezionato (righe compattate) per una o più sezioni,
     * in un solo passo di annulla/ripeti.
     */
    private applyFields(fieldsBySection: { [sectionIndex: number]: any[] }): void {
        const changes: { [index: number]: Partial<EditorSection> } = {};
        Object.keys(fieldsBySection).forEach(key => {
            const index = Number(key);
            changes[index] = {[this.currentDevice]: normalizeRows(fieldsBySection[index])};
        });
        this.store.updateSections(changes);
        this.cdRef.detectChanges();
    }

    /** Indice della sezione sorgente di un drag, dall'id della lista (accordion-{indice}-row-{riga}) */
    private sourceSection(listId: string): number | null {
        const match = /^accordion-(\d+)-row-/.exec(listId);
        if (!match) {
            return null;
        }
        const index = Number(match[1]);
        return index < this.sections.length ? index : null;
    }

    /**
     * Colonne del rilascio, ricavate dalla geometria della riga (12 colonne con spazio fra le colonne):
     * `pointer` = colonna sotto il puntatore, `pitch` = larghezza di una colonna più lo spazio.
     * Per la zona «nuova riga» si usa una riga della stessa sezione, se c'è, che ha la stessa larghezza.
     */
    private dropColumns(event: CdkDragDrop<any[]>): {pointer: number; pitch: number} {
        const container = event.container.element.nativeElement as HTMLElement;
        const reference = container.classList.contains('grid-row')
            ? container
            : container.closest('.section-card__body')?.querySelector<HTMLElement>('.grid-row') ?? container;
        const rect = reference.getBoundingClientRect();
        const gap = parseFloat(getComputedStyle(reference).columnGap) || 0;
        const pitch = (rect.width + gap) / GRID_COLUMNS;
        const pointer = Math.floor((event.dropPoint.x - rect.left) / pitch) + 1;
        return {pointer: Math.min(GRID_COLUMNS, Math.max(1, pointer)), pitch};
    }

    /**
     * Drop field: opera sempre sull'elenco completo della sezione, mai sull'array filtrato della riga.
     * Il campo va nella colonna in cui viene rilasciato, con la sua larghezza (anche in una riga vuota o
     * in uno spazio libero della stessa riga). Se il rilascio cade sopra un altro campo vale il riordino
     * per posizione nella riga. Rilasciato fra due righe (o prima della prima) il campo occupa da solo una
     * riga nuova in quel punto e le successive scendono. Se l'operazione non è possibile non cambia nulla e
     * viene mostrato il motivo.
     * @param event
     * @param section sezione di destinazione
     * @param row riga di destinazione, 'new' per una riga nuova in fondo alla sezione, {before} per una riga
     * nuova inserita prima della riga indicata
     */
    drop(event: CdkDragDrop<any[]>, section: number, row: DropRow): void {
        const current = this.deviceFields(section);
        const target = row === 'new' ? nextRow(current) : typeof row === 'number' ? row : row.before;
        const columns = this.dropColumns(event);
        // colloca il candidato (già nell'elenco); se il rilascio cade sopra un altro campo decide onCollision
        const place = <T extends IAccordionComponent>(list: T[], candidate: T, startingCol: number,
                                                      onCollision: () => GridResult<T>): GridResult<T> => {
            if (typeof row === 'object') {
                return insertRowAt(list, candidate, row.before, startingCol);
            }
            const placed = placeAt(list, candidate, target, startingCol, columns.pointer);
            return placed.error === 'COLLISION' ? onCollision() : placed;
        };

        if (event.previousContainer.id === 'availableList') {
            const component = event.item.data;
            const placed = this.palette().all.find(e => e.component.id === component.id);
            if (placed?.state === 'here' || placed?.state === 'auto') {
                return;
            }
            // D6: un campo collocato su un altro dispositivo può entrare solo nella sua sezione
            if (placed?.state === 'other' && placed.section !== section) {
                this._snackbarSrv.viewNotice('error', 'LAYOUT_FIELD_OTHER_SECTION');
                return;
            }
            const base = {
                id: null,
                componentId: component.id,
                componentName: component.name,
                content: component.content,
                property: component.properties,
                structProperty: component.structuredProperties
            };
            const created = {...base, row: -1, startingCol: 1, endingCol: DEFAULT_FIELD_WIDTH} as IAccordionComponent;
            // rilascio sopra un campo: primo spazio libero della riga
            const result = place([...current, created], created, columns.pointer,
                () => insertField<IAccordionComponent>(current, base, target));
            if (!result.ok) {
                this.notifyGridError(result.error);
                return;
            }
            this.selection = {section, componentId: component.id};
            this.applyFields({[section]: result.fields});
            return;
        }

        const source = this.sourceSection(event.previousContainer.id);
        const field = event.item.data;
        if (source === null || !this.deviceFields(source).includes(field)) {
            return;
        }
        // colonna iniziale = posizione di partenza più lo spostamento orizzontale del trascinamento
        const startingCol = field.startingCol + Math.round(event.distance.x / columns.pitch);

        if (source === section) {
            const result = place(current, field, startingCol,
                () => moveToRow(current, field, target, row === 'new' ? undefined : event.currentIndex));
            if (!result.ok) {
                this.notifyGridError(result.error);
                return;
            }
            this.applyFields({[section]: result.fields});
            return;
        }

        // da un'altra sezione: la riga di origine non ha significato nella destinazione
        const incoming = {...field, row: -1};
        const result = place([...current, incoming], incoming, startingCol,
            () => moveToRow([...current, incoming], incoming, target, row === 'new' ? undefined : event.currentIndex));
        if (!result.ok) {
            this.notifyGridError(result.error);
            return;
        }
        this.selection = {section, componentId: field.componentId};
        // D6: il campo cambia sezione su tutti i dispositivi; destinazione e sorgente cambiano insieme
        // in un solo passo di annulla
        const sourceChange: Partial<EditorSection> = {
            [this.currentDevice]: normalizeRows(removeField(this.deviceFields(source), field).fields)
        };
        const targetChange: Partial<EditorSection> = {[this.currentDevice]: normalizeRows(result.fields)};
        this.moveOnOtherDevices(source, section, field.componentId, sourceChange, targetChange);
        this.store.updateSections({[section]: targetChange, [source]: sourceChange});
        this.cdRef.detectChanges();
    }

    /**
     * Porta il campo da una sezione all'altra sugli altri dispositivi dove è collocato: in una riga nuova
     * in fondo alla sezione di destinazione, con le stesse colonne (sempre possibile, la riga è vuota).
     */
    private moveOnOtherDevices(source: number, target: number, componentId: string,
                               sourceChange: Partial<EditorSection>, targetChange: Partial<EditorSection>): void {
        LAYOUT_DEVICES.filter(device => device !== this.currentDevice).forEach(device => {
            const sourceFields = this.sections[source]?.[device] ?? [];
            const moving = sourceFields.find(f => f.componentId === componentId);
            if (!moving) {
                return;
            }
            const targetFields = (this.sections[target]?.[device] ?? []).filter(f => f.componentId !== componentId);
            sourceChange[device] = normalizeRows(sourceFields.filter(f => f !== moving));
            targetChange[device] = normalizeRows([...targetFields, {...moving, row: nextRow(targetFields)}]);
        });
    }


    /**
     * Rilascio nella palette: toglie il campo dalla sezione per il dispositivo corrente
     * @param event
     */
    dropAvailable(event: CdkDragDrop<any[]>) {
        if (event.previousContainer === event.container) {
            return;
        }
        const source = this.sourceSection(event.previousContainer.id);
        const field = event.item.data;
        if (source === null) {
            return;
        }
        const result = removeField(this.deviceFields(source), field);
        if (result.ok) {
            this.applyFields({[source]: result.fields});
        }
    }

    /**
     *
     * @param index
     * @param item
     */
    trackByFn(index: number, item: any): any {
        return item?.id || index;
    }

    /** I campi di una sezione sono unici per componente (D6) */
    trackByField(index: number, field: IAccordionComponent): string {
        return field.componentId;
    }

    /**
     * Delete layout
     */
    deleteLayout(): void {
        if (!this.idLayout || !!this.systemEntityFlg) return;

        const config = Z_CONFIRM_DIALOG_CONFIG;
        config.data.message = "dialog.confirm-dialog.delete-layout-message";
        const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
        deleteActionDialog.afterClosed()
            .subscribe((response: boolean) => {
                if (response) {
                    this.isLoading = true;
                    this._httpLayoutSrv.deleteLayout(this.entityId, this.idLayout)
                        .subscribe({
                            next: (response: any) => {
                                // layout eliminato: le modifiche in sospeso non vanno più salvate
                                this.store.load([]);
                                this.layoutForm.markAsPristine();
                                this.refreshEntityMenu();
                                this.isLoading = false;
                                this._router.navigate(['entity-manage/entities']);
                            },
                            error: (error: any) => {
                                this.isLoading = false;
                                // visualizzazione errore gestito nel service
                            }
                        });
                }
            });
    }
}
