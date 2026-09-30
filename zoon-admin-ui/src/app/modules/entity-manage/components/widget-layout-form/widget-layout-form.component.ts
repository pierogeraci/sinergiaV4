import {ChangeDetectorRef, Component, OnInit} from '@angular/core';
import {FormArray, FormBuilder, FormGroup, Validators} from '@angular/forms';
import {CdkDragDrop, moveItemInArray, transferArrayItem} from '@angular/cdk/drag-drop';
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
                private _manageEntityMenuSrv: ManageEntityMenuService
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

    /** Ritorna le righe uniche da un array di fields */
    getUniqueRows(fields: any[]): number[] {
        if (!fields) return [];
        return Array.from(new Set(fields.map(f => f.row)));
    }

    /** Filtra i campi per una riga */
    getFieldsByRow(fields: any[], row: number): any[] {
        if (!fields) return [];
        return fields.filter(f => f.row === row);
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

    /** Aggiunge un campo in una sezione */
    addField(section: FormGroup): void {
        const deviceKey = this.devices[this.selectedDevice];
        const fields = section.get(deviceKey)?.value || [];
        const newRow = fields.length > 0 ? Math.max(...fields.map((f: any) => f.row)) + 1 : 0;

        fields.push({
            componentName: 'Nuovo Campo',
            row: newRow,
            startingCol: 1,
            endingCol: 6
        });

        section.get(deviceKey)?.setValue(fields);
    }

    /** Rimuove un campo */
    deleteField(section: FormGroup, fieldIndex: number): void {
        const deviceKey = this.devices[this.selectedDevice];
        const fields = section.get(deviceKey)?.value || [];
        fields.splice(fieldIndex, 1);
        section.get(deviceKey)?.setValue(fields);
    }

    /** Ridimensiona un campo (aumenta/diminuisce colonna) */
  resizeField(section: FormGroup, fieldRef: any, delta: number): void {
    const deviceKey = this.devices[this.selectedDevice];
    const fields = (section.get(deviceKey)?.value || []) as any[];
    // índice absoluto dentro del arreglo completo del device
    const idx = fields.indexOf(fieldRef);
    if (idx === -1) return;
    const field = fields[idx];



      const newEndingCol = field.endingCol + delta;
    if (newEndingCol >= field.startingCol && newEndingCol <= 12) {
      field.endingCol = newEndingCol;
    }

        section.get(deviceKey)?.setValue(fields);
    }

    /** Sposta un campo su o giù di riga */
    moveFieldToRow(section: FormGroup, fieldIndex: number, newRow: number): void {
        const deviceKey = this.devices[this.selectedDevice];
        const fields = section.get(deviceKey)?.value || [];
        const field = fields[fieldIndex];

        if (!field || newRow < 0) return;

        field.row = newRow;
        section.get(deviceKey)?.setValue(fields);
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

    /**
     * Drop field
     * @param event
     * @param section
     * @param row
     */
    drop(event: CdkDragDrop<any[]>, section: FormGroup, row: number): void {
        const deviceKey = this.devices[this.selectedDevice];
        const currentFields: any[] = section.get(deviceKey)?.value || [];

        let updatedFields: any[] = [];

        if (event.previousContainer === event.container) {
            // Riordino nella stessa riga
            moveItemInArray(event.container.data, event.previousIndex, event.currentIndex);
            updatedFields = [...event.container.data];
        } else {
            if (event.previousContainer.id === 'availableList') {
                // Dropping un nuovo campo da availableList
                const rowFields = this.getFieldsByRow(currentFields, row);
                const remainingCols = this.getRemainingColsInRow(rowFields);

                // supponendo che il nuovo campo occupi 6 colonne per default
                const defaultWidth = 6;
                if (remainingCols < defaultWidth) {
                    console.warn('Non c’è abbastanza spazio nella riga selezionata per inserire un nuovo campo.');
                    return;
                }

                const startCol = this.findNextStartingCol(rowFields, defaultWidth);
                const newField: IAccordionComponent = {
                    id: null,
                    componentId: event.item.data.id,
                    componentName: event.item.data.name,
                    row: !section.get(deviceKey)?.value ? 0 : section.get(deviceKey)?.value?.length + 1,
                    startingCol: startCol,
                    endingCol: startCol + defaultWidth - 1,
                    content: event.item.data.content,
                    property: event.item.data.properties,
                    structProperty: event.item.data.structuredProperties
                };

                updatedFields = [...currentFields, newField];

            } else {
                // Spostamento tra righe o sezioni
                transferArrayItem(
                    event.previousContainer.data,
                    event.container.data,
                    event.previousIndex,
                    event.currentIndex
                );
                // Aggiorna la row dei campi spostati
                event.container.data.forEach(f => f.row = row);
                updatedFields = [...event.container.data];
            }
        }

        // Aggiorna il form control solo per il device corrente
        section.get(deviceKey)?.setValue(updatedFields);
        section.get(deviceKey)?.updateValueAndValidity();

        this.cdRef.detectChanges();
    }

    getRemainingColsInRow(fields: any[]): number {
        return 12 - fields.reduce((sum, field) => sum + (field.endingCol - field.startingCol + 1), 0);
    }


    /**
     * Trova la prima colonna libera (startingCol) per inserire un nuovo campo di larghezza `width`
     */
    findNextStartingCol(fieldsInRow: any[], width: number): number {
        // Costruisci un array booleano delle 12 colonne occupate o libere
        const occupied = Array(12).fill(false);
        fieldsInRow.forEach(f => {
            for (let c = f.startingCol - 1; c < f.endingCol; c++) {
                occupied[c] = true;
            }
        });

        // Cerca un segmento di `width` colonne libere contigue
        for (let i = 0; i <= 12 - width; i++) {
            let space = true;
            for (let j = 0; j < width; j++) {
                if (occupied[i + j]) {
                    space = false;
                    break;
                }
            }
            if (space) {
                return i + 1;  // +1 perché le colonne sono 1-based
            }
        }

        // fallback (non dovrebbe succedere se controlli remainingCols prima)
        return 1;
    }

    /**
     * Get column class - col-xx
     * @param field
     */
    getColumnClasses(field: any): string[] {
        const width = field.endingCol - field.startingCol + 1;
        const offset = field.startingCol - 1;
        const dev = this.selectedDevice;

        return [
            `col-${dev}-${width}`,
            offset > 0 ? `offset-${dev}-${offset}` : ''
        ];
    }

    /**
     *
     * @param event
     */
    dropAvailable(event: CdkDragDrop<any[]>) {
        if (event.previousContainer === event.container) {
            moveItemInArray(event.container.data, event.previousIndex, event.currentIndex);
        } else {
            // Ritorno da accordion → elimina dal form e rimette in available
            transferArrayItem(
                event.previousContainer.data,
                event.container.data,
                event.previousIndex,
                event.currentIndex
            );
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
