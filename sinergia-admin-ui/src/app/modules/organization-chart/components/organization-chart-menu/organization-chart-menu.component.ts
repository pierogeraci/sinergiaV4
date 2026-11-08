import {Component, EventEmitter, Input, OnDestroy, OnInit, Output} from '@angular/core';
import {FlatTreeControl} from '@angular/cdk/tree';
import {Router} from '@angular/router';
import {MatTreeFlatDataSource, MatTreeFlattener} from '@angular/material/tree';

// interfaces
import {ISubscriptionCollection} from '../../../shared/models/general-interface';
import {IGroup, IProfile} from '../../models/interfaces';

// services
import {HttpGroupService} from '../../services/http-group.service';
import {ManageOrganizationChartMenuService} from '../../services/manage-organization-chart-menu.service';
import {HttpProfileService} from '../../services/http-profile.service';

// settings
import {
  DEFAULT_BASE_ID_ROLE_ORGANIZATION_CHART_MENU,
  ORGANIZATION_CHART_TYPE_CHILDREN_TREE,
  ORGANIZATION_CHART_TYPE_VOICE_MENU_ICON,
  ROLE_CHILDREN_ORGANIZATION_CHART_MENU
} from '../../models/settings';

@Component({
  selector: 'app-organization-chart-menu',
  standalone: false,
  templateUrl: './organization-chart-menu.component.html',
  styleUrl: './organization-chart-menu.component.scss'
})
export class OrganizationChartMenuComponent implements OnInit, OnDestroy {
  // emitted event to execute action value permitted
  @Output() setMenu: EventEmitter<any> = new EventEmitter<any>();
  // Open/Close sidenav
  @Input() opened: boolean;

  treeControl = new FlatTreeControl<any>(node => node.level, node => node.expandable);
  treeFlattener: any;

  // store all subscriptions to make .unsubscribe (subscriptionCollection.indexName.unsubscribe)
  subscriptionCollection: ISubscriptionCollection;
  // data of tree
  dataSource: any;
  // Organization chart menu
  menu: any[]; // todo definire interfaccia
  // current language
  language: string;
  // delete action
  deleteAction = {
    key: 'delete',
    labelMultilingual: {it: 'Elimina', en: 'Delete'}
  };
  // id selected node
  idSelectedNode: string;
  // Screen with
  screenWidth: number;
  // icon list for entities menu
  iconListMenu: any[];
  // default base id for role standard node
  baseIdRole = DEFAULT_BASE_ID_ROLE_ORGANIZATION_CHART_MENU;

  /**
   * @constructor organization chart menu
   * @param {Router} _router
   * @param {HttpGroupService} _httpGroupSrv
   * @param {HttpProfileService} _httpProfileSrv
   * @param {ManageOrganizationChartMenuService} _manageOrganizationChartMenuSrv
   */
  constructor(private _router: Router,
              private _httpGroupSrv: HttpGroupService,
              private _httpProfileSrv: HttpProfileService,
              private _manageOrganizationChartMenuSrv: ManageOrganizationChartMenuService) {

    // hide button on desk
    this.screenWidth = window.innerWidth;

    this.opened = !this.opened;

    // init var
    this.menu = [];
    this.idSelectedNode = '';
    this.subscriptionCollection = {} as ISubscriptionCollection;

    this.iconListMenu = ORGANIZATION_CHART_TYPE_VOICE_MENU_ICON;

    this.treeFlattener =
      new MatTreeFlattener(
        this._transformer,
        node => node.level,
        node => node.expandable,
        node => node.children,
      );

    // get menu from wsRest
    this.getOrganizationChartMenu();

    // subscription for action to organization chart menu
    this.subscriptionCollection.getOrganizationChartMenu =
      this._manageOrganizationChartMenuSrv.getOrganizationChartMenu$()
        .subscribe({
          next: (response: any) => {
            this.executeAction(null, response);
          }
        });
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
  }

