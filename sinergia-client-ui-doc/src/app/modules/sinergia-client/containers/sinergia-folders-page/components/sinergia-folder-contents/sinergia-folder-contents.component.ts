import {Component, EventEmitter, Input, OnChanges, Output} from '@angular/core';

// models
import {IFolderNode} from '../../sinergia-folders.models';

/** Documenti di uno stesso tipo contenuti nella cartella. */
export interface IFolderItemGroup {
  entityName: string;
  label: string;
  items: IFolderNode[];
}

/**
 * Scheda «Documenti e collegamenti» della pagina Cartelle: sottocartelle dirette con i loro
 * conteggi e documenti diretti raggruppati per tipo. Componente di sola presentazione:
 * i figli sono letti dalla pagina.
 */
@Component({
  selector: 'sinergia-folder-contents',
  templateUrl: './sinergia-folder-contents.component.html',
  styleUrls: ['./sinergia-folder-contents.component.scss']
})
export class SinergiaFolderContentsComponent implements OnChanges {

  /** Figli diretti della cartella; null finché non sono letti. */
  @Input() children: IFolderNode[] | null = null;
  @Input() loading = false;
  @Input() error = false;
  /** Il server non ha letto tutti i figli: gli elenchi non sono completi. */
  @Input() truncated = false;
  /** La cartella è di primo livello (per i testi); null se non è noto. */
  @Input() isRoot: boolean | null = null;
  /** Etichette leggibili dei tipi di documento, per nome dell'entità. */
  @Input() typeLabels: Record<string, string> = {};
  /** Tipi che il profilo può togliere dalla cartella; null se i permessi non sono noti. */
  @Input() removableTypes: string[] | null = null;

  @Output() openFolder = new EventEmitter<IFolderNode>();
  @Output() openItem = new EventEmitter<IFolderNode>();
  @Output() retry = new EventEmitter<void>();
  @Output() removeItem = new EventEmitter<IFolderNode>();

  folders: IFolderNode[] = [];
  groups: IFolderItemGroup[] = [];

  ngOnChanges(): void {
    const children = (this.children || []).filter(child => !!child?.id);
    this.folders = children
      .filter(child => child.sinergiaFolder === true)
      .sort(SinergiaFolderContentsComponent.byTitle);
    const byEntity = new Map<string, IFolderNode[]>();
    for (const child of children) {
      if (child.sinergiaFolder !== true) {
        byEntity.set(child.entityName, [...(byEntity.get(child.entityName) || []), child]);
      }
    }
    this.groups = [...byEntity.entries()]
      .map(([entityName, items]) => ({
        entityName,
        label: this.typeLabels?.[entityName] || entityName,
        items: items.sort(SinergiaFolderContentsComponent.byTitle)
      }))
      .sort((a, b) => a.label.localeCompare(b.label, 'it'));
  }

  /** «Togli» solo con il permesso esplicito sul tipo; il server lo ricontrolla. */
  canRemove(item: IFolderNode): boolean {
    return !!this.removableTypes?.includes(item.entityName);
  }

  /** Conteggio mostrato solo se noto. */
  count(value: number | null | undefined): number | null {
    return typeof value === 'number' ? value : null;
  }

  /** Chiave di traduzione per cartella o sottocartella, secondo il livello della cartella aperta. */
  ckey(base: string): string {
    return base + (this.isRoot === false ? '.sub' : '.root');
  }

  trackNode(_: number, node: IFolderNode): string {
    return node.id;
  }

  trackGroup(_: number, group: IFolderItemGroup): string {
    return group.entityName;
  }

  private static byTitle(a: IFolderNode, b: IFolderNode): number {
    return (a.title || '').localeCompare(b.title || '', 'it', {numeric: true});
  }
}
