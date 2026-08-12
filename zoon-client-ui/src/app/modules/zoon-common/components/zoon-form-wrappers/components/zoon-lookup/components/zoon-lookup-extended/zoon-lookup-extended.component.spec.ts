import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonLookupExtendedComponent } from './zoon-lookup-extended.component';

describe('ZoonLookupExtendedComponent', () => {
  let component: ZoonLookupExtendedComponent;
  let fixture: ComponentFixture<ZoonLookupExtendedComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonLookupExtendedComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonLookupExtendedComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
