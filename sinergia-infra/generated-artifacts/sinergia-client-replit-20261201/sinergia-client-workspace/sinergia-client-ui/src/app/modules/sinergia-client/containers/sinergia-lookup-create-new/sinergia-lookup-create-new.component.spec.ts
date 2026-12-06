import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SinergiaLookupCreateNewComponent } from './sinergia-lookup-create-new.component';

describe('SinergiaLookupCreateNewComponent', () => {
  let component: SinergiaLookupCreateNewComponent;
  let fixture: ComponentFixture<SinergiaLookupCreateNewComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      declarations: [ SinergiaLookupCreateNewComponent ]
    })
    .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(SinergiaLookupCreateNewComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
