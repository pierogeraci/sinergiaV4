import {Component, EventEmitter, Input, OnChanges, OnDestroy, OnInit, Output, SimpleChanges} from '@angular/core';
import {NestedTreeControl} from '@angular/cdk/tree';
import {MatTreeNestedDataSource} from '@angular/material/tree';
import {BehaviorSubject, Subject} from 'rxjs';
import {filter, finalize, take, takeUntil} from 'rxjs/operators';

// services
import {SinergiaClientHttpService} from '../../../../services';
import {SinergiaStoreService} from '../../../../../../services/sinergia-store.service';
import {SinergiaLocaleService} from '../../../../../../services/sinergia-locale.service';
import {SinergiaUtilitiesService} from '../../../../../sinergia-common/services/sinergia-utilities.service';

// models
import {IEntity, IEntityData, IHierarchyNode} from '../../../../../../models';

// const

/**
 * Entity type creatable inside a folder (or, at the root, as a top-level entry of the browsed
 * entity itself), as returned by the creationOptions endpoint / derived from the entity config.
 */
export interface ICreationOption {
  entityName: string;
  labelIT: string;
  labelEN: string;
  sinergiaFolder: boolean;
}

/**
 * Entity type actually present among the direct children of a folder, with a count. Used only
 * by the folder-tree list's filter panel to know which columns/fields to propose, since the
 * folder entity's own configuration may not reflect what is really contained.
 */
export interface IFolderContentType {
  entityName: string;
  labelIT: string;
  labelEN: string;
  count: number;
  // Configuration of the entity, resolved by the list component and carried here on purpose:
  // it must NOT be published in the shared entity store, or the global search filter panel
  // (which builds its own field list from that store) would change just because a folder
  // was visited.
  entityConfig?: IEntityData;
}

export interface IFolderCreateRequest {
  entityName: string;
  parentId: string | null;
}

/**
 * Client-side extension of IHierarchyNode used by the tree: children and load flags let the
 * mat-tree lazy-load a node's children only once, on first expand. Creation options are kept
 * per node (not in a single shared field) so that opening the "+" menu of one node never shows
 * the options resolved for another one.
 */
interface IFolderTreeNode extends IHierarchyNode {
  children?: IFolderTreeNode[];
  children$?: BehaviorSubject<IFolderTreeNode[]>;
  loaded?: boolean;
  loading?: boolean;
  loadError?: boolean;
  creationOptions?: ICreationOption[];
  creationOptionsLoading?: boolean;
}

/**
 * Folder tree shown in the left slide-out panel of the entity list page, for entities marked
 * as folders (sinergiaFolder). It only lists folder nodes: the leaf items of the selected folder
 * are shown by the list itself, which is the standard entity table.
 */
@Component({
  selector: 'sinergia-folder-tree',
  templateUrl: './sinergia-folder-tree.component.html'
})
export class SinergiaFolderTreeComponent implements OnInit, OnChanges, OnDestroy {

  /** Entity browsed by the list page: defines the root level of the tree */
  @Input() entityName: string;
  @Input() entityConfig: IEntityData;
  @Input() selectedFolderId: string | null = null;

  /** Folder selected by the user; null means "no folder selected" (the whole entity list) */
  @Output() folderSelected = new EventEmitter<IHierarchyNode | null>();

  /** Request to close the panel (same contract as the filters panel) */
  @Output() closeFolderSidenav = new EventEmitter<boolean>();

  /** Let the list page start the normal new-item flow, including its navigation state. */
  @Output() createRequested = new EventEmitter<IFolderCreateRequest>();

  // current language, for the creation-option labels
  language: string;

  // CDK reads getChildren when the nested node is created. An array assigned
  // later by the HTTP response does not notify its outlet; an observable does.
  treeControl = new NestedTreeControl<IFolderTreeNode>(node => this.childrenOf(node));
  private childrenOf(node: IFolderTreeNode): BehaviorSubject<IFolderTreeNode[]> {
    if (!node.children$) {
      node.children$ = new BehaviorSubject<IFolderTreeNode[]>(node.children || []);
    }
    return node.children$;
  }
  treeDataSource = new MatTreeNestedDataSource<IFolderTreeNode>();
  treeLoading = false;
  rootsLoadError = false;

