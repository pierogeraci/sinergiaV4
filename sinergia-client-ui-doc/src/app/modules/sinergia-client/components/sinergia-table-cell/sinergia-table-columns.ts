import {keyBy} from 'lodash';

// models
import {IComponentConfig, IEntityComponent, ITableConfig} from '../../../../models';

/**
 * Colonne di tabella di un'entità, come configurate sul server: le stesse regole usate dalla
 * lista dei risultati (sinergia-widget-entity) e dalle tabelle della pagina Cartelle.
 */

/**
 * Configurazione di tabella per nome di proprietà: solo i campi con
 * `entityComponentTableConfig.entityTableColumn === '1'`, nell'ordine restituito dal server.
 *
 * Il tipo di cella è quello di `entityComponentTableConfig` (come mostrare il dato in tabella),
 * non quello del widget del modulo; fa eccezione il `datePattern` dei campi data, che si trova
 * solo in `entityComponentWidget`.
 */
export function buildEntityTableConfig(entityComponentList: IEntityComponent[] | null | undefined): ITableConfig {
  return keyBy((entityComponentList || [])
    .filter(elem => !!elem?.entityComponentTableConfig && elem.entityComponentTableConfig.entityTableColumn === '1')
    .map(elem => {
      const prop = {name: elem.name} as any;
      if (elem.type === 'datetime') {
        if (elem.entityComponentWidget && (elem.entityComponentWidget as any).datePattern) {
          prop.datePattern = (elem.entityComponentWidget as any).datePattern;
        } else {
          prop.datePatter = null;
        }
      }
      // proprietà collegata: si mostra il campo indicato della proprietà correlata
      if (elem.idComponentRelated && !isNaN(elem.idComponentRelated as any)) {
        prop.componentRelatedName = elem.name;
        prop.name = (elem.entityComponentRelated as IEntityComponent).name;
      }
      return Object.assign(prop, elem.entityComponentTableConfig);
    }), 'name') as ITableConfig;
}

/** Nomi delle colonne visibili, nell'ordine della configurazione. */
export function visibleTableColumns(tableConfig: ITableConfig): string[] {
  return Object.values(tableConfig || {})
    .filter(elem => elem?.visible === '1')
    .map(elem => elem.name);
}

/** La colonna scelta come collegamento Apri (tipo link) è la prima colonna dati della lista. */
export function moveLinkColumnFirst(columns: string[], tableConfig: ITableConfig): string[] {
  const fixed = columns.filter(c => tableConfig?.[c]?.fixedPosition === 'start' && tableConfig[c].type !== 'link');
  const link = columns.find(c => tableConfig?.[c]?.type === 'link');
  if (!link) {
    return columns;
  }
  return [...fixed, link, ...columns.filter(c => c !== link && !fixed.includes(c))];
}

/**
 * Colonna Titolo cliccabile, usata quando un'entità non ha colonne visibili in tabella
 * (come le schede recenti della Home).
 */
export const TITLE_LINK_COLUMN: IComponentConfig = {
  id: null,
  name: 'title',
  labelMultilingual: {it: 'Titolo', en: 'Title'},
  hidden: '0',
  sortable: '0',
  fixedPosition: 'start',
  visible: '1',
  entityTableColumn: '1',
  searchable: '0',
  style: 'sinergia-col-lg',
  type: 'link',
  order: 1
};
