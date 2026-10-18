import {ChangeDetectorRef, Component, OnInit} from '@angular/core';
import {FormArray, FormBuilder, FormGroup, Validators} from '@angular/forms';
import {CdkDragDrop, moveItemInArray} from '@angular/cdk/drag-drop';
import {
  WidgetInsertNewAccordionComponent
} from "./components/widget-insert-new-accordion/widget-insert-new-accordion.component";
import {ENTITY_MANAGE, Z_CONFIRM_DIALOG_CONFIG, ZW_NEW_ACCORDION_DIALOG_CONFIG} from "../../../shared/models/settings";
import {IAccordion, IAccordionComponent, IComponents, ILayout} from "../../models/interfaces";
import {MatDialog} from "@angular/material/dialog";
import {SYSTEM_PERMISSION} from "../../models/settings";
import {ActivatedRoute, Router} from "@angular/router";
import {HttpEntityService} from "../../services/http-entity.service";
import {HttpLayoutService} from "../../services/http-layout.service";
import {ManageEntityMenuService} from "../../services/manage-entity-menu.service";
import {SnackbarService} from "../../../shared/components/widget-snackbar/services/snackbar.service";
import {
  columnClasses, fieldsInRow, getRows, GridErrorCode, insertField, moveToRow, normalizeRows, removeField, resizeField
} from "../../utils/layout-grid";
import {
  WidgetConfirmDialogComponent
} from "../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component";

@Component({
    selector: 'app-widget-layout-form',
    templateUrl: './widget-layout-form.component.html',
    styleUrls: ['./widget-layout-form.component.scss'],
    standalone: false
})
export class WidgetLayoutFormComponent implements OnInit {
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

    // array colonne per header griglia
    columnArray = Array.from({length: 12});
    allComponents: IComponents[];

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
                private _snackbarSrv: SnackbarService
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
        this.layoutForm = this.fb.group({
            name: [{value: '', disabled: !!this.systemEntityFlg}, Validators.required],
            sections: this.fb.array([])
        });


