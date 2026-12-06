import {ChangeDetectionStrategy, Component, EventEmitter, Output} from '@angular/core';
import {IBreadcrumb, SinergiaBreadcrumbService} from '../../services/sinergia-breadcrumb.service';

@Component({
  selector: 'sinergia-breadcrumb',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <nav class="doc-breadcrumb" aria-label="Percorso di navigazione">
      <ol>
        <ng-container *ngFor="let crumb of trail$ | async; let last = last">
          <li>
            <span *ngIf="last" class="doc-breadcrumb__current" aria-current="page">{{ crumb.label }}</span>
            <button *ngIf="!last" type="button" class="doc-breadcrumb__link"
                    (click)="navigate.emit(crumb)">{{ crumb.label }}</button>
          </li>
          <li *ngIf="!last" class="doc-breadcrumb__sep" aria-hidden="true">&rsaquo;</li>
        </ng-container>
      </ol>
    </nav>
  `,
  styles: [`
    .doc-breadcrumb { padding: 12px 16px; background: #fff; font-size: 12px; }
    ol { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; margin: 0; padding: 0; list-style: none; }
    .doc-breadcrumb__link { text-transform: none; padding: 0; border: 0; background: transparent; color: #005aa9; font: inherit; font-weight: 600; cursor: pointer; }
    .doc-breadcrumb__link:hover { text-decoration: underline; }
    .doc-breadcrumb__current { text-transform: none; color: #374151; font-weight: 700; }
    .doc-breadcrumb__sep { color: #9ca3af; }
  `]
})
export class SinergiaBreadcrumbComponent {
  @Output() navigate = new EventEmitter<IBreadcrumb>();
  readonly trail$ = this._breadcrumbSrv.trail$;

  constructor(private _breadcrumbSrv: SinergiaBreadcrumbService) {}
}
