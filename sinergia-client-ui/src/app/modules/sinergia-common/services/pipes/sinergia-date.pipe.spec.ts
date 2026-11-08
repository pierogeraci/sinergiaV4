// The root module must be loaded first: the pipe takes part in a circular
// import chain (root module -> feature module -> services -> pipe) and importing
// the pipe alone would evaluate those modules while it is still initialising.
import '../../../../sinergia.module';
import {SinergiaDatePipe} from './sinergia-date.pipe';

/**
 * Unit tests for SinergiaDatePipe.
 *
 * The asset version list receives `lastModified` as `dd/MM/yyyy` while the rest
 * of the platform sends ISO 8601 values. The pipe must render both, and must
 * return an empty string (never throw) for null/invalid values, because an
 * exception raised inside a template aborts change detection (NG02100).
 */
describe('SinergiaDatePipe', () => {

  let pipe: SinergiaDatePipe;

  const localeSrvStub: any = {
    getCurrentLocale: () => 'en-US',
    getCurrentLanguage: () => 'en'
  };

  const utilitiesSrvStub: any = {
    checkTimeNeedDate: (pattern: string) => !!pattern && /(^|\s)(L|l|LL|ll|LLL|lll|LLLL|llll)(\s|$)/.test(pattern),
    checkDPNeedTime: (pattern: string) => !!pattern && /(^|\s)(LT|LTS|LLL|lll|LLLL|llll)(\s|$)/.test(pattern)
  };

  beforeEach(() => {
    pipe = new SinergiaDatePipe(localeSrvStub, utilitiesSrvStub);
  });

  it('creates the pipe', () => {
    expect(pipe).toBeTruthy();
  });

  // ---------------------------------------------------------------------------
  // Angular pattern branch (datePattern === null)
  // ---------------------------------------------------------------------------

  it('renders a dd/MM/yyyy value coming from the asset versions endpoint', () => {
    const result = pipe.transform('30/08/2026', 'shortDate', null, 'lastModified');

    // en-US shortDate -> M/d/yy
    expect(result).toBe('8/30/26');
  });

  it('renders a dd/MM/yyyy value including the time part', () => {
    const result = pipe.transform('30/08/2026 14:35', 'shortDate', null, 'lastModified');

    expect(result).toBe('8/30/26');
  });

  it('keeps rendering ISO 8601 values', () => {
    const result = pipe.transform('2026-08-30T14:35:00', 'shortDate', null, 'creationDate');

    expect(result).toBe('8/30/26');
  });

  it('renders a Date instance', () => {
    const result = pipe.transform(new Date(2026, 7, 30), 'shortDate', null, 'creationDate');

    expect(result).toBe('8/30/26');
  });

  it('returns an empty string for null, undefined and empty values', () => {
    expect(pipe.transform(null, 'shortDate', null, 'lastModified')).toBe('');
    expect(pipe.transform(undefined, 'shortDate', null, 'lastModified')).toBe('');
    expect(pipe.transform('', 'shortDate', null, 'lastModified')).toBe('');
    expect(pipe.transform('   ', 'shortDate', null, 'lastModified')).toBe('');
  });

  it('returns an empty string for an invalid date instead of throwing', () => {
    expect(() => pipe.transform('not-a-date', 'shortDate', null, 'lastModified')).not.toThrow();
    expect(pipe.transform('not-a-date', 'shortDate', null, 'lastModified')).toBe('');
    expect(pipe.transform('32/13/2026', 'shortDate', null, 'lastModified')).toBe('');
  });

  it('does not throw when the Angular pattern is not a known alias', () => {
    expect(() => pipe.transform('30/08/2026', 'not-a-pattern', null, 'lastModified')).not.toThrow();
    expect(typeof pipe.transform('30/08/2026', 'not-a-pattern', null, 'lastModified')).toBe('string');
  });

  // ---------------------------------------------------------------------------
  // Moment pattern branch (datePattern configured in the Admin UI)
  // ---------------------------------------------------------------------------

  it('applies the configured Moment pattern to a dd/MM/yyyy value', () => {
    const result = pipe.transform('30/08/2026', 'shortDate', 'DD MMMM YYYY', 'lastModified');

    expect(result).toBe('30 August 2026');
  });

  it('prefixes the date when the configured pattern only renders the time', () => {
    const result = pipe.transform('2026-08-30T14:35:00', 'shortDate', 'LT', 'lastModified');

    // The date part must always be present for a datetime value.
    expect(result).toContain('2026');
    expect(result).toContain('2:35 PM');
  });

  it('returns an empty string for invalid values also with a Moment pattern', () => {
    expect(pipe.transform(null, 'shortDate', 'DD MMMM YYYY', 'lastModified')).toBe('');
    expect(pipe.transform('not-a-date', 'shortDate', 'DD MMMM YYYY', 'lastModified')).toBe('');
  });
});
