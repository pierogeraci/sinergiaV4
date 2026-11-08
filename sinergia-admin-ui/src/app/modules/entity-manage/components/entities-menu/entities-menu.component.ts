import {ChangeDetectorRef, Component, EventEmitter, Input, OnDestroy, OnInit, Output} from '@angular/core';
import {ISubscriptionCollection} from '../../../shared/models/general-interface';
import {FlatTreeControl} from '@angular/cdk/tree';
import {ActivatedRoute, Router} from '@angular/router';
import {MatTreeFlatDataSource, MatTreeFlattener} from '@angular/material/tree';
import {MatDialog} from '@angular/material/dialog';

// services
import {I18nService} from '../../../shared/services/i18n.service';
import {HttpEntityService} from '../../services/http-entity.service';
import {ManageEntityMenuService} from '../../services/manage-entity-menu.service';

// settings
import {
  DRAFT_ENTITY_STATUS,
  ENTITY_TYPE_CHILDREN_TREE,
  ENTITY_TYPE_VOICE_MENU_ICON,
  FIRST_LEVEL_TREE_ENTITIES_MENU,
  PUBLISH_ENTITY_STATUS
} from '../../models/settings';
import {
  DEFAULT_LANGUAGE,
  ENTITY_FORM_PATH,
  ENTITY_MANAGE,
  Z_TYPE_PROPERTY_CONFIG
} from '../../../shared/models/settings';

// ext lib
import cloneDeep from 'lodash/cloneDeep';
import {firstValueFrom} from 'rxjs';

// interface
import {IEntityMenuVoice} from '../../../client/models/interface';
import {IEntity, IProperty} from '../../models/interfaces';

// components
import {
  WidgetSelectPropertyTypeComponent
} from './components/widget-select-property-type/widget-select-property-type.component';

@Component({
  selector: 'app-entities-menu',
  standalone: false,
  templateUrl: './entities-menu.component.html',
  styleUrl: './entities-menu.component.scss'
})
export class EntitiesMenuComponent implements OnInit, OnDestroy {
  // Open/Close sidenav
  @Input() opened: boolean | undefined;

  // emitted event to execute action value permitted
  @Output() setMenu: EventEmitter<any> = new EventEmitter<any>();

  treeControl = new FlatTreeControl<any>(node => node.level, node => node.expandable);
  treeFlattener: any;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;

  // data of tree
  dataSource: any;
  // current language
  language: string;
  // entities menu
  // entities menu
  menu: IEntityMenuVoice[];
  // Screen with
  screenWidth: number;
  // jcrUUID selected node
  idSelectedNode: string | null;
  // icon list for entities menu
  iconListMenu: any[];
  // const
  draftDeliveryStatus = DRAFT_ENTITY_STATUS;
  // const entity type
  entityTypeChildrenTree = ENTITY_TYPE_CHILDREN_TREE;
  searchQuery = '';
  loading = false;
  loadError = false;
  childrenError = false;
  loadingNodes = new Set<string>();
  private expandedKeys = new Set<string>();
  private selectedKey = '';

  get italian(): boolean { return this.language === DEFAULT_LANGUAGE; }

  get visibleEntities(): IEntityMenuVoice[] {
    const query = this.searchQuery.trim().toLocaleLowerCase();
    return this.menu.filter(entity => !query || this.entityDescription(entity).toLocaleLowerCase().includes(query));
  }

  entityDescription(node: any): string {
    return (this.italian ? node.labelSingleIT : node.labelSingleEN)
      || node.labelSingleIT || node.labelSingleEN || '';
  }

  nodeLabel(node: any): string {
    return node.entityType === this.entityTypeChildrenTree.entity
      ? this.entityDescription(node) || node.entityName : node.name;
  }

  nodeKey(node: any): string {
    return `${node.parentNode || ''}:${node.entityType || ''}:${node.id}`;
  }

  isSelected(node: any): boolean {
    return this.selectedKey ? this.selectedKey === this.nodeKey(node)
      : !!this.idSelectedNode && this.idSelectedNode === node.id;
  }

  filterEntities(value: string): void {
    this.searchQuery = value;
    this.setMatTreeDataSource();
  }

  async toggleNode(data: any): Promise<void> {
    const key = this.nodeKey(data.node);
    if (this.loadingNodes.has(key)) { return; }
    if (this.treeControl.isExpanded(data)) {
      this.expandedKeys.delete(key);
      this.treeControl.collapse(data);
      return;
    }
    if (data.node.hasChildToWsRest) {
      await this.activateNode(data.node);
    } else {
      this.expandedKeys.add(key);
      this.treeControl.expand(data);
    }
  }

