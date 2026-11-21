import {Component, OnInit} from '@angular/core';
import {FormBuilder, FormGroup, Validators} from '@angular/forms';
import {ActivatedRoute, Router} from '@angular/router';
import {MatDialog} from '@angular/material/dialog';
import {firstValueFrom} from 'rxjs';

import {IGrantableRule, IIntegrationKey, IIntegrationKeyRequest, IIssuedIntegrationKey} from '../../models/interface';
import {IProfile, IUser} from '../../../organization-chart/models/interfaces';
import {HttpIntegrationKeyService} from '../../services/http-integration-key.service';
import {HttpUserService} from '../../../organization-chart/services/http-user.service';
import {HttpProfileService} from '../../../organization-chart/services/http-profile.service';
import {SnackbarService} from '../../../shared/components/widget-snackbar/services/snackbar.service';
import {WidgetConfirmDialogComponent} from '../../../shared/components/widget-confirm-dialog/widget-confirm-dialog.component';
import {Z_CONFIRM_DIALOG_CONFIG} from '../../../shared/models/settings';
import {
  WidgetIntegrationKeyIssuedDialogComponent
} from '../widget-integration-key-issued-dialog/widget-integration-key-issued-dialog.component';
import {integrationKeyStatus, IntegrationKeyStatus} from '../widget-integration-keys-list/widget-integration-keys-list.component';

/** Opzione di regola nel form: può essere una regola già concessa che non ha più uso API. */
interface IRuleOption extends IGrantableRule {
  unavailable: boolean;
}

/**
 * Emissione e modifica di una chiave di integrazione. Utente e profilo di servizio si scelgono solo
 * all'emissione; la chiave in chiaro compare una sola volta, nella finestra mostrata dopo emissione
 * o rotazione.
 */
@Component({
  selector: 'app-widget-integration-key-form',
  standalone: false,
  templateUrl: './widget-integration-key-form.component.html',
  styleUrl: './widget-integration-key-form.component.scss'
})
export class WidgetIntegrationKeyFormComponent implements OnInit {
  keyId: string | null = null;
  key: IIntegrationKey | null = null;
  form: FormGroup;
  users: IUser[] = [];
  profiles: IProfile[] = [];
  ruleOptions: IRuleOption[] = [];
  isLoading = true;
  isSaving = false;
  loadFailed = false;
  profilesLoading = false;
  readonly minDate = this.toDateInput(new Date(Date.now() + 24 * 3600 * 1000));
  readonly maxDate = this.toDateInput(new Date(Date.now() + 5 * 365 * 24 * 3600 * 1000));

  constructor(private _fb: FormBuilder,
              private _route: ActivatedRoute,
              private _router: Router,
              private _dialog: MatDialog,
              private _keySrv: HttpIntegrationKeyService,
              private _userSrv: HttpUserService,
              private _profileSrv: HttpProfileService,
              private _snackbarSrv: SnackbarService) {
    const oneYear = new Date();
    oneYear.setFullYear(oneYear.getFullYear() + 1);
    this.form = this._fb.group({
      name: ['', [Validators.required, Validators.maxLength(100)]],
      userId: ['', Validators.required],
      profileId: [{value: '', disabled: true}, Validators.required],
      rules: [[] as string[]],
      expiresAt: [this.toDateInput(oneYear), Validators.required]
    });
  }

  async ngOnInit(): Promise<void> {
    this.keyId = this._route.snapshot.paramMap.get('id');
    try {
      const rules = await firstValueFrom(this._keySrv.grantableRules());
      if (this.keyId) {
        const keys = await firstValueFrom(this._keySrv.list());
        this.key = keys.find(k => k.id === this.keyId) ?? null;
        if (!this.key) {
          this._snackbarSrv.viewNotice('error', 'KEY_NOT_FOUND');
          this.loadFailed = true;
        } else {
          this.applyKey(this.key);
        }
      } else {
        this.users = (await firstValueFrom(this._userSrv.getAllUsers()) ?? [])
          .filter(u => u.enabled !== false)
          .sort((a, b) => (a.username ?? '').localeCompare(b.username ?? ''));
      }
      this.buildRuleOptions(rules ?? []);
    } catch {
      this.loadFailed = true;
    }
    this.isLoading = false;
  }

  get isNew(): boolean {
    return !this.keyId;
  }

  get status(): IntegrationKeyStatus | null {
    return this.key ? integrationKeyStatus(this.key) : null;
  }

  get isRevoked(): boolean {
    return !!this.key?.revoked;
  }

  /** Imported keys keep their historical route permissions and may have no rule. */
  get rulesOptional(): boolean {
    return !!this.key && (this.key.permissions?.length ?? 0) > 0;
  }

  get rulesMissing(): boolean {
    return !this.rulesOptional && (this.form.get('rules')?.value ?? []).length === 0;
  }

  get hasUnavailableRules(): boolean {
    const selected: string[] = this.form.get('rules')?.value ?? [];
    return this.ruleOptions.some(r => r.unavailable && selected.includes(r.name));
  }

  private applyKey(key: IIntegrationKey): void {
    this.form.patchValue({
      name: key.name,
      userId: key.userId,
      profileId: key.profileId,
      rules: [...(key.rules ?? [])],
      expiresAt: key.expiresAt ? this.toDateInput(new Date(key.expiresAt)) : ''
    });
    this.form.get('userId')?.disable();
    this.form.get('profileId')?.disable();
    if (key.revoked) this.form.disable();
  }

