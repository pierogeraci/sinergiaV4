import { ComponentFixture, TestBed } from '@angular/core/testing';

import { WidgetFooterComponent } from './widget-footer.component';

describe('WidgetFooterComponent', () => {
  let component: WidgetFooterComponent;
  let fixture: ComponentFixture<WidgetFooterComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [WidgetFooterComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(WidgetFooterComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should show the copyright, open-source notice, and privacy policy link', () => {
    const footer = fixture.nativeElement.querySelector('footer');
    const privacyLink = footer.querySelector('a');

    expect(footer.textContent).toContain('footer.copyright');
    expect(footer.textContent).toContain('footer.functioning');
    expect(privacyLink.getAttribute('href')).toBe('https://www.csadocuments.com/privacy-policy/');
    expect(privacyLink.getAttribute('target')).toBe('_blank');
  });
});