  async activateNode(node: any): Promise<void> {
    const key = this.nodeKey(node);
    if (this.loadingNodes.has(key)) { return; }
    this.childrenError = false;
    this.loadingNodes.add(key);
    try {
      await this.gotoSelectedMenuVoice(node);
      this.selectedKey = key;
      this.idSelectedNode = node.id;
    } catch {
      this.childrenError = true;
    } finally {
      this.loadingNodes.delete(key);
      this._cdr.markForCheck();
    }
  }

  /**
   * @constructor entities menu
   * @param {Router} _router
   * @param _I18nSrv
   * @param {ActivatedRoute} _route
   * @param {HttpEntityService} _httpEntitySrv
   * @param {ManageEntityMenuService} _manageEntityMenuSrv
   * @param {MatDialog} _dialog
   */
  constructor(private _router: Router,
              private _I18nSrv: I18nService,
              private _route: ActivatedRoute,
              private _httpEntitySrv: HttpEntityService,
              private _manageEntityMenuSrv: ManageEntityMenuService,
              private _dialog: MatDialog,
              private _cdr: ChangeDetectorRef
  ) {
    // hide button on desk
    this.screenWidth = window.innerWidth;

    // init var
    this.menu = [];
    this.idSelectedNode = '';
    this.subscriptionCollection = {} as ISubscriptionCollection;
    this.treeFlattener =
      new MatTreeFlattener(
        this._transformer,
        node => node.level,
        node => node.expandable,
        node => node.children,
      );
    this.iconListMenu = ENTITY_TYPE_VOICE_MENU_ICON;

    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();

    // get main menu from wsRest
    this.setMatTreeDataSource();
    this.getEntitiesMenu();

    //subscription for action to organization chart menu
    this.subscriptionCollection['getOrganizationChartMenu'] =
      this._manageEntityMenuSrv.getEntityMenu$()
        .subscribe({
          next: (response: any) => {
            this.executeActionMenu(response);
          }
        });
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnDestroy(): void {
    // effettuare .unsubscribe
    for (const key of Object.keys(this.subscriptionCollection)) {
      this.subscriptionCollection[key].unsubscribe();
    }
  }
  // Lifecycle hooks - Angular  (end)

  /**
   * verify if node has child
   */
  hasChild = (_: number, node: any) => node.expandable;

  /**
   * Tree flattener to convert a normal type of node to node with children & level information.
   * Transform nested nodes of type `T` to flattened nodes of type `F`.
   */
    // tslint:disable-next-line:variable-name
  private _transformer = (node: any, level: number) => {
    return {
      expandable: node.children?.length > 0 || node.hasChildToWsRest,
      level,
      node
    };
  }

  /**
   * Show button close ChartMenu
   */
  buttonCloseChartMenu(): boolean {
    this.screenWidth = window.innerWidth;
    return this.screenWidth < 767;
  }

  /**
   * Get Main menu
   */
  async getEntitiesMenu(): Promise<void> {
    this.loading = true;
    this.loadError = false;
    for (const data of this.treeControl.dataNodes || []) {
      if (this.treeControl.isExpanded(data)) { this.expandedKeys.add(this.nodeKey(data.node)); }
    }
    // get all entities
    try {
          const response = await firstValueFrom(
            this._httpEntitySrv.getAllEntities([DRAFT_ENTITY_STATUS, PUBLISH_ENTITY_STATUS]));

          this.menu = response.map((parent: any) => {
            parent.entityType = 'entity';
            parent.name = (this.language === DEFAULT_LANGUAGE ? parent.labelSingleIT : parent.labelSingleEN) + '(' + parent.entityName + ')';
            parent.iconColor = parent.systemEntity ? 'zs-text-color--orange' : 'zs-text-color--green';
            parent.icon = this.iconListMenu.find(voice => voice.entityType === ENTITY_TYPE_CHILDREN_TREE.entity)?.icon;
            let children = cloneDeep(FIRST_LEVEL_TREE_ENTITIES_MENU);
            if (parent.sinergiaDoc === true) {
              children = children.filter(child =>
                child.entityType !== ENTITY_TYPE_CHILDREN_TREE.contained
              );
            }
            parent.children = children.map(child => ({
              ...child,
              parentNode: parent.id,
              systemEntity: parent.systemEntity,
              icon: this.iconListMenu.find(voice => voice.entityType === child.entityType)?.icon
            }));

            return parent;
          });

          // Rehydrate open branches after a real form saves/version-updates a component.
          // The catalogue response deliberately omits entity components.
          for (const entity of this.menu) {
            const categories = (entity.children || []).filter(child => this.expandedKeys.has(this.nodeKey(child)));
            if (categories.length) {
              try {
                const detail = await firstValueFrom(this._httpEntitySrv.getEntity(entity.id));
                for (const category of categories) { await this.getEntityById(category, detail); }
              } catch {
                this.childrenError = true;
              }
            }
          }
          this.setMatTreeDataSource();
    } catch {
      this.loadError = true;
    } finally {
      this.loading = false;
      this._cdr.markForCheck();
    }
  }

  /**
   * Set data source for all voice of menu
   * @param {boolean} expanded - default false
   */
  setMatTreeDataSource(expanded = false): void {
    for (const data of this.treeControl.dataNodes || []) {
      if (this.treeControl.isExpanded(data)) { this.expandedKeys.add(this.nodeKey(data.node)); }
    }
    this.dataSource = new MatTreeFlatDataSource(this.treeControl, this.treeFlattener);
    this.dataSource.data = this.visibleEntities;

    for (const data of this.treeControl.dataNodes || []) {
      if (expanded || this.expandedKeys.has(this.nodeKey(data.node))) { this.treeControl.expand(data); }
    }
  }

  /**
   * Execute action of menu
   * @param {any} response - interface action , data
   */
  async executeActionMenu(response: any): Promise<any> {
    let entityNode;
    switch (response.action) {
      case 'refresh':
        // refresh organization chart menu by wsRest
        await this.getEntitiesMenu();
        break;

      case 'update':
        // update view of organization chart menu by property this.menu
        this.idSelectedNode = null;
        this.selectedKey = '';
        // set mat tree data source
        this.setMatTreeDataSource();
        break;

      case 'selected-node':
        // set selected node
        this.idSelectedNode = response.data;
        this.selectedKey = '';
        this._cdr.markForCheck();
        break;

      case 'load-children-tree':
        // refresh organization chart menu by wsRest
        await this.getEntitiesMenu();

        // get entity node
        // entityNode = this.menu
        //   .filter(elem => elem.id === this._zUrlSegmentSrv.getIdEntitySegmentPath(this._route))[0];

        if (!!entityNode) {
          // get child node -> property type
          let propertyNode = ''
          // let propertyNode = entityNode.children
          //   .filter(elem => elem.entityType === this._zUrlSegmentSrv.getPropertyNameSegmentPath(this._route))[0];
          // load children tree
          this.gotoSelectedMenuVoice(propertyNode);
        } else {
          // todo gestire, manca requisito, navigare a livello speriore
        }
        break;

      case 'navigate-to-node':
        // navigate to node
        this.navigateToNode(response.data);

        // set selected node e calculate manu per aprire i nodi
        break;
      case 'load-children-tree-if-node-is-expanded':
        // refresh data of children tree if node is expanded

        // get entity node
        // entityNode = this.menu
        //   .filter(elem => elem.jcrUUID === this._zUrlSegmentSrv.getIdEntitySegmentPath(this._route))[0];

        if (!!entityNode) {
          // get child node -> property type
          let propertyNode = '';
          // let propertyNode = entityNode.children
          //   .filter(elem => elem.entityType === this._zUrlSegmentSrv.getPropertyNameSegmentPath(this._route))[0];
          // get node from treeControl and check if is  expanded
          // const dataNode = this.treeControl.dataNodes
          //   .filter(elem =>
          //     elem.node.entityType === propertyNode.entityType && elem.node.parentNode === propertyNode.parentNode && !!propertyNode.hasChildToWsRest)[0];
          // if(!!this.treeControl.isExpanded(dataNode)) {
          //   // load children tree
          //   this.loadChildrenTree(propertyNode);
          // }
        } else {
          // todo gestire, manca requisito, navigare a livello speriore
        }
        break;
    }
  }

  /**
   * Set path for navigate by menu node path / get menu voice
   * @param {any} menuNode
   * @return Promise<void>
   */
  async gotoSelectedMenuVoice(menuNode: any): Promise<void> {
    let path = '';
    switch (menuNode.entityType) {
      case this.entityTypeChildrenTree.entity:
        path = ENTITY_MANAGE + '/' + ENTITY_FORM_PATH + '/' + menuNode.id
        this._router.navigate([path]);
        break;
      case this.entityTypeChildrenTree.property:
      case this.entityTypeChildrenTree.propertyStructured:
      case this.entityTypeChildrenTree.permission:
      case this.entityTypeChildrenTree.job:
      case this.entityTypeChildrenTree.action:
      case this.entityTypeChildrenTree.policy:
      case this.entityTypeChildrenTree.contained:
      case this.entityTypeChildrenTree.workflow:
      case this.entityTypeChildrenTree.layout:
        await this.getEntityById(menuNode);
        // rigenera il tree
        this.setMatTreeDataSource();

        // seleziona ed espandi il nodo
        this.calculateExpandNodeChildren(menuNode.id, menuNode.parentNode);

        // imposta il nodo selezionato (serve per evidenziare)
        this.idSelectedNode = menuNode.id;

        if (menuNode.entityType === this.entityTypeChildrenTree.propertyStructured) {
          this._router.navigate([menuNode.path]);
        }
        break;
      default:
        path = menuNode.path;
        this._router.navigate([path]);
    }
  }

  /**
   * Navigate to node page by path
   * @param {string} path
   */
  navigateToNode(path: string): void {
    this._router.navigate([path]);
  }

  /**
   * Ricorsive method to map icon and iconColor to entities menu
   * @param {any} response
   * @param {any} child
   * @param {string} iconType
   */
  mapIconToMenu(child: any, iconType: string): void {
    // set icon and iconColor
    child.children.map((elem: any) => {
      elem.icon = iconType;
      // elem.iconColor = this.colorIconListMenu.filter(color => color.state === elem.state)[0].color;
      elem.parentNode = child.parentNode;
    });

    // call the method if children is not void
    child.children.map((elem: any) => {
      if (!!elem.children && elem.children.length > 0) {
        this.mapIconToMenu(elem, iconType);
      }
    })
  }

  /**
   * Method for calculate expanded node
   * @param {string} id
   * @param {string} parentId
   */
  calculateExpandNodeChildren(id: string, parentId: string): void {
    // check index of parent
    let keyParent = this.treeControl.dataNodes.findIndex(object => {
      return object.node.id === parentId;
    });

    // check index of chidren tree
    let key = this.treeControl.dataNodes.findIndex(object => {
      return object.node.id === id && object.node.parentNode === parentId;
    });

    // exapand node
    if (keyParent < 0 || key < 0) { return; }
    this.treeControl.expand(this.treeControl.dataNodes[keyParent]);

    if (this.treeControl.dataNodes[key].node.entityType === this.entityTypeChildrenTree.propertyStructured) {
      let keyPropertyParent = this.treeControl.dataNodes.findIndex(object => {
        return object.node.parentNode === parentId && object.node.entityType === this.entityTypeChildrenTree.property;
      });
      if (keyPropertyParent >= 0) { this.treeControl.expand(this.treeControl.dataNodes[keyPropertyParent]); }
    }
    this.treeControl.expand(this.treeControl.dataNodes[key]);

    return;
  }

  /**
   * Action for the "+" button depending on the node type.
   * Navigates to the corresponding route without closing the side menu.
   * @param node - The selected tree node.
   */
  onAddChildClick(node: any): void {
    let path = node.path;

    if (node.entityType === this.entityTypeChildrenTree.property) {
      const dialogRef = this._dialog.open(WidgetSelectPropertyTypeComponent, Z_TYPE_PROPERTY_CONFIG);

      dialogRef.afterClosed().subscribe(result => {
        if (result) {
          path = path.replace('{type}', result).replace(':entityId', node.parentNode);
          if (path) {
            this._router.navigate([path]);
          }
        }
      });
    } else if (node.entityType === this.entityTypeChildrenTree.propertyStructured) {
      path = `entity-manage/${node.parentNode}/${node.id}/simple-property`
      this._router.navigate([path]);
    } else {
      path = path.replace(':entityId', node.parentNode);
      if (path) {
        this._router.navigate([path]);
      }
    }
  }

  /**
   * Get entity by id
   * @param menuNode
   * @private
   */
  private async getEntityById(menuNode: any, entity?: IEntity): Promise<void> {
    try {
      const response: IEntity = entity || await firstValueFrom(
        this._httpEntitySrv.getEntity(menuNode.parentNode)
      );
      switch (menuNode.entityType) {
        case this.entityTypeChildrenTree.action:
          menuNode.children = (response.actions || []).map(elem => {
            elem['path'] = !menuNode.systemEntity ? 'entity-manage/:entityId/action/:id' : 'entity-manage/:entityId/system-action/:id';
            elem['path'] = elem['path'].replace(':entityId', menuNode.parentNode).replace(':id', elem.id)
            return elem
          });
          break;
        case this.entityTypeChildrenTree.property:
          menuNode.children = [
             ...(response.properties || []).filter((elem: IProperty) => !elem.structuredId)
              .map(elem => ({
              ...elem,
              name: elem.propertyName,
              openLink: !!response.openPropertyName && response.openPropertyName === elem.propertyName,
              path: !menuNode.systemEntity && !elem.systemProperty ? `entity-manage/${menuNode.parentNode}/simple-property/${elem.id}` : `entity-manage/${menuNode.parentNode}/system-simple-property/${elem.id}`,
              entityType: this.entityTypeChildrenTree.propertySimple
            })),
             ...(response.structuredProperties || []).map(elem => ({
              ...elem,
              systemEntity: menuNode.systemEntity,
              path: !menuNode.systemEntity ? `entity-manage/${menuNode.parentNode}/structured-property/${elem.id}` : `entity-manage/${menuNode.parentNode}/system-structured-property/${elem.id}`,
               children: (elem.properties || []).map(e => ({
                ...e,
                name: e.propertyName,
                path: !menuNode.systemEntity ? `entity-manage/${menuNode.parentNode}/simple-property/${e.id}` : `entity-manage/${menuNode.parentNode}/system-simple-property/${e.id}`,
                entityType: this.entityTypeChildrenTree.propertySimple,
                parentNode: menuNode.parentNode
              })),
              entityType: this.entityTypeChildrenTree.propertyStructured,
              parentNode: menuNode.parentNode,
              hasChildToWsRest: true
            }))
          ];
          break;

        case this.entityTypeChildrenTree.contained:
          menuNode.children = (response.contents || []).map((elem: any) => {
            elem.name = this.language === DEFAULT_LANGUAGE ? elem.labelIT : elem.labelEN;
            elem.path = !menuNode.systemEntity ? 'entity-manage/:entityId/content/:id' : 'entity-manage/:entityId/system-content/:id';
            elem.path = elem.path.replace(':entityId', menuNode.parentNode).replace(':id', elem.id);
            return elem;
          });
          break;

        case this.entityTypeChildrenTree.permission:
          menuNode.children = (response.permissions || []).map((elem: any) => {
            elem.path = !menuNode.systemEntity ? 'entity-manage/:entityId/permission/:id': 'entity-manage/:entityId/system-permission/:id';
            elem.path = elem.path.replace(':entityId', menuNode.parentNode).replace(':id', elem.id);
            return elem;
          });
          break;
        case this.entityTypeChildrenTree.job:
          menuNode.children = (response.jobs || []).map((elem: any) => {
            elem.name = elem.jobName;
            elem.path = 'entity-manage/:entityId/job/:id';
            elem.path = !menuNode.systemEntity ? 'entity-manage/:entityId/job/:id' : 'entity-manage/:entityId/system-job/:id';

            elem.path = elem.path.replace(':entityId', menuNode.parentNode).replace(':id', elem.id)
            return elem
          });
          break;
        case this.entityTypeChildrenTree.policy:
          menuNode.children = (response.policies || []).map((elem: any) => {
            elem.path = !menuNode.systemEntity ? 'entity-manage/:entityId/policy/:id' : 'entity-manage/:entityId/system-policy/:id';
            elem.path = elem.path.replace(':entityId', menuNode.parentNode).replace(':id', elem.id);
            return elem;
          });
          break;
        case this.entityTypeChildrenTree.workflow:
          menuNode.children = (response.workflows || []).map(elem => {
            elem['path'] = !menuNode.systemEntity ? 'entity-manage/:entityId/workflow/:id' : 'entity-manage/:entityId/system-workflow/:id';
            elem['path'] = elem['path'].replace(':entityId', menuNode.parentNode).replace(':id', elem.id);
            return elem
          });
          break;
        case this.entityTypeChildrenTree.layout:
          menuNode.children = (response.layouts || []).map(elem => {
            elem['path'] = !menuNode.systemEntity ? 'entity-manage/:entityId/layout/:id' : 'entity-manage/:entityId/system-layout/:id';
            elem['path'] = elem['path'].replace(':entityId', menuNode.parentNode).replace(':id', elem.id);
            return elem
          });
          break;
      }
      for (const child of menuNode.children || []) {
        child.parentNode = menuNode.parentNode;
        child.entityType = child.entityType || 'leaf';
      }
    } catch (error) {
      throw error;
    }
  }
}