  private buildRuleOptions(grantable: IGrantableRule[]): void {
    const options: IRuleOption[] = grantable.map(r => ({...r, unavailable: false}));
    for (const name of this.key?.rules ?? []) {
      if (!options.some(o => o.name === name)) options.push({name, description: '', unavailable: true});
    }
    this.ruleOptions = options;
  }

  async onUserChange(userId: string): Promise<void> {
    const profileControl = this.form.get('profileId');
    profileControl?.setValue('');
    profileControl?.disable();
    this.profiles = [];
    if (!userId) return;
    this.profilesLoading = true;
    try {
      this.profiles = (await firstValueFrom(this._profileSrv.getAllProfilesByUser(userId)) ?? [])
        .filter(p => p.enabled !== false);
      if (this.profiles.length > 0) profileControl?.enable();
      if (this.profiles.length === 1) profileControl?.setValue(this.profiles[0].id);
    } catch {
      this.profiles = [];
    }
    this.profilesLoading = false;
  }

  userLabel(user: IUser): string {
    const fullName = [user.firstName, user.lastName].filter(v => !!v).join(' ');
    return fullName ? `${user.username} — ${fullName}` : user.username;
  }

  profileLabel(profile: IProfile): string {
    const name = profile.label || profile.name;
    return profile.roleName ? `${name} (${profile.roleName})` : name;
  }

  canSave(): boolean {
    return !this.isSaving && !this.isRevoked && this.form.valid && !this.rulesMissing && !this.hasUnavailableRules;
  }

  private request(): IIntegrationKeyRequest {
    const value = this.form.getRawValue();
    // Expiry at the end of the chosen local day.
    const [year, month, day] = String(value.expiresAt).split('-').map(Number);
    const expiresAt = new Date(year, month - 1, day, 23, 59, 59);
    const request: IIntegrationKeyRequest = {
      name: String(value.name ?? '').trim(),
      rules: value.rules ?? [],
      expiresAt: expiresAt.toISOString()
    };
    if (this.isNew) {
      request.userId = value.userId;
      request.profileId = value.profileId;
    }
    return request;
  }

  save(): void {
    if (!this.canSave()) {
      this.form.markAllAsTouched();
      return;
    }
    this.isSaving = true;
    if (this.isNew) {
      this._keySrv.issue(this.request()).subscribe({
        next: issued => {
          this.isSaving = false;
          this.showIssued(issued, false, () => this._router.navigate(['/client/integration-key', issued.view.id]));
        },
        error: () => this.isSaving = false
      });
    } else {
      this._keySrv.update(this.keyId!, this.request()).subscribe({
        next: view => {
          this.isSaving = false;
          this.key = view;
          this.applyKey(view);
          this._snackbarSrv.viewNotice('done', 'INTEGRATION_KEY_SAVED');
        },
        error: () => this.isSaving = false
      });
    }
  }

  rotate(): void {
    if (!this.key || this.isRevoked) return;
    this.confirm('integration-keys.confirm.rotate', 'integration-keys.action.rotate', () => {
      this.isSaving = true;
      this._keySrv.rotate(this.key!.id).subscribe({
        next: issued => {
          this.isSaving = false;
          this.key = issued.view;
          this.showIssued(issued, true);
        },
        error: () => this.isSaving = false
      });
    });
  }

  revoke(): void {
    if (!this.key || this.isRevoked) return;
    this.confirm('integration-keys.confirm.revoke', 'integration-keys.action.revoke', () => {
      this.isSaving = true;
      this._keySrv.revoke(this.key!.id).subscribe({
        next: view => {
          this.isSaving = false;
          this.key = view;
          this.applyKey(view);
          this._snackbarSrv.viewNotice('done', 'INTEGRATION_KEY_REVOKED');
        },
        error: () => this.isSaving = false
      });
    });
  }

  delete(): void {
    if (!this.key || !this.isRevoked || this.key.imported) return;
    this.confirm('integration-keys.confirm.delete', 'integration-keys.action.delete', () => {
      this.isSaving = true;
      this._keySrv.delete(this.key!.id).subscribe({
        next: () => {
          this.isSaving = false;
          this._snackbarSrv.viewNotice('done', 'INTEGRATION_KEY_DELETED');
          this.cancel();
        },
        error: () => this.isSaving = false
      });
    });
  }

  cancel(): void {
    this._router.navigate(['/client/integration-keys']);
  }

  private confirm(message: string, label: string, onConfirm: () => void): void {
    const dialogRef = this._dialog.open(WidgetConfirmDialogComponent, {
      ...Z_CONFIRM_DIALOG_CONFIG,
      data: {
        title: 'integration-keys.confirm.title',
        message,
        messageParams: {name: this.key?.name ?? ''},
        labelButtonConfim: label,
        styleButtonConfim: ''
      }
    });
    dialogRef.afterClosed().subscribe(confirmed => {
      if (confirmed) onConfirm();
    });
  }

  private showIssued(issued: IIssuedIntegrationKey, rotated: boolean, afterClose?: () => void): void {
    const dialogRef = this._dialog.open(WidgetIntegrationKeyIssuedDialogComponent, {
      disableClose: true,
      autoFocus: false,
      maxWidth: '95vw',
      data: {key: issued.key, name: issued.view.name, rotated}
    });
    // The key is not kept anywhere in this component.
    issued.key = '';
    dialogRef.afterClosed().subscribe(() => afterClose?.());
  }

  private toDateInput(date: Date): string {
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
  }
}
