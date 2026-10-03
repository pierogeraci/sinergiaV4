import {
  extractErrorBody,
  hasMultilingualText,
  LOGIN_GENERIC_ERROR_MESSAGE,
  LOGIN_INVALID_CREDENTIALS_MESSAGE,
  normalizeLoginError
} from './login-error.util';

describe('login-error.util', () => {

  describe('hasMultilingualText', () => {
    it('should accept an object with a non empty text for the current language', () => {
      expect(hasMultilingualText({it: 'Errore', en: 'Error'}, 'it')).toBeTrue();
    });

    it('should refuse null, arrays, strings and empty translations', () => {
      expect(hasMultilingualText(null, 'it')).toBeFalse();
      expect(hasMultilingualText(['it'], 'it')).toBeFalse();
      expect(hasMultilingualText('Errore', 'it')).toBeFalse();
      expect(hasMultilingualText({it: '  ', en: 'Error'}, 'it')).toBeFalse();
      expect(hasMultilingualText({en: 'Error'}, 'it')).toBeFalse();
    });
  });

  describe('extractErrorBody', () => {
    it('should return the body when it is already an object', () => {
      expect(extractErrorBody({error: {code: 401}})).toEqual({code: 401});
    });

    it('should parse a JSON string body', () => {
      expect(extractErrorBody({error: '{"code":401}'})).toEqual({code: 401});
    });

    it('should return null for empty, non JSON or non object bodies', () => {
      expect(extractErrorBody(null)).toBeNull();
      expect(extractErrorBody({})).toBeNull();
      expect(extractErrorBody({error: null})).toBeNull();
      expect(extractErrorBody({error: ''})).toBeNull();
      expect(extractErrorBody({error: '<html>500</html>'})).toBeNull();
      expect(extractErrorBody({error: '[1,2]'})).toBeNull();
    });
  });

  describe('normalizeLoginError', () => {
    it('should keep the multilingual message provided by the backend (401 structured)', () => {
      const err = {
        status: 401,
        error: {code: 401, messageMultilingual: {it: 'Credenziali non valide', en: 'Invalid credentials'}}
      };

      const result = normalizeLoginError(err, 'it');

      expect(result.code).toBe(401);
      expect(result.messageMultilingual.it).toBe('Credenziali non valide');
    });

    it('should fall back to the invalid credentials message on an empty 401', () => {
      const result = normalizeLoginError({status: 401, error: null}, 'it');

      expect(result.code).toBe(401);
      expect(result.messageMultilingual).toEqual(LOGIN_INVALID_CREDENTIALS_MESSAGE);
    });

    it('should fall back on a 401 whose body has a different shape', () => {
      const err = {status: 401, error: {message: 'java.lang.RuntimeException: invalid_grant'}};

      const result = normalizeLoginError(err, 'en');

      expect(result.code).toBe(401);
      expect(result.messageMultilingual.en).toBe(LOGIN_INVALID_CREDENTIALS_MESSAGE['en']);
    });

    it('should fall back when the multilingual message has no text for the current language', () => {
      const err = {status: 401, error: {messageMultilingual: {en: 'Invalid credentials'}}};

      const result = normalizeLoginError(err, 'it');

      expect(result.messageMultilingual.it).toBe(LOGIN_INVALID_CREDENTIALS_MESSAGE['it']);
    });

    it('should provide a text also for a language missing from the fallback message', () => {
      const result = normalizeLoginError({status: 401, error: null}, 'fr');

      expect(result.messageMultilingual['fr']).toBe(LOGIN_INVALID_CREDENTIALS_MESSAGE['en']);
    });

    it('should use the generic message for the other error codes', () => {
      const result = normalizeLoginError({status: 500, error: null}, 'it');

      expect(result.code).toBe(500);
      expect(result.messageMultilingual).toEqual(LOGIN_GENERIC_ERROR_MESSAGE);
    });

    it('should prefer the code declared by the backend over the http status', () => {
      const err = {status: 400, error: {code: 400001, messageMultilingual: {it: 'Password errata', en: 'Wrong password'}}};

      expect(normalizeLoginError(err, 'it').code).toBe(400001);
    });

    it('should keep the 403 and 409 codes coming from the http status', () => {
      expect(normalizeLoginError({status: 403, error: null}, 'it').code).toBe(403);
      expect(normalizeLoginError({status: 409, error: null}, 'it').code).toBe(409);
    });

    it('should not lose the other fields of the backend payload', () => {
      const err = {status: 403, error: {code: 403, data: {userId: 12}, timestamp: '2026-01-01T00:00:00Z'}};

      const result = normalizeLoginError(err, 'it');

      expect(result['data']).toEqual({userId: 12});
      expect(result['timestamp']).toBe('2026-01-01T00:00:00Z');
    });

    it('should never leave the code undefined, even without status', () => {
      expect(normalizeLoginError({}, 'it').code).toBe(500);
      expect(normalizeLoginError(null, 'it').code).toBe(500);
    });
  });
});
