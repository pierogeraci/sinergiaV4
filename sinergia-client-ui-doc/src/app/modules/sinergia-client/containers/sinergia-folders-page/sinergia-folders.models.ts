import {IItemAction, ITableConfig} from '../../../../models';
import {TITLE_LINK_COLUMN} from '../../components/sinergia-table-cell/sinergia-table-columns';

/** Nodo restituito dalle API dell'albero delle cartelle e dei relativi contenuti. */
export interface IFolderNode {
  id: string;
  entityName: string;
  title: string;
  sinergiaFolder?: boolean;
  childCount?: number | null;
  folderCount?: number | null;
  itemCount?: number | null;
  [property: string]: unknown;
}

/** Item del contenuto di una cartella con i suoi campi, come nella lista risultati. */
export interface IFolderContentItem {
  data: Record<string, any> & {itemId?: string; jcrUUID?: string};
  actions?: IItemAction[];
  entityName?: string;
  [property: string]: unknown;
}

/** Riga selezionata nella tabella Cartelle, nel formato richiesto dalle azioni comuni. */
export interface IFolderActionItem {
  data: Record<string, any> & {itemId?: string; jcrUUID?: string};
  actions: IItemAction[];
}

/** Azione comune richiesta per una selezione dello stesso tipo di entità. */
export interface IFolderCommonActionRequest {
  entityName: string;
  action: IItemAction;
  items: IFolderActionItem[];
}

/** Colonne di un tipo di documento nella scheda della cartella. */
export interface IFolderTypeTable {
  /** Configurazione delle colonne per nome di campo. */
  tableConfig: ITableConfig;
  /** Colonne visibili nell'ordine della lista risultati. */
  columns: string[];
}

/** Solo il titolo: tipo senza colonne visibili o con configurazione non leggibile. */
export const TITLE_ONLY_TABLE: IFolderTypeTable = {
  tableConfig: {title: TITLE_LINK_COLUMN},
  columns: ['title']
};

export interface IFolderRootsResponse {
  roots: IFolderNode[];
  truncated: boolean;
  truncatedEntities: string[];
}

export interface IFolderChildrenResponse {
  children: IFolderNode[];
  truncated: boolean;
}

export interface IFolderSearchHit {
  id: string;
  entityName: string;
  title: string;
  sinergiaFolder: true;
  path: IFolderPathNode[];
}

export interface IFolderPathNode {
  id: string;
  entityName: string;
  title: string;
}

export interface IFolderSearchResponse {
  results: IFolderSearchHit[];
  truncated: boolean;
}

/** L'esito del core è inoltrato senza modificarne il payload. */
export type IFolderMutationResponse = Record<string, unknown>;

/** Come un documento sta in una cartella: collocazione principale oppure collegamento. */
export type FolderPlacement = 'PRIMARY' | 'LINK';

/**
 * Come la riga sta nella cartella aperta: è un collegamento se la sua cartella principale è
 * un'altra (o nessuna). Senza l'item letto dalla ricerca vale la collocazione principale: il
 * server ricontrolla comunque prima di togliere.
 */
export function folderPlacementOf(item: IFolderContentItem | null | undefined, folderId: string): FolderPlacement {
  if (!item) {
    return 'PRIMARY';
  }
  return item['sinergiaParentId'] === folderId ? 'PRIMARY' : 'LINK';
}

/** Esito di «Togli dalla cartella». */
export interface IFolderRemoveResponse {
  removed: FolderPlacement;
}

/** Errore di spostamento o cancellazione, con lo status HTTP (409 = stato cambiato nel frattempo). */
export interface IFolderMutationError {
  status: number;
  body: unknown;
}

/** Istanza esistente che si può inserire nella cartella; currentParentId null = in nessuna cartella. */
export interface IFolderInsertCandidate {
  id: string;
  entityName: string;
  title: string | null;
  currentParentId: string | null;
}

export interface IFolderInsertCandidatesResponse {
  results: IFolderInsertCandidate[];
  truncated: boolean;
}

/** Cartella letta con i suoi dati e i campi visibili al profilo corrente. */
export interface IFolderItem {
  data: Record<string, unknown> | null;
  permissions?: {
    visible?: string[];
    writable?: string[];
    addable?: string[];
    removable?: string[];
  } | null;
  title?: string | null;
  entityName?: string;
  sinergiaParentId?: string | null;
  actions?: Array<{name?: string; actionType?: string}> | null;
  [property: string]: unknown;
}

/** Campo dell'entità, come restituito dalla configurazione del Client. */
export interface IFolderEntityComponent {
  name: string;
  componentType: string;
  type: string;
  order?: number | null;
  labelMultilingual?: {it?: string; en?: string} | null;
  entityComponentWidget?: {datePattern?: string | null} | null;
  [property: string]: unknown;
}

export interface IFolderEntityConfig {
  name: string;
  labelMultilingual?: {it?: string; en?: string} | null;
  entityComponentList?: IFolderEntityComponent[] | null;
  [property: string]: unknown;
}
