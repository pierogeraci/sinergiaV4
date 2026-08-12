import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonClientComponent } from './zoon-client.component';

describe('UserAppComponent', () => {
  let component: ZoonClientComponent;
  let fixture: ComponentFixture<ZoonClientComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonClientComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonClientComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
