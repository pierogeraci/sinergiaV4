import {CdkOverlayOrigin, OverlayRef} from '@angular/cdk/overlay';
import {ElementRef, Injectable} from '@angular/core';

// services
import {SinergiaWindowOnresizeService} from '../services/sinergia-window-onresize.service';

// ext lib
import {Observable, Subject, Subscription} from 'rxjs';

/**
 * Contain/manage overlay panel ref
 */
@Injectable()
export class OverlayPanelRef {
  // manage after close event
  afterCloseEvent: Subject<string>;
  // onresize event subscription
  onResizeSubscription: Subscription;

  /**
   * @constructor
   * @param {OverlayRef} _overlayRef - Overlay Panel Reference
   * @param {CdkOverlayOrigin} _overlayOrigin - Overlay Panel Reference
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv - Window resize event
   */
  constructor(private _overlayRef: OverlayRef,
              private _overlayOrigin: CdkOverlayOrigin,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService) {

    this.afterCloseEvent = new Subject<string>();

    this._overlayRef.backdropClick()
      .subscribe(_ => {
        this.close();
      });

  }

  /**
   * Init update of the resize of the panel
   * @param overlayRef
   * @param elemRef
   */
  initUpdateSize(overlayRef, elemRef): void {
    this.updateSize(overlayRef, elemRef);

    this.onResizeSubscription =
      this._zWindowOnResizeSrv.getWindowOnResize$()
        .subscribe(responce => {
          this.updateSize(overlayRef, elemRef);
        });
  }

  /**
   * Returns overlayRef value
   * @returns {OverlayRef}
   */
  getOverlayReg(): OverlayRef {
    return this._overlayRef;
  }

  /**
   *
   * @returns {Observable<string>}
   */
  afterClosed(): Observable<string> {
    return this.afterCloseEvent.asObservable();
  }

  /**
   * Close overlay panel
   * @param {any} parameter
   */
  close(parameter?: any): void {
    this._overlayRef.dispose();

    // generate event
    if(!parameter) {
      this.afterCloseEvent.next('noop');
    } else {
      this.afterCloseEvent.next(parameter);
    }
    this.afterCloseEvent.complete();

    this.onResizeSubscription.unsubscribe();
  }

  /**
   * Update overlay panel size
   * @param {OverlayRef} overlayRef
   * @param {ElementRef} elementRef
   */
  updateSize(overlayRef: OverlayRef, elementRef: ElementRef): void {
    let width = elementRef.nativeElement.offsetWidth;
    overlayRef.updateSize({ width });
    overlayRef.updatePosition();
  }
}
