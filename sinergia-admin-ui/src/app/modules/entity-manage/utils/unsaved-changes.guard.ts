import {CanDeactivateFn} from '@angular/router';
import {Observable} from 'rxjs';

/** Componente che può avere modifiche non salvate e decide se lasciarlo. */
export interface HasUnsavedChanges {
  canDeactivate(): boolean | Observable<boolean>;
}

/**
 * Prima di lasciare la pagina chiede al componente se può essere abbandonato
 * (il componente mostra la conferma quando ha modifiche non salvate).
 */
export const unsavedChangesGuard: CanDeactivateFn<HasUnsavedChanges> =
  (component) => component?.canDeactivate ? component.canDeactivate() : true;