  // null = root level selected (the list shows every item of the entity)
  selectedNode: IFolderTreeNode | null = null;

  // creation at root level (no parent involved)
  rootCreationOptions: ICreationOption[] = [];

  // closes every pending hierarchy request when the panel is destroyed
  private destroy$ = new Subject<void>();

  constructor(private _zClientHttpSrv: SinergiaClientHttpService,
              private _zStoreSrv: SinergiaStoreService,
              private _zLocaleSrv: SinergiaLocaleService,
               private _zUtilitiesSrv: SinergiaUtilitiesService) {
  }

  hasChild = (_: number, node: IFolderTreeNode) => node.sinergiaFolder;

  ngOnInit(): void {
    this.language = this._zLocaleSrv.getCurrentLanguage();

    if (!this.entityName) {
      this.entityName = this._zStoreSrv.getCurrentStateProperty('entityName') as string;
    }

    this.loadRoots();
    this.loadRootCreationOptions();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (this.entityName) {
      this.loadRootCreationOptions();
    }
    if (changes.selectedFolderId) {
      if (!this.selectedFolderId) {
        this.selectedNode = null;
      } else if (this.selectedNode?.id !== this.selectedFolderId && this.treeDataSource.data.length) {
        this.restoreSelectedFolder();
      }
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  /**
   * Label of a creation option in the current language, with the entity name as last resort
   * @param {ICreationOption} option
   * @returns {string}
   */
  optionLabel(option: ICreationOption): string {
    const label = this.language === 'en' ? option.labelEN : option.labelIT;
    return label || option.labelIT || option.labelEN || option.entityName;
  }

  /** The catalog label is plural; the full entity configuration carries the singular label. */
  rootLabel(): string {
    const entities = this._zStoreSrv.getClientInitConfig('entities') as IEntity[];
    const labels = entities?.find(entity => entity.key === this.entityName)?.labelMultilingual;
    const language = this.language || this._zLocaleSrv.getCurrentLanguage();
    return (language === 'en' ? labels?.en : labels?.it)
      || labels?.it || labels?.en || this.entityName || '';
  }

  /**
   * Root-level creation reuses the permission flag already used by the list page
   * (entityConfig.creatable) for the browsed entity itself: no parent is involved, so the
   * creationOptions endpoint - which resolves what fits inside a given folder - does not apply.
   */
  loadRootCreationOptions(): void {
    const entityConfig = this.entityConfig;
    this.rootCreationOptions = (!!entityConfig && entityConfig.creatable === '1')
      ? [{
        entityName: this.entityName,
        labelIT: entityConfig.labelMultilingual ? entityConfig.labelMultilingual.it : null,
        labelEN: entityConfig.labelMultilingual ? entityConfig.labelMultilingual.en : null,
        sinergiaFolder: true
      }]
      : [];
  }

  /**
   * Load the entity types the current user can create inside a folder, resolved server-side.
   * Fail-closed: any resolution failure leaves the node with no creation option.
   * @param {IFolderTreeNode} node
   */
  loadNodeCreationOptions(node: IFolderTreeNode): void {
    node.creationOptionsLoading = true;
    this._zClientHttpSrv.getHierarchyCreationOptions(node.id)
      .pipe(
        takeUntil(this.destroy$),
        // finalize and not complete: on error RxJS never calls complete, and the node would
        // stay stuck on "loading" with no way to retry
        finalize(() => node.creationOptionsLoading = false)
      )
      .subscribe({
        next: (response: ICreationOption[]) => {
          node.creationOptions = response || [];
        },
        error: () => {
          node.creationOptions = [];
          this._zUtilitiesSrv.viewSnackBar('error', null);
        }
      });
  }

  /**
   * Start the creation of a new folder/item, at the root or inside the given folder, and open
   * the item editor. The parent travels as sinergiaParentId: the ancestor chain is always computed
   * server-side from the parent, never sent by the client.
   * @param {ICreationOption} option
   * @param {string} parentId - null when creating at the root
   */
  createNew(option: ICreationOption, parentId: string | null): void {
    this.createRequested.emit({entityName: option.entityName, parentId});
  }

  /**
   * Load the top-level folders of the browsed entity
   */
  loadRoots(): void {
    this.rootsLoadError = false;
    this.treeLoading = true;
    this._zClientHttpSrv.getHierarchyRoots(this.entityName)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => this.treeLoading = false)
      )
      .subscribe({
        next: (response: IFolderTreeNode[]) => {
          this.treeDataSource.data = (response || []).filter(node => node.sinergiaFolder);
          this.restoreSelectedFolder();
        },
        error: () => {
          this.treeDataSource.data = [];
          this.rootsLoadError = true;
          this._zUtilitiesSrv.viewSnackBar('error', null);
        }
      });
  }

