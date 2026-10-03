import {Injectable} from '@angular/core';
import {catchError, map, Observable, throwError} from 'rxjs';
import {HttpClient} from '@angular/common/http';

// service
import {SnackbarService} from '../../shared/components/widget-snackbar/services/snackbar.service';
import {PathRuleService} from './path-rule.service';

// interface
import {IRule, IRuleConfigurationResponse, IRuleTestRequest, IRuleTestResponse} from '../models/interface';
import {ISearchCriteria, SearchResults} from '../../shared/models/general-interface';

@Injectable({
    providedIn: 'root'
})
export class HttpRuleService {

    /**
     * Constructor rule service
     * @param _http {HttpClient}
     * @param _pathRuleSrv {PathRuleService}
     * @param _snackbarSrv {SnackbarService}
     */
    constructor(private _http: HttpClient,
                private _snackbarSrv: SnackbarService,
                private _pathRuleSrv: PathRuleService) {
    }

    /**
     * Method call WsRest get language
     * @return {Observable<string[]>} Observable rest of getLanguage
     */
    getLanguage(): Observable<string[]> {
        const url = this._pathRuleSrv.getConfigLanguage();
        return this._http.get<any[]>(url)
            .pipe(
                map((response: any[]) => {
                    return response;
                }),
                catchError(err => {
                    this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
                    return throwError(() => err);
                })
            );
    }

    /**
     * Method call WsRest for get rule configuration by language
     * @param {string} language
     * @return {Observable<any[]>} Observable rest of getConfigurationRuleByLanguage
     */
    getConfigurationRuleByLanguage(language: string): Observable<any[]> {
        let url = this._pathRuleSrv.getConfigRuleByLanguage();
        url = url.replace('{language}', language);
        return this._http.get<any[]>(url)
            .pipe(
                map((response: any[]) => {
                    return response;
                }),
                catchError(err => this.handleError(err))
            );
    }

    /**
     * Method call WsRest for get code by language and type
     * @param {string} language
     * @param {string} type
     * @return {Observable<IRuleConfigurationResponse>} Observable rest of getCodeRule
     */
    getCodeRule(language: string, type: string): Observable<IRuleConfigurationResponse> {
        let url = this._pathRuleSrv.getConfigRuleCode();
        url = url.replace('{language}', language).replace('{type}', type);
        return this._http.get<IRuleConfigurationResponse>(url)
            .pipe(
                map((response: IRuleConfigurationResponse) => {
                    return response;
                }),
                catchError(err => this.handleError(err))
            );
    }

    /**
     * Method call WsRest for get rule by id
     * @param {string} id
     * @return {Observable<IRule>} Observable rest of getRule
     */
    getRule(id: string): Observable<IRule> {
        let url = this._pathRuleSrv.getRule();
        url = url.replace('{id}', id);
        return this._http.get<IRule>(url)
            .pipe(
                map((response: IRule) => {
                    return response;
                }),
                catchError(err => this.handleError(err))
            );
    }

    /**
     * Method call WsRest to create a new rule
     * @param {IRule} payload - Rule data to be created
     * @return {Observable<IRule>} Observable rest of createRule
     */
    createRule(payload: IRule): Observable<IRule> {
        const url = this._pathRuleSrv.createRule();
        return this._http.post<IRule>(url, payload).pipe(
            map((response: IRule) => {
                // view snackbar for success
                this._snackbarSrv.viewNotice('done', 'SUCCESS');
                return response;
            }),
            catchError(err => this.handleError(err))
        );
    }

    /**
     * Method call WsRest to update an existing rule
     * @param {string} id - Rule identifier
     * @param {IRule} payload - Updated rule data
     * @return {Observable<IRule>} Observable rest of updateRule
     */

    updateRule(id: string, payload: IRule): Observable<IRule> {
        const url = this._pathRuleSrv.updateRule().replace('{id}', id);
        return this._http.put<IRule>(url, payload).pipe(
            map(response => {
                // view snackbar for success
                this._snackbarSrv.viewNotice('done', 'SUCCESS');
                return response}),
            catchError(err => this.handleError(err))
        );
    }

    /**
     * Method call WsRest to delete a rule by id
     * @param {string} id - Rule identifier
     * @return {Observable<void>} Observable rest of deleteRule
     */

    deleteRule(id: string): Observable<void> {
        const url = this._pathRuleSrv.deleteRule().replace('{id}', id);
        return this._http.delete<void>(url).pipe(
            map((response: any) => {
                // view snackbar for success
                this._snackbarSrv.viewNotice('done', 'SUCCESS');
                return response
            }),
            catchError(err => this.handleError(err))
        );
    }

    /**
     * Handles HTTP errors and shows snackbar notification
     * @param err Error object
     * @returns Observable that throws the error
     */
    private handleError(err: any): Observable<never> {
        this._snackbarSrv.viewNotice('error', err.error || 'INTERNAL_SERVER_ERROR');
        return throwError(() => err);
    }

    /**
     * Fetches all available rules
     * @param {string} type
     * @returns Observable<IRule[]> containing all rules
     */
    getAllRule(type: string): Observable<IRule[]> {
        const url = this._pathRuleSrv.getAllRule();
        return this._http.get<IRule[]>(url)
            .pipe(
                map((response: IRule[]) => {
                    // todo ritornato filtrato al componente todo BE: filtrare da API REST
                    return response.filter(rule => rule.usage === type);
                }),
                catchError(err => this.handleError(err))
            );
    }

    /**
     * Searches for rules using pagination and filters
     * @param searchCriteria Search criteria including pagination, sorting, and filters
     * @returns Observable<SearchResults<IRule>> paginated search results
     */
    searchRules(searchCriteria: ISearchCriteria): Observable<SearchResults<IRule>> {
        const url = this._pathRuleSrv.searchRules();
        return this._http.post<SearchResults<IRule>>(url, searchCriteria).pipe(
            map(response => response),
            catchError(err => this.handleError(err))
        );
    }

    /**
     * Executes the rule code supplied by the form without persisting it.
     */
    executeRuleTest(payload: IRuleTestRequest): Observable<IRuleTestResponse> {
        const url = this._pathRuleSrv.testRule();
        return this._http.post<IRuleTestResponse>(url, payload).pipe(
            map(response => response),
            catchError(err => this.handleError(err))
        );
    }
}
