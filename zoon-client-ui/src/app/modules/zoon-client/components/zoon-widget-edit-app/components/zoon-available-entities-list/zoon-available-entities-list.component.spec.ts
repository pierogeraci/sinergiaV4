import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ZoonAvailableEntitiesListComponent } from './zoon-available-entities-list.component';

describe('ZoonAvailableEntitiesListComponent', () => {
  let component: ZoonAvailableEntitiesListComponent;
  let fixture: ComponentFixture<ZoonAvailableEntitiesListComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ ZoonAvailableEntitiesListComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(ZoonAvailableEntitiesListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
