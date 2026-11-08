import {ChangeDetectorRef, Component, HostListener, OnDestroy, OnInit} from '@angular/core';
import {Subscription} from 'rxjs';
import {filter} from 'rxjs/operators';
import {IEntity, IEntityData} from '../../../../models';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {ITEM_PATH} from '../../../../config/config';

/**
 * Pulsante «Nuovo» della barra del breadcrumb: apre un popup con le entità che l'utente può creare.
 * L'elenco del catalogo Client è già filtrato per pubblicazione e permessi; qui si escludono
 * le cartelle e si tengono solo le entità con creazione abilitata.
 */
@Component({
  selector: 'sinergia-new-entity-button',
  templateUrl: './sinergia-new-entity-button.component.html',
  styleUrls: ['./sinergia-new-entity-button.component.scss']
})
export class SinergiaNewEntityButtonComponent implements OnInit, OnDestroy {
  entities: IEntity[] = [];
  configs: {[name: string]: IEntityData} = {};
  createEntities: IEntity[] = [];
  open = false;
  listOpen = false;
  query = '';
  selected: IEntity | null = null;
  language = 'it-IT';

  private subscriptions = new Subscription();

  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zSinergiaSrv: SinergiaService,
              private _cdr: ChangeDetectorRef) {
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  ngOnInit(): void {
    this.subscriptions.add(
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'entities'])
        .pipe(filter((value: any) => Array.isArray(value)))
        .subscribe((entities: IEntity[]) => {
          this.entities = entities.filter(entity => !!entity.key &&
            entity.sinergiaFolder !== true &&
            (!entity.type || entity.type.toLowerCase() === 'entity'));
          this.updateCreateEntities();
        })
    );
    this.subscriptions.add(
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'entities'])
        .pipe(filter((value: any) => !!value && typeof value === 'object'))
        .subscribe((configs: {[name: string]: IEntityData}) => {
          this.configs = configs;
          this.updateCreateEntities();
        })
    );
  }

  ngOnDestroy(): void {
    this.subscriptions.unsubscribe();
  }

  get isEnglish(): boolean {
    return this.language.toLowerCase().startsWith('en');
  }

  get filtered(): IEntity[] {
    const q = this.query.trim().toLowerCase();
    return q ? this.createEntities.filter(e => this.label(e).toLowerCase().includes(q)) : this.createEntities;
  }

  label(entity: IEntity): string {
    // Il catalogo ha l'etichetta al plurale; la configurazione completa quella al singolare.
    const labels: any = entity.labelMultilingual || {};
    return labels[this.language] || labels[this.language.split('-')[0]] ||
      labels['it-IT'] || labels.it || entity.key;
  }

  openDialog(): void {
    this.query = '';
    this.selected = null;
    this.listOpen = false;
    this.open = true;
  }

  close(): void {
    this.open = false;
    this.listOpen = false;
  }

  onQuery(value: string): void {
    this.query = value;
    this.selected = null;
    this.listOpen = true;
  }

  choose(entity: IEntity): void {
    this.selected = entity;
    this.query = this.label(entity);
    this.listOpen = false;
  }

  confirm(): void {
    if (!this.selected) {
      return;
    }
    const entity = this.selected;
    this.close();
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setItemState('id', 'create_new');
    this._zStoreSrv.setItemState('entityName', entity.key);
    this._zSinergiaSrv.executeNavigate(ITEM_PATH);
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    if (this.open) {
      this.close();
      this._cdr.markForCheck();
    }
  }

  private updateCreateEntities(): void {
    this.createEntities = this.entities.filter(entity => this.configs[entity.key]?.creatable === '1');
  }
}
