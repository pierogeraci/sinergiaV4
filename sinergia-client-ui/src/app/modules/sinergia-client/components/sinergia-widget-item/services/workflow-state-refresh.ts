import {EMPTY, Observable, timer} from 'rxjs';
import {catchError, exhaustMap, map, timeout} from 'rxjs/operators';
import {IItem} from '../../../../../models';

export interface WorkflowRefreshTarget {
  id: string;
  entityName: string;
  details: IItem;
}

/**
 * Refresh only workflow metadata: never replace the form or its unsaved values.
 * Capture the item and response generation; discard replies superseded by an
 * action, navigation or full detail load. exhaustMap prevents overlapping reads.
 */
export function workflowStateRefresh(
  current: () => WorkflowRefreshTarget | null,
  load: (id: string, entityName: string) => Observable<IItem>,
  failed: () => void,
  period = 5000
): Observable<void> {
  return timer(period, period).pipe(exhaustMap(() => {
    const context = current();
    if (!context) {
      return EMPTY;
    }
    // The component mutates its item object in place when applying an action.
    // Snapshot identity/details now, rather than retaining that mutable wrapper.
    const target = {...context};
    return load(target.id, target.entityName).pipe(timeout(15000), map(response => {
      const latest = current();
      if (!latest || latest.id !== target.id || latest.entityName !== target.entityName
          || latest.details !== target.details) {
        return;
      }
      target.details.data.workflow = response.data.workflow;
      target.details.workflowInstanceId = response.workflowInstanceId;
      target.details.workflowTaskId = response.workflowTaskId;
      target.details.workflowStateMultilingualLabel = response.workflowStateMultilingualLabel;
    }), catchError(() => {
      failed();
      // A failed read must not terminate subsequent refreshes.
      return EMPTY;
    }));
  }));
}
