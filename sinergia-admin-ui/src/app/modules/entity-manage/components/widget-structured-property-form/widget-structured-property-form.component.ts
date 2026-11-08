import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';

// interfaces
import {IProperty, IStructuredProperty} from '../../models/interfaces';

// services
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpPropertyService} from '../../services/http-property.service';
import {I18nService} from '../../../shared/services/i18n.service';

// settings
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';
import {SYSTEM_STRUCTURED_PROPERTY} from '../../models/settings';


@Component({
  selector: 'app-widget-structured-property-form',
  standalone: false,
  templateUrl: './widget-structured-property-form.component.html',
  styleUrl: './widget-structured-property-form.component.scss'
})
export class WidgetStructuredPropertyFormComponent implements OnInit{
  // current language
  language: string;
  // form
  structuredForm!: FormGroup;
  // flg is loading
  isLoading: boolean;
  // id entity
  idEntity: string;
  // id property
  idProperty: string
  // property by wsrest
  propertyObj: IStructuredProperty;

  editorOptions = {
    theme: 'vs-light',
    language: 'javascript',
    automaticLayout: true,
    readOnly: false
  };

  // flg for systemEntity
  systemEntityFlg: boolean;

  /**
   * Contructor structured property form
   @param {FormBuilder} _fb
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {MatDialog} _matDialog
   * @param {I18nService} _I18nSrv
   * @param {HttpPropertyService} _httpPropertySrv
   * @param {ManageEntityMenuService} _manageEntityMenuSrv
   */
  constructor(private _fb: FormBuilder,
              private _router: Router,
              private _route: ActivatedRoute,
              private _matDialog: MatDialog,
              private _I18nSrv: I18nService,
              private _httpPropertySrv: HttpPropertyService,
              private _manageEntityMenuSrv: ManageEntityMenuService) {
    // init var
    this.isLoading = false;
    this.idEntity = '';
    this.idProperty = '';
    this.systemEntityFlg = false;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
    this.propertyObj = {} as IStructuredProperty;
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
    this.structuredForm = this._fb.group({
      name:['', [Validators.required]],
      labelIT:['', [Validators.required]],
      labelEN:['', [Validators.required]],
      placeholderIT:['', [Validators.required]],
      placeholderEN:['', [Validators.required]],
      addRowListener:[''],
      removeRowListener:[''],
      properties:[[]],
    })

    this._route.paramMap.subscribe(params => {
      this.idProperty = params.get('id');
      this.idEntity = params.get('entityId');

      // set systemEntity flag
      this.systemEntityFlg = this._router.url.includes(SYSTEM_STRUCTURED_PROPERTY);

      if (this.idProperty) {
        this.isLoading = true;
        this._httpPropertySrv.getStructuredProperty(this.idEntity, this.idProperty)
          .subscribe({
            next: (response: IStructuredProperty) => {
              this.propertyObj = response;

              this.setFormField();

              this.isLoading = false;
            },
            error: (error: any) => {
              this.isLoading = false;
              this._router.navigate(['entity-manage/entities']);
              // visualizzazione errore gestito nel service
            }
          });
      }
    });
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Save property
   */
  saveProperty(): void {

    if(!!this.systemEntityFlg) return;
    const propertyObj: IStructuredProperty = {
      id: this.idProperty || null,
      name: this.structuredForm.get('name').value,
      labelIT: this.structuredForm.get('labelIT').value,
      labelEN: this.structuredForm.get('labelEN').value,
      placeholderIT: this.structuredForm.get('placeholderIT').value,
      placeholderEN: this.structuredForm.get('placeholderEN').value,
      addRowListener: this.structuredForm.get('addRowListener').value,
      removeRowListener: this.structuredForm.get('removeRowListener').value,
      properties: this.structuredForm.get('properties').value,
      entityId: this.idEntity,
    }

    const save$ = this.idProperty
      ? this._httpPropertySrv.saveChangesStructuredProperty(this.idEntity, this.idProperty, propertyObj)
      : this._httpPropertySrv.saveNewStructuredProperty(this.idEntity, propertyObj);

    this.isLoading = true;

    save$.subscribe({
      next: (response: IStructuredProperty | IProperty) => {
        this.refreshEntityMenu();
        this.isLoading = false;
        this._router.navigate([
          `entity-manage/${response.entityId}/structured-property/${response.id}`
        ]);
      },
      error: () => {
        this.isLoading = false;
        // visualizzazione errore gestito nel service
      }
    });
  }

  /**
   * delete property
   */
  deleteProperty(): void {
    if(!!this.systemEntityFlg) return;
    const config = Z_CONFIRM_DIALOG_CONFIG;
    config.data.message = 'dialog.confirm-dialog.delete-property-message'
    const deleteActionDialog = this._matDialog.open(WidgetConfirmDialogComponent, Z_CONFIRM_DIALOG_CONFIG);
    deleteActionDialog.afterClosed()
      .subscribe((response: boolean) => {
        this.isLoading = true;
        if (response) {
          this._httpPropertySrv.deleteStructuredProperty(this.idEntity, this.idProperty)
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

  /**
   * Set form field
   */
  setFormField(): void {
    this.structuredForm.get('name').setValue(this.propertyObj.name);
    this.structuredForm.get('labelIT').setValue(this.propertyObj.labelIT);
    this.structuredForm.get('labelEN').setValue(this.propertyObj.labelEN);
    this.structuredForm.get('placeholderIT').setValue(this.propertyObj.placeholderIT);
    this.structuredForm.get('placeholderEN').setValue(this.propertyObj.placeholderEN);
    this.structuredForm.get('addRowListener').setValue(this.propertyObj.addRowListener);
    this.structuredForm.get('removeRowListener').setValue(this.propertyObj.removeRowListener);
    this.structuredForm.get('properties').setValue(this.propertyObj.properties);

    // disabled form if systemEntity
    if (this.systemEntityFlg) {
      Object.keys(this.structuredForm.controls).forEach(key => {
        this.structuredForm.get(key)?.disable();
      });
      this.editorOptions = {
        ...this.editorOptions,
        readOnly: true
      };
    } else {
      this.structuredForm.enable();

      this.editorOptions = {
        ...this.editorOptions,
        readOnly: false
      };
    }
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
}
