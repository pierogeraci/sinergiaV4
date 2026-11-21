import {Injectable, TemplateRef} from '@angular/core';
import {NavigationEnd, Router} from '@angular/router';
import {BehaviorSubject} from 'rxjs';
import {filter} from 'rxjs/operators';

export type BreadcrumbKind = 'home' | 'search' | 'results' | 'folders' | 'item';

export interface IBreadcrumb {
  kind: BreadcrumbKind;
  label: string;
}

const HOME: IBreadcrumb = {kind: 'home', label: 'Home'};
const SEARCH: IBreadcrumb = {kind: 'search', label: 'Ricerca'};
const RESULTS: IBreadcrumb = {kind: 'results', label: 'Risultati'};
const FOLDERS: IBreadcrumb = {kind: 'folders', label: 'Cartelle'};
const ITEM_DEFAULT_LABEL = 'Dettaglio';

/**
 * Percorso (breadcrumb) mostrato sotto la testata del Documentale.
 * Il percorso dipende dalla provenienza: l'istanza aperta da Risultati mostra
 * Home > Ricerca > Risultati > istanza, quella aperta dalla Home mostra Home > istanza.
 * Le rotte Home, Ricerca e Risultati lo ricalcolano sempre in modo deterministico,
 * quindi back e forward del browser restano coerenti.
 */
@Injectable({providedIn: 'root'})
export class SinergiaBreadcrumbService {
  readonly trail$ = new BehaviorSubject<IBreadcrumb[]>([HOME]);
  /** Controlli (ritorno, Precedente/Successivo) che la pagina del record mostra nella barra del percorso. */
  readonly controls$ = new BehaviorSubject<TemplateRef<unknown> | null>(null);
  private lastItemUrl: string | null = null;

  constructor(private _router: Router) {
    this.update(this._router.url);
    this._router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe((event: NavigationEnd) => this.update(event.urlAfterRedirects));
  }

  /** Imposta l'etichetta dell'ultima voce quando e un'istanza. */
  setLeafLabel(label: string | null | undefined): void {
    const trail = this.trail$.value;
    const last = trail[trail.length - 1];
    const text = (label ?? '').toString().trim();
    if (last?.kind !== 'item' || !text || last.label === text) {
      return;
    }
    this.trail$.next([...trail.slice(0, -1), {kind: 'item', label: text}]);
  }

  /** Classifica l'URL e calcola il nuovo percorso. */
  update(url: string): void {
    const path = (url || '/').split('?')[0].split('#')[0];
    const first = path.split('/').filter(part => !!part)[0] ?? '';
    const previous = this.trail$.value;

    if (first === '' || first === 'workplace') {
      this.next([HOME]);
    } else if (first === 'search') {
      this.next([HOME, SEARCH]);
    } else if (first === 'search-results') {
      this.next([HOME, SEARCH, RESULTS]);
    } else if (first === 'folders') {
      this.next([HOME, FOLDERS]);
    } else if (first === 'item') {
      // sotto-pagine dell'istanza (anteprima asset, correlati, lookup): il percorso resta quello dell'istanza
      if (/^\/item\/(asset_preview|all-related|lookup-)/.test(path)) {
        return;
      }
      if (this.lastItemUrl === path && previous[previous.length - 1]?.kind === 'item') {
        return;
      }
      this.lastItemUrl = path;
      const base = previous.filter(crumb => crumb.kind !== 'item');
      this.next([...(base.length ? base : [HOME]), {kind: 'item', label: ITEM_DEFAULT_LABEL}]);
    }
  }

  private next(trail: IBreadcrumb[]): void {
    const current = this.trail$.value;
    if (trail.length === current.length && trail.every((crumb, i) => crumb.kind === current[i].kind && crumb.label === current[i].label)) {
      return;
    }
    if (trail[trail.length - 1].kind !== 'item') {
      this.lastItemUrl = null;
    }
    this.trail$.next(trail);
  }
}
