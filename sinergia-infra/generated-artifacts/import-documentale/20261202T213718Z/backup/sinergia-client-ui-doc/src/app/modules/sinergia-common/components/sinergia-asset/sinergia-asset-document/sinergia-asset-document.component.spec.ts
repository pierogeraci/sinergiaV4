import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import {SinergiaAssetDocumentComponent} from "./sinergia-asset-document.component";

describe('SinergiaItemAssetDocument2Component', () => {
  let component: SinergiaAssetDocumentComponent;
  let fixture: ComponentFixture<SinergiaAssetDocumentComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaAssetDocumentComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaAssetDocumentComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
