import {inject, Injectable} from '@angular/core';

// ext lib
import {v4 as uuidv4} from 'uuid';
import {Router} from '@angular/router';
import {SinergiaStoreService} from './sinergia-store.service';

// models
import {IConfig} from '../models';
import {ENV} from "../../environment/environment.token";

@Injectable()
export class SinergiaService {
  regexUUID = /^[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-4[0-9A-Fa-f]{3}-[89ABab][0-9A-Fa-f]{3}-[0-9A-Fa-f]{12}$/g;

  private _configuration: IConfig;
  private readonly env = inject(ENV);

  /**
   * @constructor
   * @param {Router} _router
   * @param {SinergiaStoreService} _zStoreSrv
   */
  constructor(private _router: Router,
              private _zStoreSrv: SinergiaStoreService) {
    // init var
    this._configuration = {} as IConfig;
    this.setBuildCongif();
  }

  /**
   * Check if path has UUID
   */
  hasPathUUID(path: string): boolean {
    let pathParts = path.split('/');
    let outcome = pathParts[pathParts.length - 1].search(this.regexUUID);
    return outcome !== -1;
  }

  /**
   * Execute navigation
   * @param {string} path
   */
  executeNavigate(path: string): void {
    let completedPath = '';
    if (this.hasPathUUID(path)) {
      completedPath = path;
    } else {
      completedPath = path + '/' + uuidv4();
    }
    this._zStoreSrv.setCurrentStateProperty('activePath', completedPath); // TODO: con introduzione della nuova gestione degli path activePath sparirà, e la dipendenza da zStoreSrv sparirà da questo servizio
    this._router.navigate([completedPath]);
  }

  /**
   * Navigate to a parametric route using an explicit id segment and optional query params.
   * Use this instead of executeNavigate when the route id must survive a bookmark or a shared link.
   *
   * @param {string} basePath  – base route without trailing id (e.g. 'item/asset_preview')
   * @param {string} id        – the id that fills the ':id' segment (e.g. asset.jcrUUID)
   * @param {Record<string,string>} queryParams – additional query parameters (e.g. { collectionName: '...' })
   */
  executeNavigateToPreview(basePath: string, id: string, queryParams: Record<string, string> = {}): void {
    const completedPath = basePath + '/' + id;
    this._zStoreSrv.setCurrentStateProperty('activePath', completedPath);
    this._router.navigate([completedPath], { queryParams });
  }

  /**
   * Generate Domain url
   * @return string
   */
  generateDomainUrl(): string {
    // current domain url
    // Importante!!! quando si fa girare l'applicativo il locale bisogna inserire nella costante l'inidirizzo riferito al cliente
    let domainUrl = this.getBuildCongif().domainUrl;
    if (!domainUrl) {
      let url = window.location.href;
      if (url.indexOf('://') > -1) {
        url = url.split('://')[1];
      }
      domainUrl = url.split('/')[0];
    }
    return domainUrl;
  }

  /**
   * Set buold config property
   */
  setBuildCongif(): void{
    const browserWindow = window || {};
    const browserWindowEnv = browserWindow['__env'] || {};
    for (const key in browserWindowEnv) {
     if (browserWindowEnv.hasOwnProperty(key)) {
       this._configuration[key] = window['__env'][key];
     }
    }

    // var by file environment
    this._configuration.sinergiaBasePath = this.env.BASE_PATH_BE ?? '';
    this._configuration.basePathKeycloak = this.env.BASE_PATH_KEYCLOAK ?? '';
    this._configuration.realmKeycloak = this.env.REALM_KEYCLOAK ?? '';
    this._configuration.clientKeycloak = this.env.CLIENT_KEYCLOAK ?? '';
  }

  /**
   * Get build config property
   * @returns {IConfig}
   */
  getBuildCongif(): IConfig{
    return this._configuration;
  }

  /**
   * Get Automatic filter parameter
   * @return boolean
   */
  getAutomaticFilter(): boolean {
    return this._configuration.automaticFilterSearch;
  }

  /**
   * Get view universal search
   * @return boolean
   */
  getViewUniversalSearch(): boolean {
    return this._configuration.viewUniversalSearch;
  }

  /**
   * Get view reset password
   * @return boolean
   */
  getViewResetPassword(): boolean {
    return this._configuration.viewResetPassword;
  }
}
