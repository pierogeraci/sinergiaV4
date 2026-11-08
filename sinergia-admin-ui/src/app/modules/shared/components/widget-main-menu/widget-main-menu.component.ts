import {Component, Input, OnInit} from '@angular/core';
import {MatTreeFlatDataSource, MatTreeFlattener} from '@angular/material/tree';
import {FlatTreeControl} from '@angular/cdk/tree';
import {Router} from '@angular/router';

// settings
import {DEFAULT_IMPORTS} from '../../models/imports';
import {MAIN_MENU} from '../../models/settings';
import {IMenu} from '../../models/general-interface';

// services
import {I18nService} from '../../services/i18n.service';

@Component({
  selector: 'app-widget-main-menu',
  standalone: true,
  templateUrl: './widget-main-menu.component.html',
  imports: [
    DEFAULT_IMPORTS
  ],
  styleUrl: './widget-main-menu.component.scss'
})
export class WidgetMainMenuComponent implements OnInit  {

  /**
   *
   */
  @Input() sidenav = false;

  treeControl = new FlatTreeControl<any>(node => node.level, node => node.expandable);
  treeFlattener: any;
  // data
  dataSource: any;
  // main menu
  menu: IMenu[];

  // current language
  language: string;
  // filtered value
  filteredValue: string;
  //
  activeNode: any;

  /**
   * @constructor
   * @param {Router} _router
   * @param _I18nSrv
   */
  constructor(private _router: Router,
              private _I18nSrv: I18nService) {
    // init var
    this.menu = [];
    this.filteredValue = '';
    this.treeFlattener =
      new MatTreeFlattener(
        this._transformer,
        node => node.level,
        node => node.expandable,
        node => node.children,
      );

    // set current language
    this.language = this._I18nSrv.getCurrentLanguage();

    // get main menu from wsRest
    this.menu = MAIN_MENU;

    this.setMatTreeDataSource(this.menu);
  }

  // Lifecycle hooks - Angular  (start)
  ngOnInit(): void {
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
      expandable: node.children?.length > 0,
      key: node.key,
      label: node.label,
      path: node.path,
      level,
      id: node.id,
      externalPath: node.externalPath,
      icon: node.icon,
      favorite: node.favorite,
      style: node.style
    };
  }

  /**
   * Set data source for all voice of menu
   * @param {any} menu
   * @param {boolean} expanded - default false
   */
  setMatTreeDataSource(menu: any, expanded = false): void{
    this.dataSource = new MatTreeFlatDataSource(this.treeControl, this.treeFlattener);
    this.dataSource.data = menu;

    if (!expanded) {
      this.treeControl.collapseAll();
    } else {
      this.treeControl.expandAll();
    }
  }

  /**
   * Definbe class of voice menu
   * @param {any} voice
   * @return {string}
   */
  defineStyleVoice(voice: any): string {
    let style = '';
    style = !!voice.style ? voice.style : '';
    if (!!voice.path) {
      style += ' zs-cursor--pointer';
    } else {
      style += ' sinergia-cursor--default';
    }
    return style;
  }

  /**
   * Navigate by menu node path
   */
  gotoSelectedMenuVoice(menuNode: any): void {
    if (!!menuNode.path) {
      if(menuNode.externalPath === '0') {
        this.activeNode = menuNode;
        this._router.navigate([menuNode.path]);
      } else if(menuNode.externalPath === '1') {
        window.open(menuNode.path);
      }
    }
  }
}
