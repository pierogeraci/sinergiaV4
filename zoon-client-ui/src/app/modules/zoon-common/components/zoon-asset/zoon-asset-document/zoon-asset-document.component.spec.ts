import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {ZoonAssetDocumentComponent} from "./zoon-asset-document.component";

describe('ZoonItemAssetDocument2Component', () => {
  let component: ZoonAssetDocumentComponent;
  let fixture: ComponentFixture<ZoonAssetDocumentComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonAssetDocumentComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAssetDocumentComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
