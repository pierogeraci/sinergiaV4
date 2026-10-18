import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {MatDialog} from '@angular/material/dialog';
import {ActivatedRoute, Router} from '@angular/router';

// settings
import {
  DEFAULT_LANGUAGE,
  ENTITY_LIST_PATH,
  ENTITY_MANAGE,
  Z_CONFIRM_DIALOG_CONFIG
} from '../../../shared/models/settings';
import {SYSTEM_CONTENT} from '../../models/settings';

// services
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';
import {HttpContentService} from '../../services/http-content.service';
import {HttpEntityService} from '../../services/http-entity.service';
import {I18nService} from '../../../shared/services/i18n.service';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';

// interfaces
import {IContent, IEntity, IReference} from '../../models/interfaces';

@Component({
  selector: 'app-widget-contents-form',
  standalone: false,
  templateUrl: './widget-contents-form.component.html',
  styleUrls: ['./widget-contents-form.component.scss']
})
export class WidgetContentsFormComponent implements OnInit {
// Main form group for the content entity form
  contentForm!: FormGroup;
  // State flags
  isLoading: boolean;
  // id entity
  entityId: string | null;
  // id content
  idContent: string | null;
  // content obj by rest
  contentObj: IContent;
  // contents list
  contentsList: IReference[];
  // current language
  language: string;
  // default language
  defaultLanguage = DEFAULT_LANGUAGE;
  // flg for systemEntity
  systemEntityFlg: boolean;
  // nomi dei layout per entità contenuta, caricati alla prima selezione
  private layoutsByEntityName = new Map<string, string[]>();
  // entità contenuta di cui si stanno caricando i layout
  private layoutsRequestedFor: string | null = null;
  // layout selezionabili per l'entità contenuta corrente
  availableLayouts: string[] = [];
  // layout salvato sul contenuto ma non più presente nell'entità contenuta
  missingLayout: string | null = null;

