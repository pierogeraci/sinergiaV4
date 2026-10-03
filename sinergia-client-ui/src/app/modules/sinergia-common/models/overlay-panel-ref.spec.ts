import { OverlayPanelRef } from './overlay-panel-ref';
import { OverlayRef } from '@angular/cdk/overlay';

describe('OverlayPanelRef', () => {
  it('should create an instance', () => {
    const mockOverlayRef = jasmine.createSpyObj<OverlayRef>('OverlayRef', ['dispose', 'detach']);
    expect(new OverlayPanelRef(mockOverlayRef, null as any, null as any)).toBeTruthy();
  });
});
