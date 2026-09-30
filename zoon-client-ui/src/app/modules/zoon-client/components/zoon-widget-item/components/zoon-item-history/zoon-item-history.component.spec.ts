import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonItemHistoryComponent } from './zoon-item-history.component';

describe('ZoonItemHistoryComponent', () => {
  let component: ZoonItemHistoryComponent;
  let fixture: ComponentFixture<ZoonItemHistoryComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonItemHistoryComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonItemHistoryComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
