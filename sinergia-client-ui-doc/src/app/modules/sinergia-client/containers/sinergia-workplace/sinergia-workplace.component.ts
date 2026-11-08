import {Component, OnDestroy, OnInit} from '@angular/core';
import {Subscription} from 'rxjs';
import {filter} from 'rxjs/operators';

import {IEntity, IEntityData, IEntitysFilters, IUncleanMode} from '../../../../models';
import {SinergiaStoreService} from '../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../services/sinergia-locale.service';
import {SinergiaService} from '../../../../services/sinergia.service';
import {KeycloakAuthService} from '../../../../services/keycloak-auth-service.service';
import {ITEM_PATH, PAGE_STEP} from '../../../../config/config';
import {SinergiaWidgetEntityHttpService} from '../../components/sinergia-widget-entity/services/sinergia-widget-entity-http.service';

type WorkflowState = 'open' | 'closed' | 'featured';

@Component({
  selector: 'sinergia-workplace',
  templateUrl: './sinergia-workplace.component.html',
  styleUrls: ['./sinergia-workplace.component.scss']
})
export class SinergiaWorkplaceComponent implements OnInit, OnDestroy {
  greeting = '';
  firstName = '';
  language = 'it-IT';
  entities: IEntity[] = [];
  entityConfigs: {[name: string]: IEntityData} = {};
  createEntities: IEntity[] = [];

  activeRecentEntity: IEntity | null = null;
  activeRecentMode: IUncleanMode | null = null;
  initialRecentFilters: IEntitysFilters | null = null;
  recentFixedFilters: any[] = [];
  recentCounts: {[entityName: string]: number | null} = {};
  recentCountsLoading = false;
  recentCountError = false;
  currentUsername: string | null = null;

  activeWorkflow: WorkflowState = 'open';
  workflowFixedFilters: any[] = [];
  workflowCounts: {[key in WorkflowState]?: number} = {};

  private subscriptions = new Subscription();
  private recentCutoffIso: string | null = null;
  private recentCountsRequestKey: string | null = null;

  constructor(private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
              private _zSinergiaSrv: SinergiaService,
              private _zAuthSrv: KeycloakAuthService,
              private _zwEntityHttpSrv: SinergiaWidgetEntityHttpService) {
    this.language = this._zLocaleSrv.getCurrentLanguage();
  }

