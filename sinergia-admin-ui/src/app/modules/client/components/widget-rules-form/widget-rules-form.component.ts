import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {MatSelectChange} from '@angular/material/select';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {firstValueFrom} from 'rxjs';

// settings
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';

// components
import {
  WidgetConfirmDialogComponent
} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';
import {WidgetRuleTestDialogComponent} from '../widget-rule-test-dialog/widget-rule-test-dialog.component';

// services
import {TranslateService} from '@ngx-translate/core';
import {HttpRuleService} from '../../services/http-rule.service';

// interfaces
import {IRule, IRuleConfigurationResponse} from '../../models/interface';

@Component({
  selector: 'app-widget-rules-form',
  standalone: false,
  templateUrl: './widget-rules-form.component.html',
  styleUrl: './widget-rules-form.component.scss'
})
export class WidgetRulesFormComponent implements OnInit {
  rulesForm!: FormGroup;
  isLoading = false;
  // Language options for the select dropdown
  languageOption: string[];
  // Rule type options for the select dropdown
  typesRule: string[];
  // id rule
  idRule: string;
  // ruleObj by api rest
  ruleObj: IRule;
  // Configuration for ngx-monaco-editor
  editorOptions = {
    theme: 'vs-light',
    language: 'java',
    automaticLayout: true
  };

  /**
   * Constructor rule form
   * @param {FormBuilder} fb
   * @param {HttpRuleService} _httpRuleSrv
   * @param {Router} _router
   * @param {ActivatedRoute} _route
   * @param {MatDialog} _matDialog
   */
  constructor(private fb: FormBuilder,
              private _httpRuleSrv: HttpRuleService,
              private _translateSrv: TranslateService,
              private _router: Router,
              private _route: ActivatedRoute,
              private _matDialog: MatDialog) {
    // init value
    this.isLoading = false;
    this.typesRule = [];
    this.languageOption = [];
    this.idRule = '';
    this.ruleObj = {} as IRule;
  }

  // Lifecycle hooks - Angular  (start)
  async ngOnInit(): Promise<void> {
    this.idRule = this._route.snapshot.paramMap.get('id') || '';

    this.rulesForm = this.fb.group({
      name: [{value: '', disabled: !!this.idRule}, Validators.required],
      description: [''],
      language: ['', Validators.required],
      usage: ['', Validators.required],
      code: ['']
    });

    try {
      await this.getAllLanguage();

      if (!!this.idRule) {
        this.isLoading = true;
        // await rule
        const ruleResponse = await firstValueFrom(this._httpRuleSrv.getRule(this.idRule));
        this.ruleObj = ruleResponse;

        // await config
        await this.getConfigRuleByLanaguage(ruleResponse.language);

        this.setFormField();
        this.isLoading = false;
      }
    } catch (error) {
      this.isLoading = false;
    }
  }

