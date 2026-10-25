import { AfterViewInit, Component, ElementRef, OnDestroy, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';

interface BpmnEditorApi {
  close(): void;
}

interface BpmnEditorStandalone {
  Editor: {
    open(options: {
      container: Element;
      initialContent: Promise<string>;
      readOnly?: boolean;
      onError?: () => void;
    }): BpmnEditorApi;
  };
}

declare global {
  interface Window {
    bpmn?: BpmnEditorStandalone;
  }
}

@Component({
  selector: 'app-bpmn-editor',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './bpmn-editor.component.html',
  styleUrl: './bpmn-editor.component.scss'
})
export class BpmnEditorComponent implements AfterViewInit, OnDestroy {
  private static editorScriptPromise?: Promise<void>;

  @ViewChild('editorHost', { static: true }) editorHost!: ElementRef<HTMLDivElement>;

  loading = true;
  errorMessage = '';
  private editor?: BpmnEditorApi;
  private destroyed = false;

  ngAfterViewInit(): void {
    void this.openEditor();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.editor?.close();
  }

  private async openEditor(): Promise<void> {
    try {
      await this.loadEditorScript();
      if (this.destroyed) return;

      const editor = window.bpmn?.Editor?.open({
        container: this.editorHost.nativeElement,
        initialContent: Promise.resolve(''),
        readOnly: false,
        onError: () => {
          if (!this.destroyed) this.errorMessage = 'L’editor ha segnalato un errore durante il caricamento.';
        }
      });

      if (!editor) throw new Error('L’editor BPMN non è disponibile.');
      this.editor = editor;
      this.loading = false;
    } catch (error) {
      if (this.destroyed) return;
      this.loading = false;
      this.errorMessage = error instanceof Error
        ? `Impossibile caricare l’editor BPMN: ${error.message}`
        : 'Impossibile caricare l’editor BPMN.';
    }
  }

  private loadEditorScript(): Promise<void> {
    if (window.bpmn?.Editor?.open) return Promise.resolve();
    if (BpmnEditorComponent.editorScriptPromise) return BpmnEditorComponent.editorScriptPromise;

    BpmnEditorComponent.editorScriptPromise = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.dataset['bpmnEditor'] = '10.1.0';
      script.src = new URL('assets/vendor/kie-bpmn/index.js', document.baseURI).toString();
      script.onload = () => window.bpmn?.Editor?.open
        ? resolve()
        : reject(new Error('Il pacchetto caricato non espone l’API BPMN prevista.'));
      script.onerror = () => reject(new Error('Risorsa editor non raggiungibile.'));
      document.head.appendChild(script);
    });
    BpmnEditorComponent.editorScriptPromise = BpmnEditorComponent.editorScriptPromise.catch(error => {
      BpmnEditorComponent.editorScriptPromise = undefined;
      document.querySelector('script[data-bpmn-editor="10.1.0"]')?.remove();
      throw error;
    });
    return BpmnEditorComponent.editorScriptPromise;
  }
}
