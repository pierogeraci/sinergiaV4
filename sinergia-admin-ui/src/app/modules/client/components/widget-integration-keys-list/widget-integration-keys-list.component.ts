import {Component, OnInit} from '@angular/core';
import {Router} from '@angular/router';

import {IIntegrationKey} from '../../models/interface';
import {HttpIntegrationKeyService} from '../../services/http-integration-key.service';

/** Stato mostrato in lista, in ordine di priorità. */
export type IntegrationKeyStatus = 'revoked' | 'expired' | 'disabled' | 'active';

export function integrationKeyStatus(key: IIntegrationKey): IntegrationKeyStatus {
  if (key.revoked) return 'revoked';
  if (key.expired) return 'expired';
  if (!key.enabled) return 'disabled';
  return 'active';
}

/**
 * Elenco delle chiavi di integrazione con cui i sistemi esterni invocano le regole API su sinergia-api.
 */
@Component({
  selector: 'app-widget-integration-keys-list',
  standalone: false,
  templateUrl: './widget-integration-keys-list.component.html',
  styleUrl: './widget-integration-keys-list.component.scss'
})
export class WidgetIntegrationKeysListComponent implements OnInit {
  readonly displayedColumns = ['name', 'keyId', 'username', 'profileName', 'rules', 'expiresAt', 'status'];
  keys: IIntegrationKey[] = [];
  isLoading = false;
  loadFailed = false;

  constructor(private _router: Router, private _keySrv: HttpIntegrationKeyService) {
  }

  ngOnInit(): void {
    this.refreshList();
  }

  refreshList(): void {
    this.isLoading = true;
    this.loadFailed = false;
    this._keySrv.list().subscribe({
      next: keys => {
        this.keys = keys ?? [];
        this.isLoading = false;
      },
      error: () => {
        this.keys = [];
        this.loadFailed = true;
        this.isLoading = false;
      }
    });
  }

  status(key: IIntegrationKey): IntegrationKeyStatus {
    return integrationKeyStatus(key);
  }

  rulesLabel(key: IIntegrationKey): string {
    return (key.rules ?? []).join(', ');
  }

  gotoNewKey(): void {
    this._router.navigate(['/client/integration-key']);
  }

  openKey(key: IIntegrationKey): void {
    this._router.navigate(['/client/integration-key', key.id]);
  }
}