        this.route.paramMap.subscribe(params => {
            this.entityId = params.get('entityId') || '';
            this.idLayout = params.get('id');
            // set systemEntity flag
            this.systemEntityFlg = this._router.url.includes(SYSTEM_PERMISSION);
            // get all components
            this.getAllComponents();

            if (this.idLayout) {
                this.getLayout();
            } else {
                this.layoutForm.reset();
            }
        });
    }

    /** Getter comodo per le sezioni (accordion) */
    get accordionControls(): FormGroup[] {
        return (this.layoutForm.get('sections') as FormArray).controls as FormGroup[];
    }

    get sectionsArray(): FormArray {
        return this.layoutForm.get('sections') as FormArray;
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

        this.accordionControls.forEach((ctrl, ai) => {
            const rows = this.getUniqueRows(ctrl.get(this.devices[this.selectedDevice])?.value);
            rows.forEach(r => connected.push(`accordion-${ai}-row-${r}`));

            // anche se vuoto, aggiungo la dropzone "0"
            if (rows.length === 0) {
                connected.push(`accordion-${ai}-row-0`);
            }
        });

        return connected;
    }


    /** Cambia dispositivo attivo */
    setDevice(device: string) {
        this.selectedDevice = device;
    }

    /** Aggiunge una sezione (accordion) */
    addSection(): void {
        const dialogRef = this._matDialog.open(
            WidgetInsertNewAccordionComponent,
            ZW_NEW_ACCORDION_DIALOG_CONFIG
        );

        dialogRef.afterClosed().subscribe(result => {
            if (result) {
                const currentIndex = this.sectionsArray.length;

                const newAccordion: IAccordion = {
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

                this.sectionsArray.push(this.buildAccordionGroup(newAccordion));
                this.cdRef.detectChanges();
            }
        });
    }

    buildAccordionGroup(data: IAccordion): FormGroup {
        return this.fb.group({
            id: null,
            name: [data.name, Validators.required],
            labelIT: [data.labelIT, Validators.required],
            labelEN: [data.labelEN, Validators.required],
            row: [data.row],
            mobile: [data.mobile],
            tablet: [data.tablet],
            laptop: [data.laptop],
            desktop: [data.desktop]
        });
    }

    /** Rimuove una sezione */
    removeAccordion(index: number): void {
        this.sectionsArray.removeAt(index);
    }

    /** Sposta sezione su */
    moveAccordionUp(index: number): void {
        if (index > 0) {
            const arr = this.sectionsArray;
            const element = arr.at(index);
            arr.removeAt(index);
            arr.insert(index - 1, element);
        }
    }

    /** Sposta sezione giù */
    moveAccordionDown(index: number): void {
        if (index < this.accordionControls.length - 1) {
            const arr = this.sectionsArray;
            const element = arr.at(index);
            arr.removeAt(index);
            arr.insert(index + 1, element);
        }
    }

    /** Ridimensiona un campo (aumenta/diminuisce la colonna finale) */
    resizeField(section: FormGroup, fieldRef: any, delta: number): void {
        const result = resizeField(this.deviceFields(section), fieldRef, fieldRef.endingCol + delta);
        if (!result.ok) {
            this.notifyGridError(result.error);
            return;
        }
        this.applyFields(section, result.fields);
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
      const fa = this.sectionsArray;
      fa.clear();

      (this.layoutObj.accordions ?? []).forEach((accordion, idx) => {
        const normalized = {
          id: accordion.id ?? null,
          name: accordion.name ?? '',
          labelIT: accordion.labelIT ?? '',
          labelEN: accordion.labelEN ?? '',
          row: accordion.row ?? idx,
          mobile: accordion.mobile ?? [],
          tablet: accordion.tablet ?? [],
          laptop: accordion.laptop ?? [],
          desktop: accordion.desktop ?? []
        };
        fa.push(this.buildAccordionGroup(normalized));
      });
    }

    /**
     * Save layout
     * */
    saveLayout(): void {
        if (this.layoutForm.invalid || !!this.systemEntityFlg) return;

        const layoutObj: ILayout = {
            id: this.idLayout,
            entityId: this.entityId,
            name: this.layoutForm.get('name')?.value,
            accordions: this.layoutForm.get('sections')?.value.map((section: any, index: number) => ({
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

        this.isLoading = true;
        const request$ = this.idLayout
            ? this._httpLayoutSrv.updateLayout(this.entityId!, layoutObj)
            : this._httpLayoutSrv.saveNewLayout(this.entityId!, layoutObj);

        request$.subscribe({
            next: (response: ILayout) => {
                this.isLoading = false;

                this.entityId = response.entityId;
                this.idLayout = response.id;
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
     * Loads available components from backend to populate components selection dropdown writable and readable.
     */
    getAllComponents(): void {
        this.isLoading = true;
        this._httpEntitySrv.getAllComponentsReadWrite(this.entityId)
            .subscribe({
                next: (response: IComponents[]) => {
                    // TODO: deve essere create lato BE un apposito rest che mi restituisca tutte le prop - le figlie di structured, tutte le structured e i contents
                    this.allComponents = response.filter((elem: IComponents) => !elem.structuredPropertyParentId);

                    this.isLoading = false;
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
    private deviceFields(section: FormGroup): any[] {
        return section.get(this.devices[this.selectedDevice])?.value ?? [];
    }

    /** Scrive l'elenco dei campi del dispositivo selezionato (righe compattate) */
    private applyFields(section: FormGroup, fields: any[]): void {
        const control = section.get(this.devices[this.selectedDevice]);
        control?.setValue(normalizeRows(fields));
        control?.markAsDirty();
        control?.updateValueAndValidity();
        this.cdRef.detectChanges();
    }

    /** Sezione sorgente di un drag, dall'id della lista (accordion-{indice}-row-{riga}) */
    private sourceSection(listId: string): FormGroup | null {
        const match = /^accordion-(\d+)-row-/.exec(listId);
        return match ? (this.accordionControls[Number(match[1])] ?? null) : null;
    }

    /**
     * Drop field: opera sempre sull'elenco completo della sezione, mai sull'array filtrato della riga.
     * Se l'operazione non è possibile non cambia nulla e viene mostrato il motivo.
     * @param event
     * @param section sezione di destinazione
     * @param row riga di destinazione
     */
    drop(event: CdkDragDrop<any[]>, section: FormGroup, row: number): void {
        const current = this.deviceFields(section);

        if (event.previousContainer.id === 'availableList') {
            const component = event.item.data;
            const result = insertField<IAccordionComponent>(current, {
                id: null,
                componentId: component.id,
                componentName: component.name,
                content: component.content,
                property: component.properties,
                structProperty: component.structuredProperties
            }, row);
            if (!result.ok) {
                this.notifyGridError(result.error);
                return;
            }
            this.applyFields(section, result.fields);
            return;
        }

        const source = this.sourceSection(event.previousContainer.id);
        const field = event.item.data;
        if (!source || !this.deviceFields(source).includes(field)) {
            return;
        }

        if (source === section) {
            const result = moveToRow(current, field, row, event.currentIndex);
            if (!result.ok) {
                this.notifyGridError(result.error);
                return;
            }
            this.applyFields(section, result.fields);
            return;
        }

        // da un'altra sezione: la riga di origine non ha significato nella destinazione
        const incoming = {...field, row: -1};
        const result = moveToRow([...current, incoming], incoming, row, event.currentIndex);
        if (!result.ok) {
            this.notifyGridError(result.error);
            return;
        }
        this.applyFields(section, result.fields);
        this.applyFields(source, removeField(this.deviceFields(source), field).fields);
    }

    /**
     * Get column class - col-N / offset-N (Bootstrap 5, offset relativo al campo precedente)
     * @param rowFields campi della riga, ordinati per colonna
     * @param index indice del campo nella riga
     */
    getColumnClasses(rowFields: any[], index: number): string[] {
        return columnClasses(rowFields, index);
    }

    /**
     * Rilascio nella palette: toglie il campo dalla sezione per il dispositivo corrente
     * @param event
     */
    dropAvailable(event: CdkDragDrop<any[]>) {
        if (event.previousContainer === event.container) {
            moveItemInArray(event.container.data, event.previousIndex, event.currentIndex);
            return;
        }
        const source = this.sourceSection(event.previousContainer.id);
        const field = event.item.data;
        if (!source) {
            return;
        }
        const result = removeField(this.deviceFields(source), field);
        if (result.ok) {
            this.applyFields(source, result.fields);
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