  /** Expand the saved path so that a return from an item highlights its containing folder. */
  private restoreSelectedFolder(): void {
    const folderId = this.selectedFolderId;
    if (!folderId || this.selectedNode?.id === folderId || !this.treeDataSource.data.length) {
      return;
    }
    this._zClientHttpSrv.getHierarchyBreadcrumb(folderId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (path: {id: string}[]) => {
          if (this.selectedFolderId === folderId && Array.isArray(path) && path.length) {
            this.selectFolderPath(path, 0, this.treeDataSource.data, folderId);
          }
        },
        error: () => this._zUtilitiesSrv.viewSnackBar('error', null)
      });
  }

  private selectFolderPath(path: {id: string}[], index: number, nodes: IFolderTreeNode[], folderId: string): void {
    if (this.selectedFolderId !== folderId) {
      return;
    }
    const node = nodes.find(candidate => candidate.id === path[index].id);
    if (!node) {
      return;
    }
    if (index === path.length - 1) {
      this.selectedNode = node;
      return;
    }
    this.treeControl.expand(node);
    if (node.loaded) {
      this.selectFolderPath(path, index + 1, node.children || [], folderId);
    } else {
      this.childrenOf(node)
        .pipe(filter(() => node.loaded), take(1), takeUntil(this.destroy$))
        .subscribe(children => this.selectFolderPath(path, index + 1, children, folderId));
      this.onNodeToggle(node);
    }
  }

  /**
   * Lazy-load the sub-folders of a folder the first time it is expanded
   * @param {IFolderTreeNode} node
   */
  onNodeToggle(node: IFolderTreeNode): void {
    if (!this.treeControl.isExpanded(node) || node.loaded || node.loading) {
      return;
    }

    node.loadError = false;
    node.loading = true;
    this._zClientHttpSrv.getHierarchyChildren(node.id)
      .pipe(
        takeUntil(this.destroy$),
        finalize(() => node.loading = false)
      )
      .subscribe({
        next: (response: IFolderTreeNode[]) => {
          node.children = (response || []).filter(child => child.sinergiaFolder);
          node.loaded = true;
          this.childrenOf(node).next(node.children);
        },
        error: () => {
          node.loadError = true;
          this._zUtilitiesSrv.viewSnackBar('error', null);
        },
        complete: () => {
          node.loading = false;
        }
      });
  }

  /**
   * Select a folder (or the root) and let the list page reload accordingly
   * @param {IFolderTreeNode} node - null for the root level
   */
  selectNode(node: IFolderTreeNode | null): void {
    this.selectedNode = node;
    this.folderSelected.emit(node);
  }

  /**
   * Selecting an expandable folder also opens it so its child folders are visible.
   * The dedicated chevron remains responsible for collapsing an open branch.
   */
  selectAndExpandNode(node: IFolderTreeNode): void {
    this.selectNode(node);

    if (!this.treeControl.isExpanded(node)) {
      this.treeControl.expand(node);
      this.onNodeToggle(node);
    }
  }

  /**
   * Toggle the expansion state of a node and load its children on first expand.
   * Deliberately not using the matTreeNodeToggle directive on this button: pairing it with
   * our own (click) handler on the same element made the two handlers race, so the chevron
   * would rotate (treeControl already toggled) while onNodeToggle still read the pre-toggle
   * state and bailed out - the branch never loaded even though the arrow looked "open".
   * Toggling here, before loading, keeps state changes and side effects in one deterministic
   * order.
   * @param {IFolderTreeNode} node
   */
  toggleNode(node: IFolderTreeNode): void {
    this.treeControl.toggle(node);
    this.onNodeToggle(node);
  }

  /**
   * Close the panel
   */
  closeSideNav(): void {
    this.closeFolderSidenav.emit(true);
  }
}
