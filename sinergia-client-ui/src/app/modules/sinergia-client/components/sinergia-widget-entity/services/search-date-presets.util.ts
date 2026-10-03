/**
 * DST-safe date-preset utilities for the search filter builder.
 *
 * Uses setDate() (calendar-boundary arithmetic) instead of fixed-ms offsets so
 * that days crossing a DST transition (spring-forward / fall-back) are computed
 * correctly.  For example, "yesterday" on the spring-forward day has 23 h, not 24 h;
 * setDate()-based arithmetic always returns the right calendar boundary regardless.
 */

/**
 * Returns the Date representing midnight (00:00:00.000 local time) of the day
 * that is {@code days} calendar days ago.
 *
 * Examples:
 *   startOfDayAgo(0) → start of today
 *   startOfDayAgo(1) → start of yesterday
 *   startOfDayAgo(7) → start of 7 days ago
 */
export function startOfDayAgo(days: number): Date {
  const d = new Date();
  d.setHours(0, 0, 0, 0);
  d.setDate(d.getDate() - days);
  return d;
}

export interface DatePresetFilter {
  fieldName: string;
  operationType: 'GTE' | 'GT' | 'LT' | 'LTE';
  logicalCondition: 'AND';
  value: string; // ISO-8601
}

/**
 * Builds the SearchFilter(s) for the given date preset on the given field.
 * Returns an array because YESTERDAY requires two filters (GTE + LT).
 */
export function buildDatePresetFilters(
  preset: 'TODAY' | 'YESTERDAY' | 'LASTWEEK',
  fieldName: string
): DatePresetFilter[] {
  switch (preset) {
    case 'TODAY':
      return [{ fieldName, operationType: 'GTE', logicalCondition: 'AND', value: startOfDayAgo(0).toISOString() }];
    case 'YESTERDAY':
      return [
        { fieldName, operationType: 'GTE', logicalCondition: 'AND', value: startOfDayAgo(1).toISOString() },
        { fieldName, operationType: 'LT',  logicalCondition: 'AND', value: startOfDayAgo(0).toISOString() },
      ];
    case 'LASTWEEK':
      return [{ fieldName, operationType: 'GTE', logicalCondition: 'AND', value: startOfDayAgo(7).toISOString() }];
  }
}
