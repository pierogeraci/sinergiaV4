import {firstValueFrom, isObservable, of} from 'rxjs';
import {HasUnsavedChanges, unsavedChangesGuard} from './unsaved-changes.guard';

describe('unsavedChangesGuard', () => {
  const run = (component: HasUnsavedChanges | null) =>
    unsavedChangesGuard(component as any, null as any, null as any, null as any);

  it('lascia uscire un componente senza modifiche', () => {
    expect(run({canDeactivate: () => true})).toBeTrue();
  });

  it('blocca l\'uscita se l\'utente non conferma', async () => {
    const result = run({canDeactivate: () => of(false)});
    expect(isObservable(result)).toBeTrue();
    expect(await firstValueFrom(result as any)).toBeFalse();
  });

  it('lascia uscire dopo la conferma', async () => {
    const result = run({canDeactivate: () => of(true)});
    expect(await firstValueFrom(result as any)).toBeTrue();
  });

  it('non blocca componenti senza controllo', () => {
    expect(run(null)).toBeTrue();
  });
});
