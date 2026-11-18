import { ChangeDetectorRef, Component, ElementRef, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { MatSidenavModule } from '@angular/material/sidenav';
import { WidgetHeaderComponent } from '../shared/components/widget-header/widget-header.component';
import { WidgetMainMenuComponent } from '../shared/components/widget-main-menu/widget-main-menu.component';
import { WidgetFooterComponent } from '../shared/components/widget-footer/widget-footer.component';

import { HttpBpmnProcessService } from './services/http-bpmn-process.service';
import { SnackbarService } from '../shared/components/widget-snackbar/services/snackbar.service';
import { I18nService } from '../shared/services/i18n.service';
import {
  IBpmnIssue, IBpmnPackageProcess, IBpmnProcessSummary, IBpmnProcessUsage, IBpmnProcessVersion
} from './models/bpmn-process';

interface BpmnEditorApi {
  close(): void;
  getContent(): Promise<string>;
  getPreview(): Promise<string | undefined>;
  markAsSaved(): void;
  subscribeToContentChanges(callback: (isDirty: boolean) => void): (isDirty: boolean) => void;
  canvas: {
    getNodeIds(): Promise<string[]>;
    applyState(nodeId: string, state: 'invalid' | 'none'): Promise<void>;
    centerNode(nodeId: string): Promise<void>;
  };
}

interface BpmnHostWindow extends Window {
  openEditor?: (initialContent: string, language: string, onError: () => void) => Promise<BpmnEditorApi>;
}

/** Elenco dei processi, creazione e apertura di una bozza nell'editor, salvataggio con controllo di revisione. */
@Component({
  selector: 'app-bpmn-editor',
  standalone: true,
  imports: [
    CommonModule, TranslateModule, MatSidenavModule,
    WidgetHeaderComponent, WidgetMainMenuComponent, WidgetFooterComponent
  ],
  templateUrl: './bpmn-editor.component.html',
  styleUrl: './bpmn-editor.component.scss'
})
export class BpmnEditorComponent implements OnInit, OnDestroy {
  @ViewChild('editorHost') editorHost?: ElementRef<HTMLDivElement>;

  // elenco
  processes: IBpmnProcessSummary[] = [];
  listLoading = true;
  showNewForm = false;
  newKey = '';
  newName = '';

  // versioni del processo aperto nell'elenco, con il ritiro dalla pubblicazione
  expandedKey: string | null = null;
  versionRows: IBpmnProcessVersion[] = [];
  versionsLoading = false;
  /** Versione il cui ritiro è bloccato, con chi la usa. */
  blockedUsage: { id: string; usage: IBpmnProcessUsage } | null = null;
  unpublishingId: string | null = null;
  republishingId: string | null = null;

  // processi del pacchetto già pubblicato, non ancora presenti nell'archivio
  packageProcesses: IBpmnPackageProcess[] = [];

  // editor
  view: 'list' | 'editor' = 'list';
  loading = false;
  saving = false;
  errorMessage = '';
  errorDetail = '';
  dirty = false;
  current: { draftId: string | null; revision: number | null; processKey: string; name: string } | null = null;
  issues: IBpmnIssue[] = [];
  publishing = false;
  publishElapsed = 0;
  publishStatus = '';
  /** La risposta della pubblicazione si è persa: lo stato viene seguito interrogando il server. */
  publishFollowing = false;
  private followingStatus = false;
  result: IBpmnProcessVersion | null = null;
  private publishTimer?: ReturnType<typeof setInterval>;
  private editor?: BpmnEditorApi;
  private frame?: HTMLIFrameElement;
  private validationTimer?: ReturnType<typeof setTimeout>;
  private validationSequence = 0;
  private highlightSequence = 0;
  private readonly highlightedNodeIds = new Set<string>();
  private destroyed = false;

  constructor(private _http: HttpBpmnProcessService,
              private _snackbarSrv: SnackbarService,
              private _translate: TranslateService,
              private _i18nSrv: I18nService,
              private _cdr: ChangeDetectorRef) {}

  ngOnInit(): void {
    this.reloadList();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    clearInterval(this.publishTimer);
    this.closeEditor();
  }

  reloadList(): void {
    this.listLoading = true;
    this._http.list().subscribe({
      next: list => { this.processes = list; this.listLoading = false; this.reloadPackage(); },
      error: () => { this.listLoading = false; }
    });
  }

  private reloadPackage(): void {
    this._http.packageProcesses().subscribe({
      next: list => {
        const known = new Set(this.processes.map(p => p.processKey));
        this.packageProcesses = list.filter(p => !known.has(p.processId));
      },
      error: () => { this.packageProcesses = []; }
    });
  }

  async importFromPackage(p: IBpmnPackageProcess): Promise<void> {
    try {
      const content = await firstValueFrom(this._http.packageContent(p.fileName));
      await this.openEditor({ draftId: null, revision: null, processKey: content.processId,
        name: content.name || content.processId }, content.bpmn, []);
    } catch {
      // errore già mostrato dal servizio
    }
  }

  statusLabel(p: IBpmnProcessSummary): string {
    if (p.draftId) return 'bpmn.ui.status.draft';
    switch (p.latestVersionStatus) {
      case 'PUBLISHED': return 'bpmn.ui.status.published';
      case 'PUBLISHING': return 'bpmn.ui.status.publishing';
      case 'FAILED': return 'bpmn.ui.status.failed';
      case 'UNPUBLISHED': return 'bpmn.ui.status.unpublished';
      default: return 'bpmn.ui.status.none';
    }
  }

  get publicationStatusKey(): string {
    return this.statusLabel({ latestVersionStatus: this.publishStatus } as IBpmnProcessSummary);
  }

  toggleNewForm(): void {
    this.showNewForm = !this.showNewForm;
    this.newKey = '';
    this.newName = '';
  }

  /** La chiave diventa l'id del processo BPMN: niente punti finali o doppi (stessa regola dell'engine). */
  get newFormValid(): boolean {
    const key = this.newKey.trim();
    return /^[A-Za-z][A-Za-z0-9_.-]{0,99}$/.test(key) && !key.endsWith('.') && !key.includes('..');
  }

  /** Numeri delle versioni ancora pubblicate («v4», «v4, v3»); «—» se nessuna. */
  publishedVersionsLabel(p: IBpmnProcessSummary): string {
    const list = p.publishedVersions ?? (p.latestPublishedVersion != null ? [p.latestPublishedVersion] : []);
    return list.length > 0 ? list.map(n => `v${n}`).join(', ') : '—';
  }

  versionStatusLabel(v: IBpmnProcessVersion): string {
    return this.statusLabel({ latestVersionStatus: v.status } as IBpmnProcessSummary);
  }

  toggleVersions(p: IBpmnProcessSummary): void {
    if (this.expandedKey === p.processKey) {
      this.expandedKey = null;
      return;
    }
    this.expandedKey = p.processKey;
    this.loadVersions(p.processKey);
  }

  private loadVersions(processKey: string): void {
    this.versionsLoading = true;
    this.versionRows = [];
    this.blockedUsage = null;
    this._http.versions(processKey).subscribe({
      next: list => {
        if (this.expandedKey !== processKey) return;
        this.versionRows = list.filter(v => v.status !== 'DRAFT');
        this.versionsLoading = false;
        this._cdr.markForCheck();
      },
      error: () => { this.versionsLoading = false; this._cdr.markForCheck(); }
    });
  }

  /**
   * Ritira una versione pubblicata. Prima legge chi la usa: se un workflow di un'entità o un'istanza attiva
   * la usa, il ritiro è bloccato e viene mostrato perché; altrimenti chiede conferma. Il server ripete i controlli.
   */
  async unpublish(v: IBpmnProcessVersion): Promise<void> {
    if (this.unpublishingId || this.republishingId || v.status !== 'PUBLISHED') return;
    this.blockedUsage = null;
    this.unpublishingId = v.id;
    this._cdr.markForCheck();
    try {
      const usage = await firstValueFrom(this._http.usage(v.id));
      if (usage.entityWorkflows.length > 0 || usage.activeInstances > 0) {
        this.blockedUsage = { id: v.id, usage };
        return;
      }
      if (!window.confirm(this._translate.instant('bpmn.ui.confirmUnpublish',
        { version: v.version, container: v.containerId }))) return;
      await firstValueFrom(this._http.unpublish(v.id));
      this._snackbarSrv.viewNotice('done', 'BPMN_PROCESS_UNPUBLISHED');
      const key = this.expandedKey;
      this.reloadList();
      if (key) {
        this.expandedKey = key;
        this.loadVersions(key);
      }
    } catch {
      // errore già mostrato dal servizio
    } finally {
      this.unpublishingId = null;
      this._cdr.markForCheck();
    }
  }

  /**
   * Ripubblica una versione con lo stesso numero e lo stesso container. Per una versione pubblicata il server
   * ricrea il container solo se manca su KIE; per una ritirata chiede conferma.
   */
  async republish(v: IBpmnProcessVersion): Promise<void> {
    if (this.republishingId || this.unpublishingId || (v.status !== 'PUBLISHED' && v.status !== 'UNPUBLISHED')) return;
    if (v.status === 'UNPUBLISHED' && !window.confirm(this._translate.instant('bpmn.ui.confirmRepublish',
      { version: v.version, container: v.containerId }))) return;
    this.blockedUsage = null;
    this.republishingId = v.id;
    this._cdr.markForCheck();
    try {
      const result = await firstValueFrom(this._http.republish(v.id));
      this._snackbarSrv.viewNotice('done', result.changed ? 'BPMN_PROCESS_REPUBLISHED' : 'BPMN_PROCESS_ALREADY_PUBLISHED');
      const key = this.expandedKey;
      this.reloadList();
      if (key) {
        this.expandedKey = key;
        this.loadVersions(key);
      }
    } catch {
      // errore già mostrato dal servizio
    } finally {
      this.republishingId = null;
      this._cdr.markForCheck();
    }
  }

  async createNew(): Promise<void> {
    if (!this.newFormValid) return;
    const key = this.newKey.trim();
    this.showNewForm = false;
    await this.openEditor({ draftId: null, revision: null, processKey: key, name: this.newName.trim() || key }, '');
  }

  async openProcess(p: IBpmnProcessSummary): Promise<void> {
    try {
      let version: IBpmnProcessVersion;
      if (p.draftId) {
        version = await firstValueFrom(this._http.get(p.draftId));
        await this.openEditor({ draftId: version.id, revision: version.revision, processKey: p.processKey,
          name: version.name }, version.bpmn ?? '', version.validationIssues ?? []);
      } else {
        // Nessuna bozza: la modifica parte dall'ultima versione e crea la bozza al primo salvataggio.
        const versions = await firstValueFrom(this._http.versions(p.processKey));
        const latest = versions.find(v => v.status !== 'DRAFT');
        if (!latest) return;
        version = await firstValueFrom(this._http.get(latest.id));
        await this.openEditor({ draftId: null, revision: null, processKey: p.processKey, name: version.name },
          version.bpmn ?? '', []);
      }
    } catch {
      // errore già mostrato dal servizio
    }
  }

  async backToList(): Promise<void> {
    if (this.publishing) return;
    if (this.dirty && !this.result && !window.confirm(this._translate.instant('bpmn.ui.confirmLeave'))) return;
    this.closeEditor();
    this.view = 'list';
    this.current = null;
    this.reloadList();
  }

  onNameInput(value: string): void {
    if (this.current) {
      this.current.name = value;
      this.dirty = true;
    }
  }

  async save(): Promise<boolean> {
    if (!this.editor || !this.current || this.saving || this.result) return false;
    this.saving = true;
    try {
      const bpmn = await this.editor.getContent();
      let svg: string | null;
      try {
        svg = (await this.editor.getPreview()) ?? null;
      } catch {
        this._snackbarSrv.viewNotice('error', 'BPMN_DIAGRAM_PREVIEW_MISSING');
        return false;
      }
      if (!svg?.trim()) {
        this._snackbarSrv.viewNotice('error', 'BPMN_DIAGRAM_PREVIEW_MISSING');
        return false;
      }
      const name = this.current.name.trim() || this.current.processKey;
      let created = false;
      if (!this.current.draftId) {
        const draft = await firstValueFrom(this._http.createDraft({ processKey: this.current.processKey, name, bpmn }));
        this.current.draftId = draft.id;
        this.current.revision = draft.revision;
        created = true;
      }
      const saved = await firstValueFrom(this._http.saveDraft(this.current.draftId, {
        name, bpmn, svg, revision: this.current.revision ?? undefined
      }));
      this.current.revision = saved.revision;
      clearTimeout(this.validationTimer);
      this.validationSequence++;
      this.editor.markAsSaved();
      this.dirty = false;
      this.issues = this.sortIssues(saved.validationIssues ?? []);
      void this.updateUnsupportedNodeHighlights(this.issues);
      this._snackbarSrv.viewNotice('done', created ? 'BPMN_PROCESS_CREATED' : 'BPMN_PROCESS_SAVED');
      return true;
    } catch (error) {
      if (typeof error !== 'string') {
        this._snackbarSrv.viewNotice('error', 'INTERNAL_SERVER_ERROR');
      }
      return false;
    } finally {
      this.saving = false;
      this._cdr.markForCheck();
    }
  }

  private async openEditor(current: NonNullable<BpmnEditorComponent['current']>, content: string,
                           issues: IBpmnIssue[] = []): Promise<void> {
    this.closeEditor();
    this.issues = this.sortIssues(issues);
    this.result = null;
    this.publishing = false;
    this.current = current;
    this.dirty = false;
    this.errorMessage = '';
    this.errorDetail = '';
    this.loading = true;
    this.view = 'editor';
    this._cdr.detectChanges();
    try {
      const frameWindow = await this.loadHostFrame();
      if (this.destroyed) return;
      const locale = (this._i18nSrv.getCurrentLocale() || 'it-IT').startsWith('en') ? 'en' : 'it-IT';
      const editor = await frameWindow.openEditor!(content, locale, () => {
        if (!this.destroyed) {
          this.errorMessage = 'bpmn.ui.editorLoadError';
          this._cdr.markForCheck();
        }
      });
      editor.subscribeToContentChanges(isDirty => {
        this.dirty = isDirty;
        this.scheduleValidation(editor);
        this._cdr.markForCheck();
      });
      this.editor = editor;
      await this.waitUntilReady(editor);
      await this.validateEditorContent(editor);
    } catch (error) {
      if (this.destroyed) return;
      this.errorMessage = 'bpmn.ui.editorLoadFailure';
      this.errorDetail = error instanceof Error && error.message.startsWith('bpmn.ui.errors.')
        ? this._translate.instant(error.message) : '';
    } finally {
      this.loading = false;
      this._cdr.markForCheck();
    }
  }

  get errorIssues(): IBpmnIssue[] {
    return this.issues.filter(i => i.severity !== 'WARNING');
  }

  get warningIssues(): IBpmnIssue[] {
    return this.issues.filter(i => i.severity === 'WARNING');
  }

  /** Parametri del messaggio tradotto: valori mancanti diventano testo vuoto, non «undefined». */
  issueParams(issue: IBpmnIssue): Record<string, string> {
    const p = issue.params ?? {};
    return {
      ...p,
      name: p['name'] ? `«${p['name']}»` : '',
      taskName: p['taskName'] ? ` (${p['taskName']})` : ''
    };
  }

  private sortIssues(issues: IBpmnIssue[]): IBpmnIssue[] {
    return [...issues].sort((a, b) => Number(b.severity !== 'WARNING') - Number(a.severity !== 'WARNING'));
  }

  isUnsupportedIssue(issue: IBpmnIssue): boolean {
    return issue.severity !== 'WARNING' && [
      'UNSUPPORTED_ELEMENT', 'UNSUPPORTED_EVENT_DEFINITION', 'UNSUPPORTED_LOOP'
    ].includes(issue.code);
  }

  focusIssue(issue: IBpmnIssue): void {
    if (issue.elementId && this.isUnsupportedIssue(issue)) {
      void this.editor?.canvas.centerNode(issue.elementId).catch(() => undefined);
    }
  }

  private scheduleValidation(editor: BpmnEditorApi): void {
    clearTimeout(this.validationTimer);
    this.validationTimer = setTimeout(() => void this.validateEditorContent(editor), 500);
  }

  private async validateEditorContent(editor: BpmnEditorApi): Promise<void> {
    const sequence = ++this.validationSequence;
    try {
      const bpmn = await editor.getContent();
      const issues = await firstValueFrom(this._http.validate(bpmn));
      if (this.destroyed || this.editor !== editor || sequence !== this.validationSequence) return;
      this.issues = this.sortIssues(issues ?? []);
      await this.updateUnsupportedNodeHighlights(this.issues);
      this._cdr.markForCheck();
    } catch {
      // Una modifica temporaneamente non valida non deve interrompere l'editor né mostrare errori HTTP a ogni battitura.
    }
  }

  private async updateUnsupportedNodeHighlights(issues: IBpmnIssue[]): Promise<void> {
    const editor = this.editor;
    if (!editor) return;
    const sequence = ++this.highlightSequence;
    try {
      const nodeIds = new Set(await editor.canvas.getNodeIds());
      if (sequence !== this.highlightSequence || editor !== this.editor) return;
      const unsupportedIds = new Set(issues.filter(i => this.isUnsupportedIssue(i) && i.elementId
        && nodeIds.has(i.elementId)).map(i => i.elementId!));

      for (const nodeId of [...this.highlightedNodeIds]) {
        if (unsupportedIds.has(nodeId)) continue;
        if (nodeIds.has(nodeId)) {
          await editor.canvas.applyState(nodeId, 'none');
        }
        this.highlightedNodeIds.delete(nodeId);
        if (sequence !== this.highlightSequence) return;
      }
      for (const nodeId of unsupportedIds) {
        if (sequence !== this.highlightSequence || editor !== this.editor) return;
        // Stato visuale del canvas, non una modifica al colore configurato nel BPMN.
        await editor.canvas.applyState(nodeId, 'invalid');
        this.highlightedNodeIds.add(nodeId);
      }
    } catch {
      // L'editor può ancora ricostruire il canvas mentre cambia il diagramma.
    }
  }

  /** Salva (se serve), blocca se ci sono errori, poi pubblica seguendo lo stato finché il server non conclude. */
  async publish(): Promise<void> {
    if (!this.current || this.publishing || this.saving || this.result) return;
    if (this.dirty || !this.current.draftId) {
      if (!(await this.save())) return;
    }
    if (this.errorIssues.length > 0) {
      this._snackbarSrv.viewNotice('error', 'BPMN_PROCESS_UNSUPPORTED_ELEMENTS');
      return;
    }
    const id = this.current.draftId;
    if (!id || !window.confirm(this._translate.instant('bpmn.ui.confirmPublish'))) return;
    this.publishing = true;
    this.publishFollowing = false;
    this.followingStatus = false;
    this.publishElapsed = 0;
    this.publishStatus = 'PUBLISHING';
    const started = Date.now();
    this.publishTimer = setInterval(() => {
      this.publishElapsed = Math.round((Date.now() - started) / 1000);
      if (!this.followingStatus) {
        firstValueFrom(this._http.statusQuiet(id)).then(v => { this.publishStatus = v.status; this._cdr.markForCheck(); })
          .catch(() => undefined);
      }
      this._cdr.markForCheck();
    }, 2000);
    try {
      this.result = await firstValueFrom(this._http.publish(id));
    } catch (error) {
      // Un codice dell'engine (es. pubblicazione già in corso) va mostrato; una risposta persa per
      // timeout di un proxy o connessione caduta no: il server prosegue e l'esito si legge dallo stato.
      const code = BpmnEditorComponent.engineErrorCode(error);
      if (code) this._snackbarSrv.viewNotice('error', code);
      this.followingStatus = true;
      this.publishFollowing = !code;
      this._cdr.markForCheck();
      this.result = await this.followPublication(id, started);
    } finally {
      clearInterval(this.publishTimer);
      this.publishing = false;
      this.followingStatus = false;
      this.publishFollowing = false;
      this._cdr.markForCheck();
    }
    if (this.result?.status === 'PUBLISHED') this._snackbarSrv.viewNotice('done', 'BPMN_PROCESS_PUBLISHED');
  }

  /** Codice di errore restituito dall'engine; null per errori di rete, proxy o gateway. */
  private static engineErrorCode(error: unknown): string | null {
    const body = error instanceof HttpErrorResponse ? error.error : null;
    return typeof body === 'string' && /^[A-Z][A-Z0-9_]+$/.test(body.trim()) ? body.trim() : null;
  }

  /**
   * Interroga lo stato finché la versione non è PUBLISHED o FAILED. Null se la pubblicazione non è
   * partita (versione ancora bozza) o se il limite scade: in quel caso l'esito resta leggibile dall'elenco.
   */
  private async followPublication(id: string, started: number): Promise<IBpmnProcessVersion | null> {
    while (!this.destroyed && Date.now() - started < BpmnEditorComponent.FOLLOW_LIMIT_MS) {
      try {
        const v = await firstValueFrom(this._http.statusQuiet(id));
        this.publishStatus = v.status;
        this._cdr.markForCheck();
        if (v.status === 'PUBLISHED' || v.status === 'FAILED') return v;
        if (v.status !== 'PUBLISHING') return null;
      } catch {
        // rete o proxy momentaneamente non raggiungibili: si riprova
      }
      await new Promise(resolve => setTimeout(resolve, 2000));
    }
    if (!this.destroyed) this._snackbarSrv.viewNotice('error', 'BPMN_PUBLICATION_STATUS_UNKNOWN');
    return null;
  }

  /** Oltre il limite di pubblicazione dell'engine (180 s) e il recupero automatico delle pubblicazioni interrotte. */
  private static readonly FOLLOW_LIMIT_MS = 10 * 60_000;

  /** L'editor accetta getContent solo a inizializzazione finita (può richiedere più di un minuto). */
  private async waitUntilReady(editor: BpmnEditorApi): Promise<void> {
    const deadline = Date.now() + 180_000;
    for (;;) {
      if (this.destroyed || this.editor !== editor) return;
      try {
        // Prima dell'inizializzazione la richiesta può restare sospesa: ogni tentativo ha un limite.
        await Promise.race([
          editor.getContent(),
          new Promise((_, reject) => setTimeout(() => reject(new Error('non pronto')), 3000))
        ]);
        return;
      } catch {
        if (Date.now() > deadline) throw new Error('bpmn.ui.errors.timeout');
        await new Promise(resolve => setTimeout(resolve, 1000));
      }
    }
  }

  private closeEditor(): void {
    clearTimeout(this.validationTimer);
    this.validationSequence++;
    this.highlightSequence++;
    this.editor?.close();
    this.editor = undefined;
    this.highlightedNodeIds.clear();
    this.frame?.remove();
    this.frame = undefined;
  }

  /** Carica la pagina che ospita l'editor in un iframe dello stesso sito, fuori da zone.js. */
  private loadHostFrame(): Promise<BpmnHostWindow> {
    const host = this.editorHost?.nativeElement;
    if (!host) return Promise.reject(new Error('bpmn.ui.errors.hostUnavailable'));
    return new Promise<BpmnHostWindow>((resolve, reject) => {
      const frame = document.createElement('iframe');
      frame.title = this._translate.instant('bpmn.ui.editorTitle');
      frame.className = 'bpmn-page__frame';
      frame.onload = () => {
        const win = frame.contentWindow as BpmnHostWindow | null;
        win?.openEditor ? resolve(win) : reject(new Error('bpmn.ui.errors.apiMissing'));
      };
      frame.onerror = () => reject(new Error('bpmn.ui.errors.resourceUnavailable'));
      frame.src = new URL('assets/vendor/kie-bpmn/host.html', document.baseURI).toString();
      host.appendChild(frame);
      this.frame = frame;
    });
  }
}
