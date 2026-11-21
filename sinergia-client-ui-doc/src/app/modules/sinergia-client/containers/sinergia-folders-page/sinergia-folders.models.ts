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
