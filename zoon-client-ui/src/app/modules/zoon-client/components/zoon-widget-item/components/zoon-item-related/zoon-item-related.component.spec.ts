import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonItemRelatedComponent } from './zoon-item-related.component';

describe('ZoonItemRelatedComponent', () => {
  let component: ZoonItemRelatedComponent;
  let fixture: ComponentFixture<ZoonItemRelatedComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonItemRelatedComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemRelatedComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
