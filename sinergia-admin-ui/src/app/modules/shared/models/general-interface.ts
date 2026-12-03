import {Subject, Subscription} from 'rxjs';

// snackbar position allowed values
export type SnackbarPositionTypes = 'sinergia-position__fixed--left-bottom';
// snackbar notice style types
export type SnackbarNoticeTypes = 'done' | 'info' | 'error';
// snackbar notice color
export type SnackbarButtonColorTypes = 'primary' | 'accent' | 'warn';

/**
 * Store all subscriptions to make .unsubscribe (subscriptionList.indexName.unsubscribe)
 */
export interface ISubscriptionCollection {
  [index: string]: Subscription;
}

/**
 * Multilingual text interface
 */
export interface IMultilingual {
  [locale: string]: string;
}

/**
 * Sinergia string interface collection
 */
export interface IStringCollection {
  [name: string]: string;
}

/**
 * Interface for the custom snackbar's actions
 */
export interface ISnackbarAction {
  color: SnackbarButtonColorTypes;
  label: IMultilingual;
  callback: any;
}

/**
 * Interface for the notice
 */
export interface ISnackbarNotice {
  type: SnackbarNoticeTypes;
  timeOut: number;
  closeButton: boolean;
  message: string;
  /** Testo leggibile mostrato quando `outcome.<message>` non ha traduzione */
  text?: string;
  actions: ISnackbarAction[];
  id?: number;
  timeoutID?: any;
  afterDismissed: Subject<boolean>;
}

/**
 * Menu interface
 */
export interface IMenu {
  id: number;                         // id voice
  children: IMenu[];                  // list children
  key: string;                        // key of voice
  label: string;                        //label
  order: number;                      // order to view
  path: string | null;                       // path for navigate
  style: string | null;                      // class to apply
  externalPath: string;              // is external path for navigate
  icon: string | null;                      // icon to view
}

/**
 * Interface for display second line header
 */
export interface ISecondLineHeader {
  label: string;   // label to view
  icon: string;           // icon to view
  type: TypeSecondLineHeader // type of page
}

/** type page (view second line header) */
export type TypeSecondLineHeader = 'info' | 'immersive';

/**
 * Interface input of Confirm dialog
 */
export interface IConfirmDialog {
  title: string;
  message: string;
  messageParams?: Record<string, any>;
  labelButtonConfim?: string;
  styleButtonConfim: string;
}

/**
 * Interface general pagination list
 */
export interface ISearchCriteria {
  filters: SearchFilter[];
  pageNumber: number;
  pageSize: number;
  sortOrder: SearchSortOrder;
}

export interface SearchFilter {
  fieldName: string,
  operationType: SearchOperationType,
  logicalCondition: SearchLogicalCondition,
  value: string
}

export interface SearchSortOrder {
  fieldName: string;
  direction: SearchSortDirection;
}

export enum SearchOperationType {
  EQ = 'EQ',   // Equal (==)
  GT = 'GT',   // Greater Than (>)
  GTE = 'GTE',  // Greater Than or Equal (>=)
  LT = 'LT',   // Less Than (<)
  LTE = 'LTE'   // Less Than or Equal (<=)
}

export enum SearchLogicalCondition {
  AND = 'AND',
  OR = 'OR'
}

export enum SearchSortDirection {
  asc = 'ASC',
  desc = 'DESC'
}

export const OPERATOR_lIST =
  [
    'EQ', // Equal (==)
    'GT',   // Greater Than (>)
    'GTE',  // Greater Than or Equal (>=)
    'LT',   // Less Than (<)
    'LTE'   // Less Than or Equal (<=)
  ];


// audit fields
export interface baseSinergiaDocument {
  creationUser?: string;
  creationDate?: string;
  modificationUser?: string;
  modificationDate?: string;
  cancellationUser?: string;
  cancellationDate?: string;
  endDate?: string;
}

/**
 * Generic interface representing paginated search results.
 *
 * @template T Type of the items returned in the search results.
 */
export interface SearchResults<T> {
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  items: T[];
}

interface TableColumnConfig {
  type: string;      // es. 'link', 'string', ecc.
  label: string;     // etichetta da mostrare
  sortable: boolean; // se la colonna è ordinabile
  style?: string;     // eventuale stile CSS
  formType: string;  // tipo di dato per il form
}

export type TableConfig = Record<string, TableColumnConfig>;