  /**
   * Constructor content form
   * @param _fb
   * @param route
   * @param _router
   * @param _httpContentSrv
   * @param _matDialog
   * @param _manageEntityMenuSrv
   * @param _I18nSrv
   */
  constructor(private _fb: FormBuilder,
              private route: ActivatedRoute,
              private _router: Router,
              private _httpContentSrv: HttpContentService,
              private _matDialog: MatDialog,
              private _manageEntityMenuSrv: ManageEntityMenuService,
              private _I18nSrv: I18nService,
              private _httpEntitySrv: HttpEntityService) {
    // init var
    this.isLoading = false;
    this.entityId = null;
    this.idContent = null;
    this.contentObj = {} as IContent;
    this.contentsList = [];
    this.systemEntityFlg = false;
    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  // Initialize the form with validation rules
    this.contentForm = this._fb.group({
      content: [null, Validators.required],
      entity: [null],
      labelIT: ['', Validators.required],
      labelEN: ['', Validators.required],
      placeholderIT: ['', Validators.required],
      placeholderEN: ['', Validators.required],
      multiple: [false],
      byReference: [false],
      layoutName: [null]
    });

    // Il layout è dell'entità contenuta: cambiandola la scelta precedente non vale più.
    let previousContentName: string | null = null;
    this.contentForm.get('content')!.valueChanges.subscribe((content: IReference | null) => {
      const name = content?.name ?? null;
      if (name !== previousContentName && previousContentName !== null) {
        this.contentForm.get('layoutName')!.setValue(null);
      }
      previousContentName = name;
      this.refreshAvailableLayouts(content);
    });
    // Un contenuto per riferimento è un elemento della cartella: non ha una form incorporata.
    this.contentForm.get('byReference')!.valueChanges.subscribe(() => this.syncLayoutControlState());

    // Listen for route changes to refresh form data when parameters change (edit vs create)
    this.route.paramMap.subscribe(params => {
      // Get entityId and action id from URL
      this.entityId = params.get('entityId');
      this.idContent = params.get('id');

      // set systemEntity flag
      this.systemEntityFlg = this._router.url.includes(SYSTEM_CONTENT);

      // get all component
      this.getAllComponents(() => {
        if (this.idContent) {
          this.getContentById();
        } else {
          this.contentForm.reset();
          this.contentForm.patchValue({
            entity: this.entityId
          });
        }
      });
    });
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Save content
   */
  saveContent(): void {
    if (this.contentForm.invalid) return;

    const contentObj: IContent = {
      id: this.idContent,
      content: this.contentForm.get('content').value,
      entity: {id:this.contentForm.get('entity').value} as IReference,
      labelIT: this.contentForm.get('labelIT').value,
      labelEN: this.contentForm.get('labelEN').value,
      placeholderIT: this.contentForm.get('placeholderIT').value,
      placeholderEN: this.contentForm.get('placeholderEN').value,
      multiple: !!this.contentForm.get('multiple')?.value,
      byReference: !!this.contentForm.get('byReference')?.value,
      layoutName: this.contentForm.get('byReference')?.value ? null : (this.contentForm.get('layoutName')?.value || null)
    }
    const id = this.idContent;

    this.isLoading = true;

    const request$ = this.idContent
      ? this._httpContentSrv.updateContent(this.entityId !, {...contentObj, id})
      : this._httpContentSrv.createContent(this.entityId!, contentObj);

    request$.subscribe({
      next: (response) => {
        this.isLoading = false;

        // Versioning: save generates new ids for both entity and content.
        // Update the local state immediately so actions (e.g. delete) work
        // even before the route params re-emit after navigation.
        this.entityId = response.entity.id;
        const newContentId = response.id;
        this.idContent = newContentId;
        this.contentObj = response;
        this.refreshEntityMenu();
        this._router.navigate([
          ENTITY_MANAGE + `/${this.entityId}/content/${newContentId}`
        ]);
      },
      error: (error) => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Delete content by id
   */
  deleteContent(): void {
    if (!this.idContent) return;
    // Capture the current ids: they are kept in sync after each save
    // (versioning changes both entity and content ids on every save).
    const entityId = this.entityId;
    const contentId = this.idContent;
    const config = {
      ...Z_CONFIRM_DIALOG_CONFIG,
      data: {
        message: 'dialog.confirm-dialog.delete-content-message'
      }
    };
    const dialogRef = this._matDialog.open(WidgetConfirmDialogComponent, config);
    dialogRef.afterClosed().subscribe(confirm => {
      if (confirm) {
        this.isLoading = true;
        this._httpContentSrv.deleteContent(entityId, contentId).subscribe({
          next: () => {
            this.isLoading = false;
            this.refreshEntityMenu();
            this._router.navigate([ENTITY_MANAGE, ENTITY_LIST_PATH]);
          },
          error: () => {
            this.isLoading = false;
          }
        });
      }
    });
  }

  /**
   * Get all components by entityId
   */
  getAllComponents(onComplete?: () => void): void {
    this.isLoading = true;
    this._httpContentSrv.getAllContentsByEnitytId()
      .subscribe({
        next: (response: IEntity[]) => {
          this.contentsList = response.map(elem => {
            const content = {} as IReference;
            content.id = elem.id;
            content.name = elem.entityName;
            content.labelIT = elem.labelSingleIT;
            content.labelEN = elem.labelSingleEN;
              return content;
          });
          this.refreshAvailableLayouts(this.contentForm.get('content')?.value);
          this.isLoading = false;
          if (onComplete) onComplete();
        },
        error: (error: any) => {
          this.isLoading = false;
          if (onComplete) onComplete();
        }
      });
  }

  /**
   * Get component by id
   */
  getContentById(): void {
    this.isLoading = true;
    this._httpContentSrv.getContentById(this.entityId, this.idContent)
      .subscribe({
        next: (response: IContent) => {
          this.contentObj = response;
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
    this.contentForm.get('content').setValue(this.contentObj.content);
    this.contentForm.get('entity').setValue(this.entityId);
    this.contentForm.get('labelIT').setValue(this.contentObj.labelIT);
    this.contentForm.get('labelEN').setValue(this.contentObj.labelEN);
    this.contentForm.get('placeholderIT').setValue(this.contentObj.placeholderIT);
    this.contentForm.get('placeholderEN').setValue(this.contentObj.placeholderEN);
    this.contentForm.get('multiple').setValue(this.contentObj.multiple);
    this.contentForm.get('byReference').setValue(!!this.contentObj.byReference);
    this.contentForm.get('layoutName').setValue(this.contentObj.layoutName ?? null);
    this.refreshAvailableLayouts(this.contentObj.content);

    // disabled form if systemEntity
    if (this.systemEntityFlg) {
      Object.keys(this.contentForm.controls).forEach(key => {
        this.contentForm.get(key)?.disable();
      });
    } else {
      this.contentForm.enabled;
      // disabled field content
      this.contentForm.get('content')?.disable();
      this.syncLayoutControlState();
    }
  }

  /**
   * Layout selezionabili: quelli dell'ultima versione dell'entità contenuta, per nome
   * (l'id del riferimento può indicare una versione precedente). Un layout salvato che non
   * esiste più resta visibile come tale, così la scelta non viene sostituita in silenzio.
   */
  private refreshAvailableLayouts(content: IReference | null | undefined): void {
    const name = content?.name ?? null;
    const known = name ? this.layoutsByEntityName.get(name) : undefined;
    this.availableLayouts = known ?? [];
    const saved = this.contentObj?.content?.name === name ? this.contentObj?.layoutName : null;
    // finché i layout non sono caricati la scelta salvata non va segnalata come mancante
    this.missingLayout = known && saved && !known.includes(saved) ? saved : null;
    if (!name || known || this.layoutsRequestedFor === name) {
      return;
    }
    // L'elenco dei contenuti porta l'id della versione corrente dell'entità contenuta.
    const current = this.contentsList.find(elem => elem.name === name);
    if (!current) {
      return;
    }
    this.layoutsRequestedFor = name;
    this._httpEntitySrv.getEntity(current.id).subscribe({
      next: (entity: IEntity) => {
        this.layoutsByEntityName.set(name, (entity.layouts ?? [])
          .map(layout => layout?.name).filter((layoutName): layoutName is string => !!layoutName));
        this.layoutsRequestedFor = null;
        if (this.contentForm.get('content')?.value?.name === name) {
          this.refreshAvailableLayouts(this.contentForm.get('content')?.value);
        }
      },
      error: () => {
        this.layoutsRequestedFor = null;
      }
    });
  }

  /** Il layout si sceglie solo per i contenuti incorporati */
  private syncLayoutControlState(): void {
    const control = this.contentForm.get('layoutName')!;
    if (this.systemEntityFlg || this.contentForm.get('byReference')?.value) {
      if (this.contentForm.get('byReference')?.value && control.value) {
        control.setValue(null);
      }
      control.disable({emitEvent: false});
    } else {
      control.enable({emitEvent: false});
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

  /**
   * Compare for contents selection
   * @param {IReference} record
   * @param {IReference} obj
   * @returns boolean
   */
  contentsCompare = (record: IReference, obj: IReference): boolean => {
    return record.id === obj.id;
  }
}
