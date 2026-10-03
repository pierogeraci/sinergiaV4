import {Injectable} from '@angular/core';
import {EnvironmentService} from '../../shared/services/environment.service';

@Injectable({
    providedIn: 'root'
})
export class PathRuleService {
    private _baseConfigurationRule = 'api/ruleConfiguration/'
    private _language = 'languages'
    private _byLanguage = '{language}/types'
    private _code = 'language/{language}/type/{type}/rule'
    private _baseRule = 'api/rule';
    private _search = '/search';
    private _id = '/{id}';

  constructor(private _environmentSrv: EnvironmentService) { }

    /**
     * Paths
     */
    private _CONFIGURATION_RULE_LANGUAGE = this._baseConfigurationRule + this._language;
    private _CONFIGURATION_RULE_BY_LANGUAGE = this._baseConfigurationRule + this._byLanguage;
    private _CONFIGURATION_RULE_CODE = this._baseConfigurationRule + this._code;
    private _GET_RULE = this._baseRule + this._id;
    private _GET_ALL_RULE = this._baseRule + '/';
    private _CREATE_RULE = this._baseRule + '/';
    private _UPDATE_RULE = this._baseRule + this._id;
    private _DELETE_RULE = this._baseRule + this._id;
    private _SEARCH_RULE = this._baseRule + this._search;
    private _TEST_RULE = this._baseRule + '/test';

    /**
     * Provide path to configuration rule by language
     */
    getConfigRuleByLanguage(): string {
        return this._environmentSrv.basePath + this._CONFIGURATION_RULE_BY_LANGUAGE;
    }

    /**
     * Provide path to configuration rule code
     */
    getConfigRuleCode(): string {
        return this._environmentSrv.basePath + this._CONFIGURATION_RULE_CODE;
    }

    /**
     * Provide path to configuration language
     */
    getConfigLanguage(): string {
        return this._environmentSrv.basePath + this._CONFIGURATION_RULE_LANGUAGE;
    }

    /**
     * Provide path to GET RULE
     */
    getRule(): string {
        return this._environmentSrv.basePath + this._GET_RULE;
    }

    /**
     * Path to create rule
     */
    createRule(): string {
        return this._environmentSrv.basePath + this._CREATE_RULE;
    }

    /**
     * Path to update rule
     */
    updateRule(): string {
        return this._environmentSrv.basePath + this._UPDATE_RULE;
    }

    /**
     * Path to delete rule
     */
    deleteRule(): string {
        return this._environmentSrv.basePath + this._DELETE_RULE;
    }

    /**
     * Path to get all rule
     */
    getAllRule(): string {
        return this._environmentSrv.basePath + this._GET_ALL_RULE;
    }

  /**
   * Path to search rules list
   */
    searchRules(): string {
        return this._environmentSrv.basePath + this._SEARCH_RULE;
    }

    /**
     * Path to execute the rule currently being edited without saving it.
     */
    testRule(): string {
        return this._environmentSrv.basePath + this._TEST_RULE;
    }
}
