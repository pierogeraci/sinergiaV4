import {Component, EventEmitter, Input, OnChanges, Output, OnDestroy, SimpleChanges} from '@angular/core';
import {Subscription} from 'rxjs';
import {finalize} from 'rxjs/operators';

// models
import {IHistories, IItem} from '../../../../../../models';

// services
import {SinergiaWidgetItemHttpService} from '../../services/sinergia-widget-item-http.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

/** Evento della timeline: attività consecutive uguali dello stesso utente sono raggruppate. */
export interface IHistoryEvent {
  date: string;
  lastDate: string;
  activity: string;
  description: string;
  state: string;
  user: string;
  role: string;
  count: number;
  consultation: boolean;
}

/** Tutta la storia del record: il servizio richiede un filtro sulla data. */
const FULL_HISTORY_SEARCH = 'creationDate>=2000-01-01T00:00:00.000Z';

/**
 * Tab «Storia» della pagina del record: timeline delle attività registrate.
 * Le consultazioni (visualizzazioni del record) sono nascoste per default.
 */
@Component({
  selector: 'sinergia-item-history',
  templateUrl: './sinergia-item-history.component.html',
  styleUrls: ['./sinergia-item-history.component.scss']
})
export class SinergiaItemHistoryComponent implements OnChanges, OnDestroy {
  @Input() item: IItem;
  /** La storia si carica solo quando il tab è visibile. */
  @Input() active = false;
  /** Numero di attività (consultazioni escluse) per il contatore del tab. */
  @Output() countChange = new EventEmitter<number>();

  language: string;
  isLoading = false;
  loadError = false;
  showConsultations = false;
  events: IHistoryEvent[] = [];

  private loadedId: string = null;
  private subscription: Subscription;

  constructor(private zwItemHttpSrv: SinergiaWidgetItemHttpService,
              private zLocaleSrv: SinergiaLocaleService) {
    this.language = this.zLocaleSrv.getCurrentLanguage();
  }

  ngOnChanges(changes: SimpleChanges): void {
    const itemId = this.item?.data?.jcrUUID || null;
    if (!itemId) {
      this.loadedId = null;
      this.events = [];
      return;
    }
    // ricaricare quando si torna sul tab dopo una modifica del record
    const key = itemId + '|' + ((this.item?.data as any)?.modificationDate ?? '');
    if (this.active && key !== this.loadedId) {
      this.loadedId = key;
      this.load(itemId);
    }
  }

  ngOnDestroy(): void {
    this.subscription?.unsubscribe();
  }

  /** Eventi mostrati: senza consultazioni, salvo richiesta esplicita. */
  get visibleEvents(): IHistoryEvent[] {
    return this.showConsultations ? this.events : this.events.filter(event => !event.consultation);
  }

  get consultationCount(): number {
    return this.events.filter(event => event.consultation).reduce((total, event) => total + event.count, 0);
  }

  reload(): void {
    const itemId = this.item?.data?.jcrUUID;
    if (itemId) {
      this.load(itemId);
    }
  }

  private load(itemId: string): void {
    this.subscription?.unsubscribe();
    this.isLoading = true;
    this.loadError = false;
    this.subscription = this.zwItemHttpSrv.getItemHistory({search: FULL_HISTORY_SEARCH, itemId})
      .pipe(finalize(() => this.isLoading = false))
      .subscribe((response: IHistories[]) => {
        this.events = this.toEvents(response || []);
        this.countChange.emit(this.events.filter(event => !event.consultation).length);
      }, () => {
        this.loadError = true;
        this.events = [];
      });
  }

  /** Ordina dalla più vecchia alla più recente e raggruppa le attività consecutive uguali. */
  private toEvents(history: any[]): IHistoryEvent[] {
    const sorted = [...history].sort((first, second) => Date.parse(first?.creationDate) - Date.parse(second?.creationDate));
    const events: IHistoryEvent[] = [];
    for (const entry of sorted) {
      const activity = this.text(entry?.activityMultilingual) || entry?.activity || 'Attività';
      const event: IHistoryEvent = {
        date: entry?.creationDate,
        lastDate: entry?.creationDate,
        activity,
        description: this.text(entry?.descriptionMultilingual),
        state: this.text(entry?.additionalDataMultilingual?.state),
        user: entry?.additionalUserData?.nominative || entry?.creationUser || 'Sistema',
        role: this.text(entry?.additionalUserDataMultilingual?.role),
        count: 1,
        consultation: /^visualizzazione|^view/i.test(this.text(entry?.activityMultilingual, 'it') || activity)
      };
      const previous = events[events.length - 1];
      if (previous && previous.activity === event.activity && previous.description === event.description && previous.user === event.user && previous.state === event.state) {
        previous.count++;
        previous.lastDate = event.date;
      } else {
        events.push(event);
      }
    }
    return events;
  }

  private text(value: any, language: string = this.language): string {
    if (!value) {
      return '';
    }
    if (typeof value === 'string') {
      return value;
    }
    return value[language] || value.it || value.en || '';
  }
}