  /**
   * Change language selection
   * @param $event
   */
  changeLanguage($event: MatSelectChange<any>): void {
    if (!$event.value) return;
    this.getConfigRuleByLanaguage($event.value)
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * Get config rule by language
   * @param {string} language
   */
  /**
   * Etichetta da mostrare per un tipo di regola.
   * Il valore inviato al backend resta invariato: qui si traduce solo cio' che legge l'utente.
   * Se per il tipo non esiste una traduzione si mostra il valore cosi' come arriva.
   * @param {string} type tipo di regola restituito dal backend
   * @return {string} etichetta da mostrare
   */
  usageLabel(type: string): string {
    if (!type) {
      return type;
    }
    const key = 'form.rules.usage-option.' + type.toLowerCase();
    const label = this._translateSrv.instant(key);
    return label === key ? type : label;
  }

  async getConfigRuleByLanaguage(language: string): Promise<void> {
    try {
      const response = await firstValueFrom(this._httpRuleSrv.getConfigurationRuleByLanguage(language));
      this.typesRule = response;
      this.isLoading = false;
    } catch (error) {
      this.isLoading = false;
      console.error('Errore in getConfigRuleByLanaguage', error);
    }
  }

  /**
   * Change type rule selection
   * @param $event
   */
  changeType($event: MatSelectChange<any>): void {
    if (!$event.value) return;
    this.getCodeByType($event.value);
  }

  /**
   * Get code rule
   * @param {string} type
   */
  private getCodeByType(type: string): void {
    const language = this.rulesForm.get('language').value;
    if (!language) return;
    this._httpRuleSrv.getCodeRule(language, type)
      .subscribe({
        next: (response: IRuleConfigurationResponse) => {
          this.rulesForm.get('code').setValue(response.ruleCode);
          this.isLoading = false;
        },
        error: (error: any) => {
          this.isLoading = false;
          // visualizzazione errore gestito nel service
        }
      });
  }

  /**
   * Save rule
   */
  saveRule(): void {
    if (this.rulesForm.invalid) return;

    const rulePayload: IRule = {
      id: this.ruleObj?.id || null,
      name: this.rulesForm.get('name')?.value,
      description: this.rulesForm.get('description')?.value,
      language: this.rulesForm.get('language')?.value,
      usage: this.rulesForm.get('usage')?.value,
      code: this.rulesForm.get('code')?.value
    };

    this.isLoading = true;

    const request$ = this.idRule
      ? this._httpRuleSrv.updateRule(this.idRule, rulePayload)
      : this._httpRuleSrv.createRule(rulePayload);

    request$.subscribe({
      next: (response: IRule) => {
        this.isLoading = false;
        this._router.navigate(['/client/rules']);
      },
      error: () => {
        this.isLoading = false;
      }
    });
  }

  /**
   * Delete rule
   */
  deleteRule(): void {
    if (!this.idRule) return;

    const config = {
      ...Z_CONFIRM_DIALOG_CONFIG,
      data: {
        message: 'dialog.confirm-dialog.delete-rule-message'
      }
    };

    const dialogRef = this._matDialog.open(WidgetConfirmDialogComponent, config);

    dialogRef.afterClosed().subscribe(confirm => {
      if (confirm) {
        this.isLoading = true;
        this._httpRuleSrv.deleteRule(this.idRule).subscribe({
          next: () => {
            this.isLoading = false;
            this._router.navigate(['client/rules']);
          },
          error: (error: any) => {
            this.isLoading = false;
          }
        });
      }
    });
  }

  /** Annulla: abbandona la modifica e torna alla lista delle regole. */
  cancel(): void {
    this._router.navigate(['/client/rules']);
  }

  /**
   * Opens a dialog that executes the current, possibly unsaved, rule code.
   */
  testRule(): void {
    const name = this.rulesForm.get('name')?.value?.trim();
    const code = this.rulesForm.get('code')?.value;
    if (!name || !code?.trim()) {
      this.rulesForm.get('name')?.markAsTouched();
      this.rulesForm.get('code')?.markAsTouched();
      return;
    }

    this._matDialog.open(WidgetRuleTestDialogComponent, {
      width: '760px',
      maxWidth: '95vw',
      data: {name, code}
    });
  }

  canTestRule(): boolean {
    const name = this.rulesForm.get('name')?.value;
    const code = this.rulesForm.get('code')?.value;
    return typeof name === 'string' && !!name.trim()
      && typeof code === 'string' && !!code.trim();
  }

  /**
   * Set form field
   * @private
   */
  private setFormField(): void {
    this.rulesForm.get('name').setValue(this.ruleObj.name);
    this.rulesForm.get('description').setValue(this.ruleObj.description || '');
    this.rulesForm.get('language').setValue(this.ruleObj.language);
    this.rulesForm.get('code').setValue(this.ruleObj.code);
    this.rulesForm.get('usage').setValue(this.ruleObj.usage);
  }

  /**
   * Get all language
   * returns Promise<void>
   */
  getAllLanguage(): Promise<void> {
    return new Promise((resolve, reject) => {
      this._httpRuleSrv.getLanguage().subscribe({
        next: (response: string[]) => {
          this.languageOption = response;
          this.isLoading = false;
          resolve(); // <-- importante
        },
        error: (error: any) => {
          this.isLoading = false;
          reject(error);
        }
      });
    });
  }
}
