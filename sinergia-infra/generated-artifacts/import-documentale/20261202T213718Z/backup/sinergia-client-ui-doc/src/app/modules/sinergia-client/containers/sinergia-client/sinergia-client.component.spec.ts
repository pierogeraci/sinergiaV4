import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaClientComponent } from './sinergia-client.component';

describe('UserAppComponent', () => {
  let component: SinergiaClientComponent;
  let fixture: ComponentFixture<SinergiaClientComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ SinergiaClientComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaClientComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
