import {HttpHeaders, HttpResponse} from '@angular/common/http';
import {Subject, of, throwError} from 'rxjs';

import {SinergiaAssetPreviewComponent} from './sinergia-asset-preview.component';
import {IItemAssetVesions} from '../../../../../../models';

/**
 * Unit tests for the asset preview.
 *
 * The component must render the original content of the selected version
 * (image or PDF), fall back to the server side thumbnail when the format is
 * not viewable, expose a download URL for browsers without a PDF viewer, and
 * release the temporary object URLs when the version changes or the component
 * is destroyed.
 */
describe('SinergiaAssetPreviewComponent', () => {

  let component: SinergiaAssetPreviewComponent;
  let assetHttpSrvStub: any;
  let createObjectUrlSpy: jasmine.Spy;
  let revokeObjectUrlSpy: jasmine.Spy;

  const buildVersion = (version: string, preview?: string): IItemAssetVesions => ({
    jcrUUID: 'asset-1',
    preview: preview as string,
    version,
    lastModifiedBy: 'admin',
    lastModified: '30/08/2026',
    originalFileName: `file-${version}.pdf`,
    restoredFrom: ''
  } as IItemAssetVesions);

  const buildResponse = (contentType: string, size: number = 10): HttpResponse<Blob> =>
    new HttpResponse<Blob>({
      body: new Blob([new Uint8Array(size)], {type: contentType}),
      headers: new HttpHeaders({'content-type': contentType})
    });

  beforeEach(() => {
    assetHttpSrvStub = {
      getPreviewAssetFile: jasmine.createSpy('getPreviewAssetFile').and.returnValue(of(buildResponse('application/pdf')))
    };

    createObjectUrlSpy = spyOn(window.URL, 'createObjectURL').and.returnValues('blob:first', 'blob:second', 'blob:third');
    revokeObjectUrlSpy = spyOn(window.URL, 'revokeObjectURL');

    component = new SinergiaAssetPreviewComponent(
      {} as any,
      {setViewHeaderApp: () => {}} as any,
      {getPropertySubject$: () => of(null)} as any,
      {getCurrentLanguage: () => 'it'} as any,
      {} as any,
      {back: () => {}} as any,
      assetHttpSrvStub,
      {bypassSecurityTrustResourceUrl: (url: string) => url} as any
    );

    component.assetConfig = {
      idAsset: 'item-1',
      permissions: {visible: true}
    } as any;
  });

  it('creates the component', () => {
    expect(component).toBeTruthy();
  });

  it('renders the original PDF content with an embedded viewer', () => {
    component.doChangeVersion(buildVersion('1.1'));

    expect(assetHttpSrvStub.getPreviewAssetFile).toHaveBeenCalledWith('item-1', '1.1');
    expect(component.previewKind).toBe('pdf');
    expect(component.pdfSrc).toBe('blob:first' as any);
    expect(component.pdfDownloadSrc).toBe('blob:first');
    expect(component.errorMessage).toBe('');
  });

  it('renders the original image content instead of the thumbnail', () => {
    assetHttpSrvStub.getPreviewAssetFile.and.returnValue(of(buildResponse('image/png')));

    component.doChangeVersion(buildVersion('1.0', '/9j/thumbnail'));

    expect(component.previewKind).toBe('image');
    expect(component.imageSrc).toBe('blob:first');
  });

  it('ignores the charset of the content type', () => {
    assetHttpSrvStub.getPreviewAssetFile.and.returnValue(of(buildResponse('application/pdf; charset=UTF-8')));

    component.doChangeVersion(buildVersion('1.0'));

    expect(component.previewKind).toBe('pdf');
  });

  it('falls back to the thumbnail when the format is not viewable', () => {
    assetHttpSrvStub.getPreviewAssetFile.and.returnValue(of(buildResponse('application/octet-stream')));

    component.doChangeVersion(buildVersion('1.0', '/9j/thumbnail'));

    expect(component.previewKind).toBe('thumbnail');
    expect(component.img).toBe('data:image/jpeg;base64,/9j/thumbnail');
    expect(component.errorMessage).toBe('');
  });

  it('shows the unsupported format message when there is no thumbnail', () => {
    assetHttpSrvStub.getPreviewAssetFile.and.returnValue(of(buildResponse('application/octet-stream')));

    component.doChangeVersion(buildVersion('1.0'));

    expect(component.previewKind).toBe('none');
    expect(component.errorMessage).toBeTruthy();
  });

  it('falls back to the thumbnail when the original file cannot be retrieved', () => {
    assetHttpSrvStub.getPreviewAssetFile.and.returnValue(throwError(() => new Error('boom')));

    component.doChangeVersion(buildVersion('1.0', '/9j/thumbnail'));

    expect(component.previewKind).toBe('thumbnail');
  });

  it('does not request the original content without the visibility permission', () => {
    component.assetConfig = {idAsset: 'item-1', permissions: {visible: false}} as any;

    component.doChangeVersion(buildVersion('1.0', '/9j/thumbnail'));

    expect(assetHttpSrvStub.getPreviewAssetFile).not.toHaveBeenCalled();
    expect(component.previewKind).toBe('thumbnail');
  });

  it('releases the previous object URL when the version changes', () => {
    component.doChangeVersion(buildVersion('1.1'));
    expect(component.pdfSrc).toBe('blob:first' as any);

    component.doChangeVersion(buildVersion('1.0'));

    expect(revokeObjectUrlSpy).toHaveBeenCalledWith('blob:first');
    expect(component.pdfSrc).toBe('blob:second' as any);
    expect(component.pdfDownloadSrc).toBe('blob:second');
  });

  it('discards the response of a superseded version', () => {
    const pendingResponse = new Subject<HttpResponse<Blob>>();
    assetHttpSrvStub.getPreviewAssetFile.and.returnValue(pendingResponse.asObservable());

    component.doChangeVersion(buildVersion('1.1'));

    // the user selects another version before the first response arrives
    assetHttpSrvStub.getPreviewAssetFile.and.returnValue(of(buildResponse('image/png')));
    component.doChangeVersion(buildVersion('1.0', '/9j/thumbnail'));

    pendingResponse.next(buildResponse('application/pdf'));
    pendingResponse.complete();

    expect(component.previewKind).toBe('image');
    expect(component.pdfSrc).toBeNull();
    expect(component.selected.version).toBe('1.0');
  });

  it('releases the object URL on destroy', () => {
    component.doChangeVersion(buildVersion('1.1'));

    component.ngOnDestroy();

    expect(revokeObjectUrlSpy).toHaveBeenCalledWith('blob:first');
    expect(component.pdfDownloadSrc).toBeNull();
    expect(createObjectUrlSpy).toHaveBeenCalled();
  });
});
