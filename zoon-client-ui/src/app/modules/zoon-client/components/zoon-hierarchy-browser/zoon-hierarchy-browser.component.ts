import {Component, OnInit} from '@angular/core';
import {NestedTreeControl} from '@angular/cdk/tree';
import {MatTreeNestedDataSource} from '@angular/material/tree';
import {Router} from '@angular/router';

// services
import {ZoonClientHttpService} from '../../services';
import {ZoonStoreService} from '../../../../services/zoon-store.service';
import {ZoonUtilitiesService} from '../../../zoon-common/services/zoon-utilities.service';

// models
import {IHierarchyNode} from '../../../../models';

// const
import {ITEM_PATH} from '../../../../config/config';

/**
 * Entity type creatable as direct child of a folder (or, at the root, as a top-level entry of
 * the browsed entity itself), as returned by the creationOptions endpoint / derived from the
 * root entity config.
 */
export interface ICreationOption {
  entityName: string;
  labelIT: string;
  labelEN: string;
  zoonFolder: boolean;
}

/**
 * Client-side extension of IHierarchyNode used by the folder tree: it caches loaded children
 * and load status so the mat-tree can lazy-load a node's children only once, on first expand.
 */
interface IHierarchyTreeNode extends IHierarchyNode {
  children?: IHierarchyTreeNode[];
  loaded?: boolean;
  loading?: boolean;
}

type LeafScope = 'direct' | 'recursive';

/**
 * Hierarchical folder-browser view for a folder entity (zoonFolder = true):
 * - left pane: folder tree (lazy-loaded)
 * - center pane: leaf items of the selected folder (direct children or all descendants)
 * - right pane: filter panel (Material sidenav), closed by default
 */
@Component({
  selector: 'app-zoon-hierarchy-browser',
  templateUrl: './zoon-hierarchy-browser.component.html',
  styleUrls: ['./zoon-hierarchy-browser.component.scss']
})
export class ZoonHierarchyBrowserComponent implements OnInit {

  entityName: string;

  // tree (left pane)
  treeControl = new NestedTreeControl<IHierarchyTreeNode>(node => node.children);
  treeDataSource = new MatTreeNestedDataSource<IHierarchyTreeNode>();
  treeLoading = false;

  // selection: null means "root" (no folder selected, browsing the entity's top level)
  selectedNode: IHierarchyTreeNode | null = null;

  // center pane (leaf list)
  leafScope: LeafScope = 'direct';
  leafItems: IHierarchyNode[] = [];
  leafItemsFiltered: IHierarchyNode[] = [];
  leafColumns = ['title', 'entityName'];
  leafLoading = false;

  // right pane (filters)
  filterTitle = '';

  // creation (permission-driven, resolved server-side)
  rootCreationOptions: ICreationOption[] = [];
  nodeCreationOptions: ICreationOption[] = [];
  creationOptionsLoading = false;

  constructor(private _zClientHttpSrv: ZoonClientHttpService,
              private _zStoreSrv: ZoonStoreService,
              private _zUtilitiesSrv: ZoonUtilitiesService,
              private _router: Router) {
  }

  hasChild = (_: number, node: IHierarchyTreeNode) => node.zoonFolder;

  ngOnInit(): void {
    this.entityName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;
    this.loadRoots();
    this.loadRootCreationOptions();
  }

  /**
   * Root-level creation reuses the same permission flag already used elsewhere in the app
   * (entityConfig.creatable) for the browsed entity itself: no parent is involved, so the
   * dedicated hierarchy creationOptions endpoint (which needs a parent item) does not apply here.
   */
  loadRootCreationOptions(): void {
    const entityConfig = this._zStoreSrv.getEntityConfig(this.entityName);
    this.rootCreationOptions = (entityConfig && entityConfig.creatable === '1')
      ? [{
        entityName: this.entityName,
        labelIT: entityConfig.labelMultilingual?.it,
        labelEN: entityConfig.labelMultilingual?.en,
        zoonFolder: true
      }]
      : [];
  }

  /**
   * Load the entity types the current user can create as direct children of a folder node,
   * resolved server-side (fail-closed: any resolution failure yields an empty list).
   * @param {IHierarchyTreeNode} node
   */
  loadNodeCreationOptions(node: IHierarchyTreeNode): void {
    this.creationOptionsLoading = true;
    this._zClientHttpSrv.getHierarchyCreationOptions(node.id)
      .subscribe({
        next: (response: ICreationOption[]) => {
          this.nodeCreationOptions = response || [];
        },
        error: () => {
          this.nodeCreationOptions = [];
          this._zUtilitiesSrv.viewSnackBar('error', null);
        },
        complete: () => {
          this.creationOptionsLoading = false;
        }
      });
  }

  /**
   * Start the creation flow for an entity type, either at the root (no parent) or as a child of
   * the given parent item, then navigate to the item detail view in creation mode.
   * @param {ICreationOption} option
   * @param {string} parentId - null when creating at the root
   */
  createNew(option: ICreationOption, parentId: string | null): void {
    this._zStoreSrv.setItemState('entityName', option.entityName);
    this._zStoreSrv.setItemStateParentItem('zoonParentId', parentId || undefined);
    this._router.navigate([ITEM_PATH, 'create_new'], {queryParams: {entityName: option.entityName}});
  }

