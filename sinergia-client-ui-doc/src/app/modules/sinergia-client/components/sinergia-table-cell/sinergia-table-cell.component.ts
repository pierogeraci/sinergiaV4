import {ChangeDetectionStrategy, Component, EventEmitter, Input, Output} from '@angular/core';

// services
import {SinergiaUtilitiesService} from '../../../sinergia-common/services/sinergia-utilities.service';

// models
import {IComponentConfig} from '../../../../models';

/**
 * Valore di un campo in una cella di tabella, secondo il tipo di colonna configurato sul server
 * (link, data, booleano, testo). Condiviso fra la lista dei risultati e la pagina Cartelle,
 * così le stesse colonne si leggono allo stesso modo.
 */
@Component({
  selector: 'sinergia-table-cell',
  templateUrl: './sinergia-table-cell.component.html',
  styleUrls: ['./sinergia-table-cell.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class SinergiaTableCellComponent {

  /** Configurazione della colonna (entityComponentTableConfig arricchita). */
  @Input() config: IComponentConfig;
  /** Valore del campo nell'item (item.data[nome]). */
  @Input() value: any;
  /** Colonna del tipo di entità: si mostra come chip. */
  @Input() chip = false;

  /** Clic sul collegamento Apri (colonne di tipo link). */
  @Output() open = new EventEmitter<void>();

  constructor(private _zUtilitiesSrv: SinergiaUtilitiesService) {
  }

  hasValue(): boolean {
    return this.value !== null && this.value !== undefined && this.value !== '';
  }

  /** Testo senza HTML, come nella lista dei risultati. */
  text(): string {
    const raw = this.config?.componentRelatedName
      ? this._zUtilitiesSrv.getObjValue(this.value, this.config.componentRelatedName)
      : this._zUtilitiesSrv.getObjValue(this.value);
    const value = typeof raw === 'string' ? raw : String(raw);
    const div = document.createElement('div');
    div.innerHTML = value;
    return div.innerText;
  }
}
