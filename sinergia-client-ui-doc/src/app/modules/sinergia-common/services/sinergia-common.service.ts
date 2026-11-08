import { Injectable } from '@angular/core';

// ext libs
import {isEqual} from 'lodash';

// models
import {IFilter} from '../../../models';

// const
import {RSQL_OPERATORS_RE} from '../../../config/config';

@Injectable()
export class SinergiaCommonService {

  /**
   * @constructor
   */
  constructor() { }

  /**
   * Generate last used id for filter
   * @param {any} searchedValue
   * @param {any} collection
   * @param {string} nameProperty
   */
  removeArrayElem(searchedValue: any, collection: any, nameProperty: string): void {
    // remove selected filter (NOTA: eliminazione per filtro su livello singolo per multilivello implementare metodo ricorsivo)
    if (!collection) {
      return;
    }

    for (let index = 0; index < collection.length; index++) {
      if (Array.isArray(collection[index])) {
        this.removeArrayElem(searchedValue, collection[index], nameProperty);
        if (collection[index].length === 0) {
          collection.splice(index, 1);
          index--;
        }
      } else {
        if (isEqual(collection[index][nameProperty], searchedValue)) {
          collection.splice(index, 1);
          index--;
        }
      }
    }
  }

  /**
   * Convert rsql string in a Objs structure with prefix, operator & suffix
   * @param{string} rsql - rsql string to convert
   * @param{number} index - index for filters (default value = 0)
   * @param{string} type - index for filters (default value = 0)
   * @returns {IFilter[]} Outcome of the operation
   */
  convertRsqlToFilters(rsql: string, index: number = 0, type: string = 'system'): IFilter[] {
    const filters = [];
    this._trasformRsqlToArray(filters, rsql);

    this._trasformRsqlToFilters(filters, index, type);

    return filters;
  }

  /**
   * Process rsql and create filters
   * Not support non-Basic-Multilingual-Plane (BMP) characters
   * @param{string[] | string[][]} filters - Array structure with rsql strings (with parts of the whole rsql string). Pass empty array to fill
   * @param{string} rsql - rsql to convert
   * @param{number} index - index of the char to start (default value = 0)
   */
  private _trasformRsqlToArray(filters: string | string[] | string[][], rsql: string, index: number = 0): number {
    let operator = null;
    for (let i = index; i < rsql.length; i++) {
      const currentChar = rsql.charAt(i);
      switch (currentChar) {
        case '(':
          if (operator === 'or') {
            operator = null;
            index = i + 1;
            continue;
          }
          (filters as string[][]).push([]);
          i = this._trasformRsqlToArray((filters[filters.length - 1] as string[]), rsql, i + 1);
          break;
        case ')':
          if (index === i - 1) {
            return i;
          } else {
            (filters as string[]).push(rsql.substring(index, i) as string);
          }
          index = i;
          break;
        case ',':
          operator = 'or';
          break;
        case ';':
          return i;
      }
    }

    return rsql.length;
  }

  /**
   * Process rsql and create filters
   * Not support non-Basic-Multilingual-Plane (BMP) characters
   * @param{string | string[] | string[][] | IFilter[] | IFilter[][]} filters - Array with transformed strings (not all)
   * @param{number} index - index for filters
   * @param{string} type - type of filters
   * @returns{any} - Array with transformed strings (part of al structure) with updated index
   * *****@returns{filter: IFilter[]; index: number} - Array with transformed strings (part of al structure) with updated index
   */
  private _trasformRsqlToFilters(filters: string | string[] | string[][] | IFilter[] | IFilter[][], index: number, type: string): any {
    for (let [i, filter] of (filters as string[] | IFilter[]).entries()) {
      if (Array.isArray(filter)) { // logic for iterate arrays
        if (filter.length === 1 && Array.isArray(filter[0])) {
          // @ts-ignore
          filters[i] = filter[0];
        }

        const outcome = this._trasformRsqlToFilters(filter, index + i, type);
        filter = outcome.filters;
        index = outcome.index;
      }
      else { // logic fpr replace the string
        const parts = (filter as string).split(RSQL_OPERATORS_RE);
        const newFilter = {
          id: index++,
          type,
          rsqlPF: parts[0],
          operator: parts[1],
          rsqlSF: parts[2]
        };
        // replace string with filter obj
        (filters as any).splice(i, 1, newFilter);
      }
    }

    return {
      filters,
      index
    };
  }

  /**
   * Generate key session
   * @return {string}
   */
  generateKeySession(): string{
    const result = Math.random().toString(36).substring(2, 9) + Math.random().toString(36).substring(2, 10);
    return result;
  }

  /**
   * Return entity's path
   * @param {string} entityName
   * @return {string}
   */
  generateEntitysPath(entityName: string): string{
    return entityName.split(/(?=[A-Z])/).join('_');
  }
}
