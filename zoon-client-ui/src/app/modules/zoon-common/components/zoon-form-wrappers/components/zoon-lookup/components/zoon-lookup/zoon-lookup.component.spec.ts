import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonLookupComponent } from './zoon-lookup.component';

describe('ZoonLookupComponent', () => {
  let component: ZoonLookupComponent;
  let fixture: ComponentFixture<ZoonLookupComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonLookupComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonLookupComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
