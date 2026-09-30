import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonItemAllrelatedComponent } from './zoon-item-allrelated.component';

describe('ZoonItemAllrelatedComponent', () => {
  let component: ZoonItemAllrelatedComponent;
  let fixture: ComponentFixture<ZoonItemAllrelatedComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonItemAllrelatedComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemAllrelatedComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