  /**
   * Load the top-level folders/leaves of the entity into the tree and the center pane
   */
  loadRoots(): void {
    this.treeLoading = true;
    this._zClientHttpSrv.getHierarchyRoots(this.entityName)
      .subscribe({
        next: (response: IHierarchyTreeNode[]) => {
          this.treeDataSource.data = (response || []).filter(node => node.zoonFolder);
          this.selectedNode = null;
          this.loadLeafList();
        },
        error: () => {
          this._zUtilitiesSrv.viewSnackBar('error', null);
        },
        complete: () => {
          this.treeLoading = false;
        }
      });
  }

  /**
   * Lazy-load the children of a folder node the first time it is expanded
   * @param {IHierarchyTreeNode} node
   */
  onNodeToggle(node: IHierarchyTreeNode): void {
    if (!this.treeControl.isExpanded(node) || node.loaded || node.loading) {
      return;
    }

    node.loading = true;
    this._zClientHttpSrv.getHierarchyChildren(node.id)
      .subscribe({
        next: (response: IHierarchyTreeNode[]) => {
          node.children = (response || []).filter(child => child.zoonFolder);
          node.loaded = true;
          // refresh the data source to let mat-tree pick up the new children
          const data = this.treeDataSource.data;
          this.treeDataSource.data = null;
          this.treeDataSource.data = data;
        },
        error: () => {
          this._zUtilitiesSrv.viewSnackBar('error', null);
        },
        complete: () => {
          node.loading = false;
        }
      });
  }

  /**
   * Select a folder node (or null for the entity root) and refresh the leaf list
   * @param {IHierarchyTreeNode} node
   */
  selectNode(node: IHierarchyTreeNode | null): void {
    this.selectedNode = node;
    this.loadLeafList();
  }

  /**
   * Switch between direct children leaves and all descendant leaves, then refresh the list
   * @param {LeafScope} scope
   */
  setLeafScope(scope: LeafScope): void {
    if (this.leafScope === scope) {
      return;
    }
    this.leafScope = scope;
    this.loadLeafList();
  }

  /**
   * Load the leaf items (non-folder items) shown in the center pane, according to the
   * selected folder and the direct/recursive scope
   */
  loadLeafList(): void {
    this.leafLoading = true;

    if (this.selectedNode) {
      const request$ = this.leafScope === 'direct'
        ? this._zClientHttpSrv.getHierarchyChildren(this.selectedNode.id)
        : this._zClientHttpSrv.getHierarchySubtree(this.selectedNode.id);

      request$.subscribe({
        next: (response: IHierarchyNode[]) => {
          this.leafItems = (response || []).filter(node => !node.zoonFolder);
          this.applyFilter();
        },
        error: () => {
          this._zUtilitiesSrv.viewSnackBar('error', null);
        },
        complete: () => {
          this.leafLoading = false;
        }
      });
      return;
    }

    // no folder selected: browse the entity's top level
    this._zClientHttpSrv.getHierarchyRoots(this.entityName)
      .subscribe({
        next: (roots: IHierarchyTreeNode[]) => {
          const rootLeaves = (roots || []).filter(node => !node.zoonFolder);

          if (this.leafScope === 'direct') {
            this.leafItems = rootLeaves;
            this.applyFilter();
            this.leafLoading = false;
            return;
          }

          // recursive: aggregate root leaves with every leaf found in each root folder's subtree
          const rootFolders = (roots || []).filter(node => node.zoonFolder);
          if (rootFolders.length === 0) {
            this.leafItems = rootLeaves;
            this.applyFilter();
            this.leafLoading = false;
            return;
          }

          let pending = rootFolders.length;
          const aggregated = [...rootLeaves];
          rootFolders.forEach(folder => {
            this._zClientHttpSrv.getHierarchySubtree(folder.id)
              .subscribe({
                next: (subtree: IHierarchyNode[]) => {
                  aggregated.push(...(subtree || []).filter(node => !node.zoonFolder));
                },
                error: () => {
                  this._zUtilitiesSrv.viewSnackBar('error', null);
                },
                complete: () => {
                  pending--;
                  if (pending === 0) {
                    this.leafItems = aggregated;
                    this.applyFilter();
                    this.leafLoading = false;
                  }
                }
              });
          });
        },
        error: () => {
          this._zUtilitiesSrv.viewSnackBar('error', null);
          this.leafLoading = false;
        }
      });
  }

  /**
   * Apply the title filter (right pane) to the loaded leaf items
   */
  applyFilter(): void {
    const title = (this.filterTitle || '').trim().toLowerCase();
    this.leafItemsFiltered = !title
      ? this.leafItems
      : this.leafItems.filter(item => (item.title || '').toLowerCase().includes(title));
  }

  /**
   * Open the selected leaf item in the item detail view
   * @param {IHierarchyNode} item
   */
  openItem(item: IHierarchyNode): void {
    this._router.navigate([ITEM_PATH, item.id], {queryParams: {entityName: item.entityName}});
  }
}
