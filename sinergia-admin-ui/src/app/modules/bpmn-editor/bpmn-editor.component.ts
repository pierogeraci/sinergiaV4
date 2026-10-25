import { ChangeDetectorRef, Component, ElementRef, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TranslateModule } from '@ngx-translate/core';
import { firstValueFrom } from 'rxjs';

import { HttpBpmnProcessService } from './services/http-bpmn-process.service';
import { SnackbarService } from '../shared/components/widget-snackbar/services/snackbar.service';
import { IBpmnProcessSummary, IBpmnProcessVersion } from './models/bpmn-process';

interface BpmnEditorApi {
  close(): void;
  getContent(): Promise<string>;
  getPreview(): Promise<string | undefined>;
  markAsSaved(): void;
  subscribeToContentChanges(callback: (isDirty: boolean) => void): (isDirty: boolean) => void;
}

interface BpmnHostWindow extends Window {
  openEditor?: (initialContent: string, onError: () => void) => BpmnEditorApi;
}

/** Elenco dei processi, creazione e apertura di una bozza nell'editor, salvataggio con controllo di revisione. */
@Component({
  selector: 'app-bpmn-editor',
  standalone: true,
  imports: [CommonModule, TranslateModule],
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

  // editor
  view: 'list' | 'editor' = 'list';
  loading = false;
  saving = false;
  errorMessage = '';
  dirty = false;
  current: { draftId: string | null; revision: number | null; processKey: string; name: string } | null = null;
  private editor?: BpmnEditorApi;
  private frame?: HTMLIFrameElement;
  private destroyed = false;

  constructor(private _http: HttpBpmnProcessService,
              private _snackbarSrv: SnackbarService,
              private _cdr: ChangeDetectorRef) {}

  ngOnInit(): void {
    this.reloadList();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.closeEditor();
  }

  reloadList(): void {
    this.listLoading = true;
    this._http.list().subscribe({
      next: list => { this.processes = list; this.listLoading = false; },
      error: () => { this.listLoading = false; }
    });
  }

  statusLabel(p: IBpmnProcessSummary): string {
    if (p.draftId) return 'Bozza';
    switch (p.latestVersionStatus) {
      case 'PUBLISHED': return 'Pubblicata';
      case 'PUBLISHING': return 'In pubblicazione';
      case 'FAILED': return 'Pubblicazione fallita';
      default: return '—';
    }
  }

  toggleNewForm(): void {
    this.showNewForm = !this.showNewForm;
    this.newKey = '';
    this.newName = '';
  }

  get newFormValid(): boolean {
    return /^[A-Za-z][A-Za-z0-9_.-]{0,99}$/.test(this.newKey.trim());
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
          name: version.name }, version.bpmn ?? '');
      } else {
        // Nessuna bozza: la modifica parte dall'ultima versione e crea la bozza al primo salvataggio.
        const versions = await firstValueFrom(this._http.versions(p.processKey));
        const latest = versions.find(v => v.status !== 'DRAFT');
        if (!latest) return;
        version = await firstValueFrom(this._http.get(latest.id));
        await this.openEditor({ draftId: null, revision: null, processKey: p.processKey, name: version.name },
          version.bpmn ?? '');
      }
    } catch {
      // errore già mostrato dal servizio
    }
  }

  async backToList(): Promise<void> {
    if (this.dirty && !window.confirm('Ci sono modifiche non salvate. Uscire dall’editor?')) return;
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

  async save(): Promise<void> {
    if (!this.editor || !this.current || this.saving) return;
    this.saving = true;
    try {
      const bpmn = await this.editor.getContent();
      const svg = (await this.editor.getPreview()) ?? null;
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
      this.editor.markAsSaved();
      this.dirty = false;
      this._snackbarSrv.viewNotice('done', created ? 'BPMN_PROCESS_CREATED' : 'BPMN_PROCESS_SAVED');
    } catch (error) {
      if (typeof error !== 'string') {
        this._snackbarSrv.viewNotice('error', 'INTERNAL_SERVER_ERROR');
      }
    } finally {
      this.saving = false;
      this._cdr.markForCheck();
    }
  }

  private async openEditor(current: NonNullable<BpmnEditorComponent['current']>, content: string): Promise<void> {
    this.closeEditor();
    this.current = current;
    this.dirty = false;
    this.errorMessage = '';
    this.loading = true;
    this.view = 'editor';
    this._cdr.detectChanges();
    try {
      const frameWindow = await this.loadHostFrame();
      if (this.destroyed) return;
      const editor = frameWindow.openEditor!(content, () => {
        if (!this.destroyed) {
          this.errorMessage = 'L’editor ha segnalato un errore durante il caricamento.';
          this._cdr.markForCheck();
        }
      });
      editor.subscribeToContentChanges(isDirty => {
        this.dirty = isDirty;
        this._cdr.markForCheck();
      });
      this.editor = editor;
      await this.waitUntilReady(editor);
    } catch (error) {
      if (this.destroyed) return;
      this.errorMessage = error instanceof Error
        ? `Impossibile caricare l’editor BPMN: ${error.message}`
        : 'Impossibile caricare l’editor BPMN.';
    } finally {
      this.loading = false;
      this._cdr.markForCheck();
    }
  }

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
        if (Date.now() > deadline) throw new Error('inizializzazione troppo lunga.');
        await new Promise(resolve => setTimeout(resolve, 1000));
      }
    }
  }

  private closeEditor(): void {
    this.editor?.close();
    this.editor = undefined;
    this.frame?.remove();
    this.frame = undefined;
  }

  /** Carica la pagina che ospita l'editor in un iframe dello stesso sito, fuori da zone.js. */
  private loadHostFrame(): Promise<BpmnHostWindow> {
    const host = this.editorHost?.nativeElement;
    if (!host) return Promise.reject(new Error('contenitore non disponibile.'));
    return new Promise<BpmnHostWindow>((resolve, reject) => {
      const frame = document.createElement('iframe');
      frame.title = 'Editor diagrammi BPMN';
      frame.className = 'bpmn-page__frame';
      frame.onload = () => {
        const win = frame.contentWindow as BpmnHostWindow | null;
        win?.openEditor ? resolve(win) : reject(new Error('Il pacchetto caricato non espone l’API BPMN prevista.'));
      };
      frame.onerror = () => reject(new Error('Risorsa editor non raggiungibile.'));
      frame.src = new URL('assets/vendor/kie-bpmn/host.html', document.baseURI).toString();
      host.appendChild(frame);
      this.frame = frame;
    });
  }
}
