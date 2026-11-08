import {ComponentRef, ElementRef, Injectable, Injector} from '@angular/core';
import {CdkOverlayOrigin, Overlay, OverlayConfig, OverlayRef} from '@angular/cdk/overlay';
import {ComponentPortal} from '@angular/cdk/portal';

// models
import {OverlayPanelRef} from '../models/overlay-panel-ref';
import {OVERLAY_DEFAULT_CONFIG, OVERLAY_PANEL_DATA} from '../config/config';

// services
import {SinergiaWindowOnresizeService} from './sinergia-window-onresize.service';

@Injectable()
export class SinergiaOverlayService {

  /**
   * @constructor
   * @param {Injector} _injector
   * @param {Overlay} _overlay
   * @param {SinergiaWindowOnresizeService} _zWindowOnResizeSrv
   */
  constructor(private _injector: Injector,
              private _overlay: Overlay,
              private _zWindowOnResizeSrv: SinergiaWindowOnresizeService) { }

  /**
   * Open panel
   * @param {CdkOverlayOrigin} overlayOrigin
   * @param {any} componentPortal - component to attach
   * @param {OverlayConfig} config
   * @param {any} data
   */
  open(overlayOrigin: CdkOverlayOrigin, componentPortal: any, config: OverlayConfig = {}, data: any = {}): OverlayPanelRef {
    // Override default configuration
    const overlayPanelConfig = { ...OVERLAY_DEFAULT_CONFIG, ...config};

    // create an OverlayRef which is a PortalHost
    const overlayRef = this._createOverlay(overlayOrigin, overlayPanelConfig);

    // Instantiate remote control
    let dialogRef = new OverlayPanelRef(overlayRef, overlayOrigin, this._zWindowOnResizeSrv);

    // attach content to pannel
    const overlayComponent = this._attachDialogContainer(dialogRef, componentPortal, data);
    // overlayComponent can be used for @Input !!!

    // init update panel width size
    dialogRef.initUpdateSize(overlayRef, overlayOrigin.elementRef);

    return dialogRef;
  }

  ngOnDestroy() { }

  /**
   * Create overlay
   * @param {CdkOverlayOrigin} overlayOrigin
   * @param {OverlayConfig} config
   * @returns {OverlayRef} Return panel ref
   * @private
   */
  private _createOverlay(overlayOrigin: CdkOverlayOrigin, config: OverlayConfig): OverlayRef {
    // get config
    const overlayConfig = this._getOverlayConfig(overlayOrigin, config);
    // create overlay by config
    return this._overlay.create(overlayConfig);
  }

  /**
   * Create OverlayConfig
   * @param {CdkOverlayOrigin} overlayOrigin
   * @param {OverlayConfig} config
   * @returns {OverlayConfig} - Overlay Config
   * @private
   */
  private _getOverlayConfig(overlayOrigin: CdkOverlayOrigin, config: OverlayConfig): OverlayConfig {
    const positionStrategy =
      this._overlay.position()
        .flexibleConnectedTo(overlayOrigin.elementRef)
        .withFlexibleDimensions(true)
        .withPositions([
          {
            originX: 'start',
            originY: 'bottom',
            overlayX: 'start',
            overlayY: 'top',
          }]);

    return new OverlayConfig({ hasBackdrop: config.hasBackdrop,
                              backdropClass: config.backdropClass,
                              panelClass: config.panelClass,
                              scrollStrategy: this._overlay.scrollStrategies.block(),
                              positionStrategy
                            });
  }

  /**
   * Create ComponentPortal for overlay content component
   * @param {OverlayPanelRef} dialogRef
   * @param {any} componentPortal
   * @param {any} data
   * @returns {any} Container ref instance
   * @private
   */
  private _attachDialogContainer(dialogRef: OverlayPanelRef, componentPortal: any, data: any): any {
    const injector = this.createInjector(data, dialogRef);

    const containerPortal = new ComponentPortal(componentPortal, null, injector);
    const containerRef: ComponentRef<any> = dialogRef.getOverlayReg().attach(containerPortal);
    return containerRef.instance;
  }

  /**
   * Create custom DI
   * @param {any} data
   * @param {OverlayPanelRef} dialogRef
   * @returns {Injector} custom injector
   * @private
   */
  private createInjector(data: any, dialogRef: OverlayPanelRef): Injector {
    return Injector.create({providers: [{provide: OVERLAY_PANEL_DATA, useValue: data}, {provide: OverlayPanelRef, useValue: dialogRef}]});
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
