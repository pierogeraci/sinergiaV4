import {Component, EventEmitter, Input, OnChanges, OnDestroy, Output, SimpleChanges} from '@angular/core';
import {TranslateService} from '@ngx-translate/core';
import {Subscription} from 'rxjs';
import {finalize} from 'rxjs/operators';

// services
import {SinergiaWidgetItemHttpService} from '../../../../components/sinergia-widget-item/services/sinergia-widget-item-http.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';

/** Storico della cartella: consultazioni escluse per impostazione iniziale. */
export interface IFolderHistoryEvent {
  date: string;
  activity: string;
  description: string;
  user: string;
}

const FULL_HISTORY_SEARCH = 'creationDate>=2000-01-01T00:00:00.000Z';

@Component({
  selector: 'sinergia-folder-history',
  templateUrl: './sinergia-folder-history.component.html',
  styleUrls: ['./sinergia-folder-history.component.scss']
})
export class SinergiaFolderHistoryComponent implements OnChanges, OnDestroy {

  @Input() itemId: string | null = null;
  /** La storia si legge solo quando la scheda è attiva. */
  @Input() active = false;
  /** Numero di attività non-consultazione visibili, null prima della lettura o dopo un errore. */
  @Output() countChange = new EventEmitter<number | null>();

  isLoading = false;
  loadError = false;
  showConsultations = false;
  events: IFolderHistoryEvent[] = [];

  private loadedId: string | null = null;
  private subscription: Subscription;

  constructor(private _itemHttp: SinergiaWidgetItemHttpService,
              private _locale: SinergiaLocaleService,
              private _translate: TranslateService) {
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes.itemId && changes.itemId.currentValue !== changes.itemId.previousValue) {
      this.subscription?.unsubscribe();
      this.loadedId = null;
      this.events = [];
      this.loadError = false;
      this.isLoading = false;
      this.countChange.emit(null);
    }
    if (this.active && this.itemId && this.itemId !== this.loadedId) {
      this.load(this.itemId);
    }
  }

  ngOnDestroy(): void {
    this.subscription?.unsubscribe();
  }

  get visibleEvents(): IFolderHistoryEvent[] {
    return this.showConsultations ? this.events : this.events.filter(event => !this.isConsultation(event.activity));
  }

  get consultationCount(): number {
    return this.events.filter(event => this.isConsultation(event.activity)).length;
  }

  reload(): void {
    if (this.itemId) {
      this.load(this.itemId);
    }
  }

  private load(itemId: string): void {
    this.subscription?.unsubscribe();
    this.loadedId = itemId;
    this.isLoading = true;
    this.loadError = false;
    this.countChange.emit(null);
    this.subscription = this._itemHttp.getItemHistory({search: FULL_HISTORY_SEARCH, itemId})
      .pipe(finalize(() => this.isLoading = false))
      .subscribe({
        next: (response: any[]) => {
          this.events = this.toEvents(Array.isArray(response) ? response : []);
          this.countChange.emit(this.events.filter(event => !this.isConsultation(event.activity)).length);
        },
        error: () => {
          this.loadError = true;
          this.events = [];
          this.countChange.emit(null);
        }
      });
  }

  private toEvents(history: any[]): IFolderHistoryEvent[] {
    return [...history]
      .sort((a, b) => this.timestamp(a?.creationDate) - this.timestamp(b?.creationDate))
      .map(entry => ({
        date: entry?.creationDate || '',
        activity: this.text(entry?.activityMultilingual) || entry?.activity || this._translate.instant('sinergia-client.folders.history.default-activity'),
        description: this.text(entry?.descriptionMultilingual),
        user: entry?.additionalUserData?.nominative || entry?.creationUser || this._translate.instant('sinergia-client.folders.history.system')
      }));
  }

  private timestamp(value: unknown): number {
    const parsed = typeof value === 'string' ? Date.parse(value) : NaN;
    return Number.isFinite(parsed) ? parsed : 0;
  }

  private text(value: any): string {
    if (!value) {
      return '';
    }
    if (typeof value === 'string') {
      return value;
    }
    const language = this._locale.getCurrentLanguage();
    return value[language] || value.it || value.en || '';
  }

  private isConsultation(activity: string): boolean {
    return /^visualizzazione|^view/i.test(activity || '');
  }
}
