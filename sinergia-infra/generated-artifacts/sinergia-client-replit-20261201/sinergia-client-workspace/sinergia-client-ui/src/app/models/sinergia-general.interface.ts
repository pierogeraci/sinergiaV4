/**
 * Form control name interface
 */
import {ComponentRef} from '@angular/core';
import {SelectionModel} from '@angular/cdk/collections';

import {Observable, Subject, Subscription} from 'rxjs';
import {IEntityComponent} from './sinergia-client.interface';
import {OverlayRef} from '@angular/cdk/overlay';
import {FloatLabelType} from "@angular/material/form-field";

/**
 * Field config interface
 */
export interface IFieldConfig {
  id: number;
  type: InputType;
  componentType: string;
  name: string;
  labelMultilingual: IMultilingual;
  placeholderMultilingual: IMultilingual;
  datePattern: string;
  style: string;
  permissions: IItemsPermissions;
  validators: string[];
  order: number;
  idComponentRelated: number;
  entityComponentRelated?: any;
}

// /**
//  * Panel config interface
//  */
// export interface IPanelConfig {
//   entityComponentWidget: {
//     type: InputType
//   };
//   name: string;
//   labelMultilingual: IMultilingual;
//   fields: IEntityComponent[];
// }

/**
 * Interface item permission
 */
export interface IItemsPermissions {
  addable: string[];
  removable: string[];
  visible: string[];
  writable: string[];
}

/**
 * Interface item asset required
 */
export interface IAsssetRequired {
  [name: string]: string[]
}

/**
 * Interface of form control name
 */
export interface IFormControlNames {
  type: string;
  name: string;
  permissions?: IGeneralBooleanType;
  entityComponentWidget?: IGeneralStringType;
  validators?: string[];
  disabled?: boolean;
  pattern?: string;
}

/**
 * Interface of the labels
 */
export interface IMultilingual {
  [locale: string]: string;
}

/**
 * General string type interface
 */
export interface IGeneralStringType {
  [locale: string]: string;
}

/**
 * General boolean type interface
 */
export interface IGeneralBooleanType {
  [key: string]: boolean;
}

/**
 * General boolean type interface
 */
export interface IPermissions {
  addable?: boolean;
  removable?: boolean;
  visible?: boolean;
  writable?: boolean;
}

/**
 * Interface Response
 */
export interface IResultResponse {
  code: number;
  messageMultilingual: IMultilingual;
  data: any;
  timestamp: string;
}

/**
 * Interface for selections group
 */
export interface IPropertySelectionModel {
  initialSelection: any[];
  allowMultiSelect: boolean;
  selection: SelectionModel<any>;
}

export interface IPropertySelectionModelCollection {
  [name: string]: IPropertySelectionModel;
}

/**
 * Store all subscriptions to make .unsubscribe (subscriptionList.indexName.unsubscribe)
 */
export interface IComponentsRefCollection {
  [index: string]: ComponentRef<any>[];
}

/**
 *
 */
export interface IOverlayRefCollection {
  [index: string]: OverlayRef
}

/**
 * Interface for the notice
 */
export interface ISnackbarNotice {
  type: SnackbarNoticeTypes;
  timeOut: number;
  closeButton: boolean;
  message: IMultilingual;
  actions: ISnackbarAction[];
  id?: number;
  timeoutID?: any;
  afterDismissed: Subject<boolean>;
}

export interface ILookupSearchEvent {
  fieldName: string;
  search: string;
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
 * Observable collection
 */
export interface IObservableCollection {
  [name: string]: Observable<any>;
}

/**
 * Observable collection
 */
export interface IComponentRefCollection {
  [name: string]: ComponentRef<any>;
}

/**
 * Interface fo Server configuration
 */
export interface IConfig {
  sinergiaBasePath: string;
  basePathKeycloak: string;
  realmKeycloak: string;
  clientKeycloak: string;
  domainUrl: string;
  siteKey: string;
  automaticFilterSearch: boolean;
  viewUniversalSearch: boolean;
  viewResetPassword: boolean;
}

/** Attributes for Material components */
export interface IAttributes {
  floatLabel?: FloatLabelType;
  inputType?: TInput;
  color?: MaterialColorTypes;
  disableOptionCentering?: boolean;
}

export type RestTypes = 'get' | 'put' | 'post' | 'delete';
export type FilterTypes = 'general' | 'custom';
export type SnackbarNoticeTypes = 'done' | 'info' | 'error' | 'warning';
export type SnackbarPositionTypes = 'sinergia-position__fixed--left-bottom';
export type SnackbarButtonColorTypes = 'primary' | 'accent' | 'warn';
export type MaterialColorTypes = 'primary' | 'accent' | 'warn';
    // TODO Alex, verificare se questo type servera dopo
    export type InputType = 'asset' | 'autocomplete' | 'checkbox' | 'datepicker' | 'expansionPanel' | 'dependency' | 'input' | 'lookup' | 'password' |
                        'radiobutton' | 'select' | 'structuredProp' | 'switch' | 'textarea' | 'autocompleteConfig';
export type TInput =  'password' | 'text' | 'number' | 'email' | 'file' | 'hidden' | 'search' | 'url';
