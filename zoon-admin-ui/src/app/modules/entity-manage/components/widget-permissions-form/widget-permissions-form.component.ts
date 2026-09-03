import {Component, OnDestroy, OnInit} from '@angular/core';
import {FormBuilder, FormControl, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

//interfaces
import {IComponents, IPermission} from '../../models/interfaces';
import {ISubscriptionCollection} from '../../../shared/models/general-interface';

// services
import {PermissionHttpService} from '../../services/http-permission.service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpEntityService} from '../../services/http-entity.service';

// settings
import {
  ENTITY_FORM_PATH,
  ENTITY_LIST_PATH,
  ENTITY_MANAGE,
  Z_CONFIRM_DIALOG_CONFIG
} from '../../../shared/models/settings';
import {SYSTEM_PERMISSION} from '../../models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';


@Component({
  selector: 'app-widget-permissions-form',
  standalone: false,
  templateUrl: './widget-permissions-form.component.html',
  styleUrls: ['./widget-permissions-form.component.scss']
})
export class WidgetPermissionsFormComponent implements OnInit, OnDestroy {
  // Form group that holds the permission form structure
  permissionForm!: FormGroup;
  // Flag to indicate loading state
  isLoading: boolean;
// entity id
  entityId!: string;
  idPermission!: string;
  permissionObj: IPermission;
  // components fields
  autocompleteReadable = new FormControl('');
  autocompleteWritable = new FormControl('');
  autocompleteAddable = new FormControl('');
  autocompleteRemovable = new FormControl('');
  // List of available components readable and writable
  allComponentsReadWrite: IComponents[];
  // List of available components addable and removable
  allComponentsAddRem: IComponents[];
  filteredReadableComponents: IComponents[];
  filteredWritableComponents: IComponents[];
  filteredAddableComponents: IComponents[];
  filteredRemovableComponents: IComponents[];

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // flg for systemEntity
  systemEntityFlg: boolean;

  /**
   * constructor permission form
   * @param fb
   * @param route
   * @param router
   * @param permissionService
   * @param _httpEntitySrv
   * @param manageEntityMenuSrv
   * @param _matDialog
   */
  constructor(
    private fb: FormBuilder,
    private route: ActivatedRoute,
    private router: Router,
    private permissionService: PermissionHttpService,
    private _httpEntitySrv: HttpEntityService,
    private manageEntityMenuSrv: ManageEntityMenuService,
    private _matDialog: MatDialog
  ) {
    // iit var
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.isLoading = false;
    this.entityId = '';
    this.idPermission = '';
    this.permissionObj = {} as IPermission;
    this.allComponentsReadWrite = [];
    this.allComponentsAddRem = [];
    this.filteredReadableComponents = [];
    this.filteredWritableComponents = [];
    this.filteredAddableComponents = [];
    this.filteredRemovableComponents = [];
    this.systemEntityFlg = false;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    // Initialize the permission form with validation rules
    this.permissionForm = this.fb.group({
      name: ['', Validators.required],
      label: ['', Validators.required],
      readableComponent: [[]],
      writableComponent: [[]],
      addableComponent: [[]],
      removableComponent: [[]],
      // Permesso virtuale "tag" (task #150): i tag non sono componenti dell'entità, quindi
      // non possono essere selezionati dagli autocomplete e sono esposti come flag dedicati.
      tagAddable: [false],
      tagRemovable: [false],
      entityId: ['']
    });

    this.route.paramMap.subscribe(params => {
      this.entityId = params.get('entityId') || '';
      this.idPermission = params.get('id');
      // set systemEntity flag
      this.systemEntityFlg = this.router.url.includes(SYSTEM_PERMISSION);
      // get all component readable and writable
      this.getComponentsReadWrite();
      // get all component addable and removable
      this.getComponentsAddRem();

      if (this.idPermission) {
        this.getPermission();
      } else {
        this.permissionForm.reset();
        // reset() azzera a null anche i flag booleani: si ripristinano i default espliciti
        // per non inviare al backend un permesso tag indeterminato.
        this.permissionForm.patchValue({entityId: this.entityId, tagAddable: false, tagRemovable: false});
      }
    });

    this.subscriptionCollection.autocompleteReadable =
      this.autocompleteReadable.valueChanges.subscribe(value => {
        this.filterAutocomplete(value, 'readableComponent');
      });
    this.subscriptionCollection.autocompleteWritable =
      this.autocompleteWritable.valueChanges.subscribe(value => {
        this.filterAutocomplete(value, 'writableComponent');
      });
    this.subscriptionCollection.autocompleteAddable =
      this.autocompleteAddable.valueChanges.subscribe(value => {
        this.filterAutocomplete(value, 'addableComponent');
      });
    this.subscriptionCollection.autocompleteRemovable =
      this.autocompleteRemovable.valueChanges.subscribe(value => {
        this.filterAutocomplete(value, 'removableComponent');
      });
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Handles form submission. Triggers create or update based on ID presence.
   * After success, updates the URL and internal state.
   */
  savePermission(): void {
    if (this.permissionForm.invalid) {
      this.permissionForm.markAllAsTouched();
      return;
    }

    const payload: IPermission = this.permissionForm.value;
    this.isLoading = true;

    const request$ = this.idPermission
      ? this.permissionService.updatePermission(this.entityId, this.idPermission, {...payload, id: this.idPermission})
      : this.permissionService.saveNewPermission(this.entityId, payload);

    request$.subscribe({
      next: (response) => {
        this.isLoading = false;
        // FIX (task #100): il salvataggio può riversionare l'entità, quindi si prosegue sempre con
        // gli identificativi restituiti dal server e non con quelli caricati all'apertura della
        // pagina; i valori precedenti restano solo come fallback difensivo.
        this.entityId = response?.entityId || this.entityId;
        this.idPermission = response?.id || this.idPermission;

        // Notify menu to refresh and navigate to new route with proper segments
        this.refreshEntityMenu();
        this.router.navigate([ENTITY_MANAGE, this.entityId, 'permission', this.idPermission]);
      },
      error: (err) => {
        this.isLoading = false;
        // FIX (task #100): il messaggio d'errore del backend viene mostrato dal service tramite
        // snackbar; qui si traccia il dettaglio per la diagnosi senza perdere lo stato del form.
        console.error('Salvataggio permesso non riuscito:', err);
      }
    });
  }

  /**
   * Deletes the current permission and navigates back.
   */
  deletePermission(): void {
    if (!this.idPermission) return;
    const config = {
      ...Z_CONFIRM_DIALOG_CONFIG,
      data: {
        message: 'dialog.confirm-dialog.delete-permission-message'
      }
    };
    const dialogRef = this._matDialog.open(WidgetConfirmDialogComponent, config);
    dialogRef.afterClosed().subscribe(confirm => {
      if (confirm) {
        this.isLoading = true;
        this.permissionService.deletePermission(this.entityId, this.idPermission).subscribe({
          next: () => {
            this.isLoading = false;
            this.refreshEntityMenu();
            this.router.navigate([ENTITY_MANAGE, ENTITY_LIST_PATH]);
          },
          error: () => {
            this.isLoading = false;
          }
        });
      }
    });
  }

  /**
   * Retrieves a permission and loads it into the form.
   */
  private getPermission(): void {
    this.isLoading = true;
    this.permissionService.getPermission(this.entityId, this.idPermission).subscribe({
      next: (permission) => {
        this.permissionObj = permission;
        this.permissionForm.patchValue(permission);

        this.filterAutocomplete(this.autocompleteReadable.value, 'readableComponent');
        this.filterAutocomplete(this.autocompleteWritable.value, 'writableComponent');
        this.filterAutocomplete(this.autocompleteAddable.value, 'addableComponent');
        this.filterAutocomplete(this.autocompleteRemovable.value, 'removableComponent');

        // disabled form if systemEntity
        if (this.systemEntityFlg) {
          this.autocompleteReadable.disable();
          this.autocompleteWritable.disable();
          this.autocompleteAddable.disable();
          this.autocompleteRemovable.disable();
          Object.keys(this.permissionForm.controls).forEach(key => {
            this.permissionForm.get(key)?.disable();
          });
        } else {
          this.permissionForm.enabled;
          this.autocompleteReadable.enabled;
          this.autocompleteWritable.enabled;
          this.autocompleteAddable.enabled;
          this.autocompleteRemovable.enabled;
        }

        this.isLoading = false;
      },
      error: (err) => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Loads available components from backend to populate components selection dropdown writable and readable.
   */
  private getComponentsReadWrite(): void {
    this.isLoading = true;
    this._httpEntitySrv.getAllComponentsReadWrite(this.entityId)
      .subscribe({
        next: (response: IComponents[]) => {
          this.allComponentsReadWrite = response;
          this.filteredReadableComponents = [...this.allComponentsReadWrite];
          this.filteredWritableComponents = [...this.allComponentsReadWrite];

          this.filterAutocomplete(this.autocompleteAddable.value, 'addableComponent');
          this.filterAutocomplete(this.autocompleteRemovable.value, 'removableComponent');
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Loads available components from backend to populate components selection dropdown addable and removable.
   */
  getComponentsAddRem(): void {
    this.isLoading = true;
    this._httpEntitySrv.getAllComponentsAddRem(this.entityId)
      .subscribe({
        next: (response: IComponents[]) => {
          this.allComponentsAddRem = response;
          this.filteredAddableComponents = [...this.allComponentsAddRem];
          this.filteredRemovableComponents = [...this.allComponentsAddRem];

          this.filterAutocomplete(this.autocompleteAddable.value, 'addableComponent');
          this.filterAutocomplete(this.autocompleteRemovable.value, 'removableComponent');
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Select new component
   * @param {IComponents} selectedItem
   * @param {string} fcn
   */
  onSelect(selectedItem: IComponents, fcn: string): void {
    const selected = this.getSelectedComponents(fcn);

    if (!selected.some(item => item.id === selectedItem.id)) {
      this.permissionForm.get(fcn)?.setValue([...selected, selectedItem]);
      switch (fcn) {
        case 'readableComponent':
          this.autocompleteReadable.setValue('');
          break;
        case 'writableComponent':
          this.autocompleteWritable.setValue('');
          break;
        case 'addableComponent':
          this.autocompleteAddable.setValue('');
          break;
        case 'removableComponent':
          this.autocompleteRemovable.setValue('');
          break;
      }
      this.filterAutocomplete('', fcn);
    }
  }

  /**
   * get selected components
   *  @param {string} fcn
   * @returns {IComponents[]}
   */
  getSelectedComponents(fcn: string): IComponents[] {
    return this.permissionForm.get(fcn)?.value || [];
  }

  /**
   * Remove component to list
   * @param {IComponents} itemToRemove
   * @param {string} fcn
   */
  removeSelected(itemToRemove: IComponents, fcn: string): void {
    if(!!this.systemEntityFlg) return;

    const updated = this.getSelectedComponents(fcn).filter(item => item.id !== itemToRemove.id);
    this.permissionForm.get(fcn)?.setValue(updated);

    switch (fcn) {
      case 'readableComponent':
        this.filterAutocomplete(this.autocompleteReadable.value, fcn);
        break;
      case 'writableComponent':
        this.filterAutocomplete(this.autocompleteWritable.value, fcn);
        break;
      case 'addableComponent':
        this.filterAutocomplete(this.autocompleteAddable.value, fcn);
        break;
      case 'removableComponent':
        this.filterAutocomplete(this.autocompleteRemovable.value, fcn);
        break;
    }
  }

  /**
   * search to components list
   * @param {string} search
   * @param {string} fcn
   */
  filterAutocomplete(search: string, fcn: string): void {
    const query = typeof search === 'string' ? (search).toLowerCase() : '';
    const selectedIds = this.getSelectedComponents(fcn).map(item => item.id);
    console.log('selected', selectedIds, ' fcn ', fcn)
    switch (fcn) {
      case 'readableComponent':
        this.filteredReadableComponents = this.allComponentsReadWrite.filter(item =>
            !selectedIds.includes(item.id) && (
              item.name?.toLowerCase().includes(query) ||
              (item.subName?.toLowerCase().includes(query) ?? false) // todo gestire piu lingue
            )
        );
        break;
      case 'writableComponent':
        this.filteredWritableComponents = this.allComponentsReadWrite.filter(item =>
            !selectedIds.includes(item.id) && (
              item.name?.toLowerCase().includes(query) ||
              (item.subName?.toLowerCase().includes(query) ?? false) // todo gestire piu lingue
            )
        );
        break;
      case 'addableComponent':
        this.filteredAddableComponents = this.allComponentsAddRem.filter(item =>
            !selectedIds.includes(item.id) && (
              item.name?.toLowerCase().includes(query) ||
              (item.subName?.toLowerCase().includes(query) ?? false) // todo gestire piu lingue
            )
        );
        break;
      case 'removableComponent':
        this.filteredRemovableComponents = this.allComponentsAddRem.filter(item =>
            !selectedIds.includes(item.id) && (
              item.name?.toLowerCase().includes(query) ||
              (item.subName?.toLowerCase().includes(query) ?? false) // todo gestire piu lingue
            )
        );
        break;
    }
  }

  /**
   * Notifies listeners to refresh entity-related UI (e.g. sidebar).
   */
  private refreshEntityMenu(): void {
    this.manageEntityMenuSrv.setEntityMenu$({action: 'refresh'});
  }

}