  ngOnInit(): void {
    const hour = new Date().getHours();
    this.greeting = hour < 13 ? 'Buongiorno' : hour < 18 ? 'Buon pomeriggio' : 'Buonasera';

    const user: any = this._zStoreSrv.getAuth('user');
    this.firstName = user?.firstName || '';
    this.currentUsername = this._zAuthSrv.getUsernameFromToken();
    this.updateWorkflowFilters();

    this.subscriptions.add(
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'initConfig', 'entities'])
        .pipe(filter((value: any) => Array.isArray(value)))
        .subscribe((entities: IEntity[]) => {
          // Native uses ENTITY; legacy JCR uses entity. Both entries have already
          // passed publication, showInClientCatalog and permission checks.
          // Also exclude folders if an older session still has them cached.
          this.entities = entities.filter(entity => !!entity.key &&
            entity.sinergiaFolder !== true &&
            (!entity.type || entity.type.toLowerCase() === 'entity'));
          if (!this.activeRecentEntity || !this.entities.some(entity => entity.key === this.activeRecentEntity.key)) {
            this.activeRecentEntity = this.entities[0] || null;
          }
          this.updateRecentFeed();
          this.updateCreateEntities();
        })
    );

    this.subscriptions.add(
      this._zStoreSrv.getPropertySubject$(['clientConfig', 'entities'])
        .pipe(filter((value: any) => !!value && typeof value === 'object'))
        .subscribe((configs: {[name: string]: IEntityData}) => {
          this.entityConfigs = configs;
          this.updateRecentFeed();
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

  get recentTitle(): string {
    return this.isEnglish ? 'Recently modified by me' : 'Modificati di recente da me';
  }

  get workflowTitle(): string {
    return this.isEnglish ? 'Workflow' : 'Workflow';
  }

  get favoritesTitle(): string {
    return this.isEnglish ? 'Favorites' : 'Preferiti';
  }

  get workflowOpenLabel(): string {
    return this.isEnglish ? 'Open' : 'Aperti';
  }

  get workflowClosedLabel(): string {
    return this.isEnglish ? 'Closed' : 'Chiusi';
  }

  get workflowFeaturedLabel(): string {
    return this.isEnglish ? 'Featured items' : 'Items in Evidenza';
  }

  get welcomeDescription(): string {
    return this.isEnglish
      ? 'Continue your work, search records or create a new one'
      : 'Riprendi il lavoro, cerca tra le istanze o creane una nuova';
  }

  selectRecentEntity(entity: IEntity): void {
    if (this.activeRecentEntity?.key === entity.key) {
      return;
    }
    this.activeRecentEntity = entity;
    this.updateRecentFeed();
  }

  selectWorkflow(state: WorkflowState): void {
    if (this.activeWorkflow === state) {
      return;
    }
    this.activeWorkflow = state;
    this.updateWorkflowFilters();
  }

  hasRecentCount(entityName: string): boolean {
    return Object.prototype.hasOwnProperty.call(this.recentCounts, entityName);
  }

  onWorkflowCountChange(count: number | null): void {
    if (count === null || !Number.isFinite(count)) {
      return;
    }
    this.workflowCounts[this.activeWorkflow] = count;
  }

  createNew(entity: IEntity): void {
    this._zStoreSrv.bufferCurrentState();
    this._zStoreSrv.setItemState('id', 'create_new');
    this._zStoreSrv.setItemState('entityName', entity.key);
    this._zSinergiaSrv.executeNavigate(ITEM_PATH);
  }

  private updateRecentFeed(): void {
    this.activeRecentMode = null;
    this.initialRecentFilters = null;
    this.recentFixedFilters = [];

    if (!this.activeRecentEntity || !this.currentUsername) {
      return;
    }

    const entity = this.activeRecentEntity;
    const config = this.entityConfigs[entity.key];
    this.activeRecentMode = {
      entityName: entity.key,
      color: config?.color || '',
      icon: config?.icon || 'description',
      title: this.getEntityPluralLabel(entity),
      subtitle: ''
    };

    if (!this.recentCutoffIso) {
      const cutoff = new Date();
      cutoff.setDate(cutoff.getDate() - 30);
      this.recentCutoffIso = cutoff.toISOString();
    }
    this.initialRecentFilters = {
      limit: String(PAGE_STEP),
      searchId: null,
      orderBy: 'modificationDate',
      type: 'DESC',
      search: []
    };
    this.recentFixedFilters = [
      {
        fieldName: 'modificationUser',
        operationType: 'EQ',
        logicalCondition: 'AND_MANDATORY',
        value: this.currentUsername
      },
      {
        fieldName: 'modificationDate',
        operationType: 'GTE',
        logicalCondition: 'AND_MANDATORY',
        value: this.recentCutoffIso
      }
    ];
    this.loadRecentCounts();
  }

  private loadRecentCounts(): void {
    const entityNames = this.entities.map(entity => entity.key).filter(Boolean);
    if (!this.currentUsername || !entityNames.length || !this.recentFixedFilters.length) {
      return;
    }
    const requestKey = JSON.stringify([this.currentUsername, this.recentCutoffIso, entityNames]);
    if (this.recentCountsRequestKey === requestKey) {
      return;
    }
    this.recentCountsRequestKey = requestKey;
    this.recentCountsLoading = true;
    this.recentCountError = false;
    this.recentCounts = Object.fromEntries(entityNames.map(name => [name, null]));

    this.subscriptions.add(
      this._zwEntityHttpSrv.postEntitySearchCounts(entityNames, this.recentFixedFilters, 'RECENT')
        .subscribe(counts => {
          this.recentCountsLoading = false;
          for (const entityName of entityNames) {
            const count = Number(counts?.[entityName]);
            if (Number.isFinite(count) && count >= 0) {
              this.recentCounts[entityName] = count;
            } else {
              this.recentCounts[entityName] = null;
              this.recentCountError = true;
            }
          }
        }, error => {
          this.recentCountsLoading = false;
          this.recentCountError = true;
          this.recentCountsRequestKey = null;
          console.warn('Impossibile caricare i conteggi dei tab recenti', error);
        })
    );
  }

  private updateWorkflowFilters(): void {
    if (this.activeWorkflow === 'featured') {
      this.workflowFixedFilters = [];
      return;
    }

    this.workflowFixedFilters = [{
      fieldName: 'taskSummary.status',
      operationType: this.activeWorkflow === 'closed' ? 'IN' : 'NIN',
      logicalCondition: 'AND_MANDATORY',
      value: ['Completed', 'Aborted']
    }];
  }

  private updateCreateEntities(): void {
    this.createEntities = this.entities.filter(entity =>
      this.entityConfigs[entity.key]?.creatable === '1'
    );
  }

  getEntityPluralLabel(entity: IEntity): string {
    // The entity catalog label is plural; the full entity configuration label is singular.
    const labels: any = entity.labelMultilingual || {};
    return labels[this.language] || labels[this.language.split('-')[0]] ||
      labels['it-IT'] || labels.it || entity.key;
  }
}