  ngOnDestroy(): void {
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
   * Resolve the active tree item from the route, including direct links and history navigation.
   */
  isSelected(node: any): boolean {
    const segments = this._router.parseUrl(this._router.url).root.children['primary']?.segments;
    return !!node?.id && !!segments?.length && segments[segments.length - 1].path === node.id;
  }

  /**
   * Tree flattener to convert a normal type of node to node with children & level information.
   * Transform nested nodes of type `T` to flattened nodes of type `F`.
   */
    // tslint:disable-next-line:variable-name
  private _transformer = (node: any, level: number) => {
    const isGroupExpandable =
      node.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group;
    const isRoleExpandable =
      node.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role
    return {
      expandable: isGroupExpandable || isRoleExpandable,
      level,
      node
    };
  }

  /**
   * Set data source for all voice of menu
   * @param {boolean} expanded - default false
   */
  setMatTreeDataSource(expanded = false): void {
    this.dataSource = new MatTreeFlatDataSource(this.treeControl, this.treeFlattener);
    this.dataSource.data = this.menu;

    if (!expanded) {
      this.treeControl.collapseAll();
    } else {
      this.treeControl.expandAll();
    }
  }

  /**
   * Get organization chart menu
   */
  getOrganizationChartMenu(): void {
    // get all groups
    this._httpGroupSrv.getRootGroups().subscribe({
      next: (response: any) => {
        response.forEach(group => {
          group.type = ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group;
          group.children = [];
        });

        this.setAttibuteVoice(response);
        this.menu = response;
        this.setMatTreeDataSource();
      },
      error: (error: any) => {
        // visualizzazione errore gestito nel service
      }
    });
  }

  /**
   * Show button close ChartMenu
   */
  buttonCloseChartMenu(): boolean {
    this.screenWidth = window.innerWidth;
    return this.screenWidth < 767;
  }

  /**
   * Navigate by menu node path
   * @param {any} menuNode
   */
  gotoSelectedMenuVoice(menuNode: any): void {
    if (!menuNode.id) return;
    switch (menuNode.type) {
      case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group:
        this._router.navigate(['organization-chart/group/' + menuNode.id]);
        break;
      case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role:
        this._router.navigate(['organization-chart/' + menuNode.parentId + '/role/' + menuNode.id]);
        break;
      case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.profile:
        this._router.navigate(['organization-chart', menuNode.groupId, menuNode.roleId, 'profile', menuNode.id]);
        break;
    }
  }

  /**
   * Execute action
   * @param {any} node
   * @param {string} action
   */
  executeAction(node: any, action: any) {
    switch (action.type) {
      case 'create-group':
        this._router.navigate(['organization-chart/group']);
        break;
      case 'refresh':
        this.getOrganizationChartMenu();
        break;
    }
  }

  /**
   * Set attribute voice
   * @param {any[]} fullList
   */
  setAttibuteVoice(fullList: any[] = []): void {
    for (const voice of fullList) {
      voice.actions = {} as any;

      // Set group voice
      switch (voice.type) {
        case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group:
          // set icon
          voice.icon = this.iconListMenu.filter(voice => voice.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group)[0].icon;
          break;
        // set role voice
        case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role:
          // set icon
          voice.icon = this.iconListMenu.filter(voice => voice.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role)[0].icon;
          // set actions
          break;

        case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.profile:
          // set icon
          voice.icon = this.iconListMenu.filter(voice => voice.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.profile)[0].icon;
          break;
      }
      if (!!voice?.children && voice?.children?.length !== 0) {
        this.setAttibuteVoice(voice.children);
      }
    }
  }

  /**
   * Create new group
   */
  createNewGroup(): void {
    const action = {
      type: 'create-group'
    }
    this.executeAction(null, action);
  }

  /**
   * Expand Node
   * @param {any} data
   */
  onExpandClick(data: any): void {
    if (!!this.treeControl.isExpanded(data)) {
      switch (data.node.type) {
        case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group:
          this.getGroupById(data.node);
          break;

        case ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role:
          if (data.node.id.includes(this.baseIdRole)) this.getGroupById(data.node);
          else {
            this._httpProfileSrv.getProfilesByRole(data.node.id).subscribe({
              next: (profiles: IProfile[]) => {
                data.node.children = [];
                data.node.children = profiles.map((profile: IProfile) => {
                  profile['type'] = ORGANIZATION_CHART_TYPE_CHILDREN_TREE.profile;
                  profile['groupId'] = data.node.parentId;
                  return profile;
                });
                this.setAttibuteVoice(data.node.children);

                this.setMatTreeDataSource();
                // expand node
                this.calculateExpandNode(this.menu, data.node.id, null);
              },
              error: () => {
              }
            });
          }
          break;
      }

    }
  }

  /**
   * get Group by id
   * @param {any } node
   */
  getGroupById(node: any): void {
    // get id group
    const id = node.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group ? node.id : node.parentId;
    this._httpGroupSrv.getGroup(id).subscribe({
      next: (group: IGroup) => {
        this.processChildrenGroups(group, node);
        this.setAttibuteVoice(node.children);

        this.setMatTreeDataSource();
        // expand node
        this.calculateExpandNode(this.menu, node.id, null);
      },
      error: () => {
      }
    });
  }

  /**
   * Method for calculate expanded node
   * @param {string} data
   * @param {string} targetId
   * @param {boolean} parentExpanded
   */
  calculateExpandNode(data: any[] = [], targetId: string, parentExpanded = false): boolean {
    for (const node of data) {
      const key = this.treeControl.dataNodes.findIndex(obj => obj.node.id === node.id);

      if (node.id === targetId) {
        parentExpanded = true;
        if (key >= 0) {
          this.treeControl.expand(this.treeControl.dataNodes[key]);
        }
        return true;
      }

      // Se ha figli, eseguo ricorsione
      if (node.children && node.children.length > 0) {
        const found = this.calculateExpandNode(node.children, targetId, parentExpanded);
        if (found) {
          if (key >= 0) {
            this.treeControl.expand(this.treeControl.dataNodes[key]);
          }
          return true;
        }
      }
    }

    return false;
  }

  /**
   * Recursively injects role node and sets type/icon to each child group.
   * @params {any} group
   * @params {any} node - type of node
   */
  processChildrenGroups(group: any, node: any): void {
    node.children = [];

    if (node.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group) {
      if (group.childrenGroups && group.childrenGroups.length > 0) {
        for (const child of group.childrenGroups) {
          child.type = ORGANIZATION_CHART_TYPE_CHILDREN_TREE.group;
          node.children.push(child);
        }
      }

      // Wrapper node to create new role
      const createRoleNode = { // node role default
        ...ROLE_CHILDREN_ORGANIZATION_CHART_MENU,
        parentId: group.id,
        id: this.baseIdRole + group.id,
        children: []
      };
      node.children.push(createRoleNode);
    }

    if (node.type === ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role && node.id.includes(this.baseIdRole)) {
      if (group.childrenRoles && group.childrenRoles.length > 0) {
        for (const role of group.childrenRoles) {
          role.type = ORGANIZATION_CHART_TYPE_CHILDREN_TREE.role;
          role.parentId = group.id;
          node.children.push(role);
        }
      }
    }
  }

  /**
   * Create new Role
   * @param node
   */
  onCreateNewRole(node: any): void {
    if (node?.type === 'role') {
      this._router.navigate(['organization-chart/' + node.parentId + '/role']);
    }
  }

  /**
   * Create new profile
   * @param node
   */
  onCreateNewProfile(node: any): void {
    console.log('Creating profile for node:', node);
    if (node?.type === 'role') {
      this._router.navigate(['organization-chart', node.parentId, node.id, 'profile']);
    }
  }


}
