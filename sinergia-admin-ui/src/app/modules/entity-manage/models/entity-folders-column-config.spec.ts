import {
  DEFAULT_FOLDERS_COLUMN_CONFIG,
  isValidFoldersColumnConfig,
  normalizeFoldersColumnConfig,
  serializeFoldersColumnConfig
} from './entity-folders-column-config';

describe('entity folders column configuration', () => {
  it('defaults absent legacy/new values to not visible but hideable', () => {
    expect(normalizeFoldersColumnConfig()).toEqual({visible: false, hidden: true});
    expect(normalizeFoldersColumnConfig(null)).toEqual(DEFAULT_FOLDERS_COLUMN_CONFIG);
  });

  it('preserves explicit false values while filling missing legacy properties', () => {
    expect(normalizeFoldersColumnConfig({visible: true, hidden: false}))
      .toEqual({visible: true, hidden: false});
    expect(normalizeFoldersColumnConfig({visible: false, hidden: false}))
      .toEqual({visible: false, hidden: false});
    expect(normalizeFoldersColumnConfig({visible: true}))
      .toEqual({visible: true, hidden: true});
  });

  it('serializes both configuration properties without dropping false', () => {
    expect(serializeFoldersColumnConfig({visible: true, hidden: false}))
      .toEqual({visible: true, hidden: false});
    expect(serializeFoldersColumnConfig({visible: false, hidden: true}))
      .toEqual({visible: false, hidden: true});
  });

  it('accepts the three supported states and rejects hidden but non-hideable', () => {
    expect(isValidFoldersColumnConfig({visible: false, hidden: true})).toBeTrue();
    expect(isValidFoldersColumnConfig({visible: true, hidden: true})).toBeTrue();
    expect(isValidFoldersColumnConfig({visible: true, hidden: false})).toBeTrue();
    expect(isValidFoldersColumnConfig({visible: false, hidden: false})).toBeFalse();
  });
});
