import {map, Observable, of, switchMap} from 'rxjs';
import type {IEntity, IProperty} from './interfaces';

export interface EntityOpenPropertyStore {
  getEntity(id: string): Observable<IEntity>;
  saveChangesEntity(id: string, payload: IEntity): Observable<IEntity>;
}

/** Logica indipendente dai componenti Angular e dai relativi import circolari. */
export class EntityOpenPropertySelection {
  constructor(private entities: EntityOpenPropertyStore) {}

  static isEligible(property: Pick<IProperty, 'tableColumn' | 'multiple' | 'multipleLookup' | 'type' | 'structuredId' | 'systemProperty'>): boolean {
    return !!property.tableColumn && !property.multiple && !property.multipleLookup
      && !property.structuredId && !property.systemProperty
      && ['string', 'long', 'double', 'boolean', 'date', 'datetime'].includes(property.type?.toLowerCase());
  }

  /**
   * Il server rifiuta di eliminare o rendere inidoneo il campo scelto per Apri: una deselezione
   * va quindi salvata prima della proprietà. Restituisce gli identificativi correnti di entità e
   * proprietà, che cambiano quando l'entità viene versionata.
   */
  clearBeforePropertySave(entityId: string, originalName: string): Observable<{entityId: string, propertyId: string}> {
    return this.entities.getEntity(entityId).pipe(
      switchMap(entity => entity.openPropertyName !== originalName ? of(entity)
        : this.entities.saveChangesEntity(entity.id, {...entity, openPropertyName: ''})),
      map(entity => {
        const current = entity.properties?.find(p => !p.structuredId && p.propertyName === originalName);
        if (!current) throw new Error('Property is missing from the current entity configuration');
        return {entityId: entity.id, propertyId: current.id};
      })
    );
  }

  /**
   * Rilegge la versione restituita dal save della proprietà e conserva il DTO
   * completo: il save della sola scelta non deve perdere layout o permessi.
   */
  saveSelection(property: IProperty, originalName: string, selected: boolean): Observable<IProperty> {
    return this.entities.getEntity(property.entityId).pipe(
      switchMap(entity => {
        // Il server porta la scelta sul nuovo nome in caso di rinomina: va riconosciuto anche quello.
        const ownName = entity.openPropertyName === originalName
          || entity.openPropertyName === property.propertyName;
        const next = selected ? property.propertyName : ownName ? '' : (entity.openPropertyName || '');
        if ((entity.openPropertyName || '') === next) return of(entity);
        return this.entities.saveChangesEntity(entity.id, {...entity, openPropertyName: next});
      }),
      map(entity => {
        const current = entity.properties?.find(p => !p.structuredId && p.propertyName === property.propertyName);
        if (!current) throw new Error('Saved property is missing from the current entity configuration');
        return {...current, entityId: entity.id};
      })
    );
  }
}
