import {Injectable, TemplateRef} from '@angular/core';
import {NavigationEnd, Router} from '@angular/router';
import {BehaviorSubject, Subject} from 'rxjs';
import {filter} from 'rxjs/operators';

export type BreadcrumbKind = 'home' | 'search' | 'results' | 'folders' | 'folder' | 'item';

/** Cartella del percorso mostrato nella pagina Cartelle, dalla radice alla cartella selezionata. */
export interface IFolderCrumb {
  id: string;
  entityName: string;
  title: string;
}

export interface IBreadcrumb {
  kind: BreadcrumbKind;
  label: string;
  /** Solo per `folder`: la cartella a cui la voce rimanda. */
  folder?: IFolderCrumb;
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
  /** Richieste di selezione di una cartella (clic su una voce del percorso), raccolte dalla pagina Cartelle. */
  readonly folderSelectRequest$ = new Subject<IFolderCrumb[]>();
  private folderPath: IFolderCrumb[] = [];
  /** Cartelle antenate del documento aperto (dalla radice al padre), se è collegato a una cartella. */
  private itemFolderPath: IFolderCrumb[] = [];
  private itemOrigin: IBreadcrumb[] = [HOME];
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

  /**
   * Percorso della cartella selezionata nella pagina Cartelle (dalla radice alla cartella);
   * null o vuoto quando non c'è una selezione leggibile: resta Home > Cartelle.
   */
  setFolderPath(path: IFolderCrumb[] | null): void {
    this.folderPath = (path || []).filter(step => !!step?.id);
    if (/^\/folders(\/|$|\?)/.test((this._router.url || '').split('#')[0])) {
      this.next(this.foldersTrail());
    }
  }

  /**
   * Percorso delle cartelle del documento aperto (dalla radice al padre). Con un padre il percorso
   * diventa Home > Cartelle > ... > titolo del documento, qualunque sia la provenienza; senza padre
   * (o con percorso non leggibile) resta quello di provenienza.
   */
  setItemFolderPath(path: IFolderCrumb[] | null): void {
    this.itemFolderPath = (path || []).filter(step => !!step?.id);
    const trail = this.trail$.value;
    const last = trail[trail.length - 1];
    if (last?.kind !== 'item') {
      return;
    }
    this.next([...this.itemBase(trail.slice(0, -1)), last], true);
  }

  private itemBase(previous: IBreadcrumb[]): IBreadcrumb[] {
    if (this.itemFolderPath.length) {
      return this.collapsedFoldersTrail(this.itemFolderPath);
    }
    return this.itemOrigin.length ? this.itemOrigin : [HOME];
  }

  /** Chiede alla pagina Cartelle di selezionare la cartella indicata (con il percorso fino a lei). */
  selectFolder(crumb: IBreadcrumb): void {
    const source = this.folderPath.length ? this.folderPath : this.itemFolderPath;
    const index = source.findIndex(step => step.id === crumb.folder?.id);
    if (index >= 0) {
      this.folderSelectRequest$.next(source.slice(0, index + 1));
    }
  }

  /**
   * Percorso per un documento: tutte le cartelle antenate in un'unica voce cliccabile
   * («Archivio › Pratiche 2026») che rimanda all'ultima cartella a cui il documento è collegato.
   */
  private collapsedFoldersTrail(path: IFolderCrumb[]): IBreadcrumb[] {
    if (!path.length) {
      return [HOME, FOLDERS];
    }
    const last = path[path.length - 1];
    const label = path.map(step => step.title || step.entityName).join(' \u203A ');
    return [HOME, FOLDERS, {kind: 'folder' as const, label, folder: last}];
  }

  private foldersTrail(path: IFolderCrumb[] = this.folderPath): IBreadcrumb[] {
    return [HOME, FOLDERS, ...path.map(step =>
      ({kind: 'folder' as const, label: step.title || step.entityName, folder: step}))];
  }

  /** Classifica l'URL e calcola il nuovo percorso. */
  update(url: string): void {
    const path = (url || '/').split('?')[0].split('#')[0];
    const first = path.split('/').filter(part => !!part)[0] ?? '';
    const previous = this.trail$.value;

    if (first !== 'folders' && first !== 'item') {
      this.folderPath = [];
      this.itemFolderPath = [];
    }
    if (first === '' || first === 'workplace') {
      this.next([HOME]);
    } else if (first === 'search') {
      this.next([HOME, SEARCH]);
    } else if (first === 'search-results') {
      this.next([HOME, SEARCH, RESULTS]);
    } else if (first === 'folders') {
      this.itemFolderPath = [];
      this.next(this.foldersTrail());
    } else if (first === 'item') {
      // sotto-pagine dell'istanza (anteprima asset, correlati, lookup): il percorso resta quello dell'istanza
      if (/^\/item\/(asset_preview|all-related|lookup-)/.test(path)) {
        return;
      }
      if (this.lastItemUrl === path && previous[previous.length - 1]?.kind === 'item') {
        return;
      }
      this.lastItemUrl = path;
      this.itemFolderPath = [];
      if (previous[previous.length - 1]?.kind !== 'item') {
        // provenienza del documento: percorso da cui si arriva, senza cartelle del documento
        this.itemOrigin = previous.some(crumb => crumb.kind === 'folders') && this.folderPath.length
          ? this.collapsedFoldersTrail(this.folderPath)
          : previous.filter(crumb => crumb.kind !== 'item' && crumb.kind !== 'folder');
      }
      const base = this.itemOrigin;
      this.next([...(base.length ? base : [HOME]), {kind: 'item', label: ITEM_DEFAULT_LABEL}]);
    }
  }

  private next(trail: IBreadcrumb[], keepItemUrl = false): void {
    const current = this.trail$.value;
    if (trail.length === current.length && trail.every((crumb, i) => crumb.kind === current[i].kind && crumb.label === current[i].label
      && crumb.folder?.id === current[i].folder?.id)) {
      return;
    }
    if (trail[trail.length - 1].kind !== 'item' && !keepItemUrl) {
      this.lastItemUrl = null;
    }
    this.trail$.next(trail);
  }
}
