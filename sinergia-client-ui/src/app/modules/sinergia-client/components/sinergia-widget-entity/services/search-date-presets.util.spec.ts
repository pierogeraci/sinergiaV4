import { buildDatePresetFilters, startOfDayAgo } from './search-date-presets.util';

/**
 * Unit tests for DST-safe date preset utilities.
 *
 * These tests verify that:
 *  - startOfDayAgo() always returns midnight of the correct calendar day
 *    (using setDate(), not fixed-ms arithmetic, so DST transitions are handled correctly).
 *  - buildDatePresetFilters() emits the right operationType/logicalCondition pairs
 *    for TODAY, YESTERDAY and LASTWEEK.
 *  - The ISO-8601 values produced are valid and round-trip back to the same Date.
 */
describe('search-date-presets.util', () => {

  // -------------------------------------------------------------------------
  // startOfDayAgo
  // -------------------------------------------------------------------------

  describe('startOfDayAgo', () => {

    it('startOfDayAgo(0) returns midnight of today (local)', () => {
      const result = startOfDayAgo(0);
      const now = new Date();
      expect(result.getFullYear()).toBe(now.getFullYear());
      expect(result.getMonth()).toBe(now.getMonth());
      expect(result.getDate()).toBe(now.getDate());
      expect(result.getHours()).toBe(0);
      expect(result.getMinutes()).toBe(0);
      expect(result.getSeconds()).toBe(0);
      expect(result.getMilliseconds()).toBe(0);
    });

    it('startOfDayAgo(1) returns midnight of yesterday (local)', () => {
      const today = new Date();
      const expectedDate = today.getDate() - 1; // simple for most days; DST boundary handled by setDate()
      const result = startOfDayAgo(1);
      // Build expected "yesterday" the same calendar-safe way
      const expected = new Date();
      expected.setHours(0, 0, 0, 0);
      expected.setDate(expected.getDate() - 1);
      expect(result.getTime()).toBe(expected.getTime());
    });

    it('startOfDayAgo(7) returns midnight 7 calendar days ago', () => {
      const expected = new Date();
      expected.setHours(0, 0, 0, 0);
      expected.setDate(expected.getDate() - 7);
      const result = startOfDayAgo(7);
      expect(result.getTime()).toBe(expected.getTime());
    });

    it('startOfDayAgo(0) is strictly before startOfDayAgo(-1) (tomorrow)', () => {
      const today     = startOfDayAgo(0);
      const tomorrow  = startOfDayAgo(-1);
      expect(today.getTime()).toBeLessThan(tomorrow.getTime());
    });

    it('startOfDayAgo(1) < startOfDayAgo(0) (yesterday before today)', () => {
      const yesterday = startOfDayAgo(1);
      const today     = startOfDayAgo(0);
      expect(yesterday.getTime()).toBeLessThan(today.getTime());
    });

    it('startOfDayAgo(7) < startOfDayAgo(0) (a week ago before today)', () => {
      const weekAgo = startOfDayAgo(7);
      const today   = startOfDayAgo(0);
      expect(weekAgo.getTime()).toBeLessThan(today.getTime());
    });

    it('result is always at local midnight (hours/min/sec/ms all zero)', () => {
      for (const days of [0, 1, 2, 7, 30]) {
        const d = startOfDayAgo(days);
        expect(d.getHours()).withContext(`days=${days} hours`).toBe(0);
        expect(d.getMinutes()).withContext(`days=${days} minutes`).toBe(0);
        expect(d.getSeconds()).withContext(`days=${days} seconds`).toBe(0);
        expect(d.getMilliseconds()).withContext(`days=${days} ms`).toBe(0);
      }
    });

    it('produces a valid ISO-8601 string via toISOString()', () => {
      const iso = startOfDayAgo(0).toISOString();
      // e.g. "2026-08-17T22:00:00.000Z" (UTC offset of local midnight)
      expect(iso).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z$/);
    });

    /**
     * DST-safety property: the difference between consecutive days must be
     * either 23, 24 or 25 hours (not exactly always 24 h due to DST).
     * Using fixed-ms arithmetic (+86400000) would be wrong on DST boundaries.
     */
    it('consecutive days differ by 23–25 h (DST-safe arithmetic)', () => {
      for (let d = 0; d < 7; d++) {
        const older  = startOfDayAgo(d + 1).getTime();
        const newer  = startOfDayAgo(d).getTime();
        const diffMs = newer - older;
        const diffH  = diffMs / 3_600_000;
        expect(diffH).withContext(`days ${d}→${d + 1}`).toBeGreaterThanOrEqual(23);
        expect(diffH).withContext(`days ${d}→${d + 1}`).toBeLessThanOrEqual(25);
      }
    });
  });

  // -------------------------------------------------------------------------
  // buildDatePresetFilters
  // -------------------------------------------------------------------------

  describe('buildDatePresetFilters', () => {

    it('TODAY → single GTE filter on the requested field', () => {
      const filters = buildDatePresetFilters('TODAY', 'creationDate');
      expect(filters.length).toBe(1);
      expect(filters[0].operationType).toBe('GTE');
      expect(filters[0].logicalCondition).toBe('AND');
      expect(filters[0].fieldName).toBe('creationDate');
    });

    it('TODAY → value is ISO-8601 string for start of today', () => {
      const before = startOfDayAgo(0).toISOString();
      const filters = buildDatePresetFilters('TODAY', 'creationDate');
      const after   = startOfDayAgo(0).toISOString();
      // Value must be between before and after (within the same millisecond window)
      expect(filters[0].value >= before).toBeTrue();
      expect(filters[0].value <= after).toBeTrue();
    });

    it('YESTERDAY → two filters: GTE(startOfYesterday) and LT(startOfToday)', () => {
      const filters = buildDatePresetFilters('YESTERDAY', 'modificationDate');
      expect(filters.length).toBe(2);
      const gte = filters.find(f => f.operationType === 'GTE');
      const lt  = filters.find(f => f.operationType === 'LT');
      expect(gte).toBeDefined();
      expect(lt).toBeDefined();
      expect(gte!.logicalCondition).toBe('AND');
      expect(lt!.logicalCondition).toBe('AND');
      expect(gte!.fieldName).toBe('modificationDate');
      expect(lt!.fieldName).toBe('modificationDate');
    });

    it('YESTERDAY GTE < LT (yesterday start before today start)', () => {
      const filters = buildDatePresetFilters('YESTERDAY', 'creationDate');
      const gteVal = new Date(filters.find(f => f.operationType === 'GTE')!.value).getTime();
      const ltVal  = new Date(filters.find(f => f.operationType === 'LT')!.value).getTime();
      expect(gteVal).toBeLessThan(ltVal);
    });

    it('YESTERDAY LT value equals TODAY GTE value (ranges are contiguous)', () => {
      const yesterday = buildDatePresetFilters('YESTERDAY', 'creationDate');
      const today     = buildDatePresetFilters('TODAY',     'creationDate');
      const ltVal  = yesterday.find(f => f.operationType === 'LT')!.value;
      const gteVal = today.find(f => f.operationType === 'GTE')!.value;
      // Both computed from startOfDayAgo(0) – may differ by <1 ms if test crosses midnight
      // so we allow a 1000 ms window
      const diff = Math.abs(new Date(ltVal).getTime() - new Date(gteVal).getTime());
      expect(diff).toBeLessThanOrEqual(1000);
    });

    it('LASTWEEK → single GTE filter', () => {
      const filters = buildDatePresetFilters('LASTWEEK', 'creationDate');
      expect(filters.length).toBe(1);
      expect(filters[0].operationType).toBe('GTE');
      expect(filters[0].logicalCondition).toBe('AND');
    });

    it('LASTWEEK GTE < TODAY GTE (7 days ago is before today)', () => {
      const lastWeek = buildDatePresetFilters('LASTWEEK', 'creationDate');
      const today    = buildDatePresetFilters('TODAY',    'creationDate');
      expect(new Date(lastWeek[0].value).getTime())
        .toBeLessThan(new Date(today[0].value).getTime());
    });

    it('all filters use logicalCondition AND', () => {
      for (const preset of ['TODAY', 'YESTERDAY', 'LASTWEEK'] as const) {
        const filters = buildDatePresetFilters(preset, 'creationDate');
        filters.forEach(f => expect(f.logicalCondition).withContext(preset).toBe('AND'));
      }
    });

    it('fieldName propagated correctly to all returned filters', () => {
      const field = 'modificationDate';
      for (const preset of ['TODAY', 'YESTERDAY', 'LASTWEEK'] as const) {
        const filters = buildDatePresetFilters(preset, field);
        filters.forEach(f => expect(f.fieldName).withContext(preset).toBe(field));
      }
    });

    it('value strings are valid ISO-8601 and parse back to a Date', () => {
      for (const preset of ['TODAY', 'YESTERDAY', 'LASTWEEK'] as const) {
        const filters = buildDatePresetFilters(preset, 'creationDate');
        filters.forEach(f => {
          const d = new Date(f.value);
          expect(isNaN(d.getTime())).withContext(`${preset} value='${f.value}'`).toBeFalse();
        });
      }
    });
  });
});
