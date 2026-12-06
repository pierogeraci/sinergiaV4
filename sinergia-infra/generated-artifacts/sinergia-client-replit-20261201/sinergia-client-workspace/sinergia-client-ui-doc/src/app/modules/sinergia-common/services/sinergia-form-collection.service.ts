import {Injectable} from '@angular/core';
import {UntypedFormGroup} from "@angular/forms";
import {IEntityComponentCollection} from "../../../models";

@Injectable()
export class SinergiaFormCollectionService {
  // collection of the forms
  formsCollections: any;

  /**
   * Form collection service
   * @constructor
   */
  constructor() {
    this.formsCollections = {};
  }

  /**
   * Set Form
   * @param key
   * @param form
   */
  setForm(key: string, form: UntypedFormGroup): void {
    this._setFormParams(key, form, null);
  }

  /**
   * Set Form
   * @param key
   * @returns {FormGroup} form
   */
  getForm(key: string): UntypedFormGroup {
    return this.formsCollections[key].form;
  }

  /**
   * Set config
   * @param key
   * @param config
   */
  setConfig(key: string, config: any): void {
    this._setFormParams(key, null, config);
  }

  /**
   * Set config
   * @param key
   * @returns {IEntityComponentCollection} config
   */
  getConfig(key: string): IEntityComponentCollection {
    return this.formsCollections[key].config
  }

  /**
   * Set collection value
   * @param key
   * @param form
   * @param config
   * @private
   */
  private _setFormParams(key: string, form: UntypedFormGroup, config: any): void {
    if (!key) {
      return;
    }

    if (!this.formsCollections[key]) {
      this.formsCollections[key] = {};
    }

    if (!!form) {
      this.formsCollections[key].form = form;
    }

    if (!!config) {
      this.formsCollections[key].config = config;
    }
  }

  /**
   * Check if is registered
   * @param key
   * @returns {boolean} responce
   */
  isRegistered(key: string): boolean {
    return !!this.formsCollections[key] && !!this.formsCollections[key].form && !!this.formsCollections[key].config;
  }

  /**
   * Set structure error list
   * @param key
   * @param list
   */
  setStructureErrorList(key: string, list: any[] = null): void {
    if (!key) {
      return;
    }

    if (!this.formsCollections[key]) {
      this.formsCollections[key] = {};
    }

    if (!this.formsCollections[key].structureErrorList) {
      this.formsCollections[key].structureErrorList = [];
    }

    if (!!list) {
      this.formsCollections[key].structureErrorList = list;
    }
  }

  /**
   * Get structure error list
   * @param key
   */
  getStructureErrorList(key: string): any[] {
    return this.formsCollections[key]?.structureErrorList
  }
}
