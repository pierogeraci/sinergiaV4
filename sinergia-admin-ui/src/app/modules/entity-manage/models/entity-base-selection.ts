import {IEntity} from './interfaces';

/** The form initially holds an ID; selecting an option replaces it with an entity. */
export function entityBaseId(parent: string | IEntity | null | undefined): string | null {
  return typeof parent === 'string' ? parent : parent?.id ?? null;
}

/** Preserve the engine's explicit conflict detail across legacy string-wrapped hops. */
export function inheritanceConflictMessage(error: unknown): string | null {
  let current: any = error;
  let conflict = false;
  for (let depth = 0; depth < 12 && current != null; depth++) {
    if (typeof current === 'string') {
      try { current = JSON.parse(current); } catch {
        return conflict || current.includes("Conflitto nell'eredità") || current.includes('ciclo di eredità')
          ? current : null;
      }
    } else if (typeof current === 'object') {
      conflict ||= current.errorCode === 'ENTITY_INHERITANCE_CONFLICT'
        || current.code === 'ENTITY_INHERITANCE_CONFLICT';
      current = current.error ?? current.message;
    } else {
      return null;
    }
  }
  return null;
}
