import { async, ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonListProfilesComponent } from './zoon-list-profiles.component';

describe('ZoonListProfilesComponent', () => {
  let component: ZoonListProfilesComponent;
  let fixture: ComponentFixture<ZoonListProfilesComponent>;

  beforeEach(async(() => {
    TestBed.configureTestingModule({
      declarations: [ ZoonListProfilesComponent ]
    })
    .compileComponents();
  }));

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonListProfilesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
