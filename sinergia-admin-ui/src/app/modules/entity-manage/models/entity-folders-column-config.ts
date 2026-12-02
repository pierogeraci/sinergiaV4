/**
 * Configuration for the virtual Cartelle/Folders column in Client tables.
 * `hidden` means that users may hide the column; it does not mean it starts hidden.
 */
export interface IEntityFoldersColumnConfig {
  visible: boolean;
  hidden: boolean;
}

export const DEFAULT_FOLDERS_COLUMN_CONFIG: IEntityFoldersColumnConfig = {
  visible: false,
  hidden: true
};

/**
 * Defaults missing legacy values without losing explicitly persisted `false` values.
 */
export function normalizeFoldersColumnConfig(
  config?: Partial<IEntityFoldersColumnConfig> | null
): IEntityFoldersColumnConfig {
  return {
    visible: config?.visible === true,
    hidden: config?.hidden !== false
  };
}

/** The backend accepts three states; a hidden, non-hideable column is contradictory. */
export function isValidFoldersColumnConfig(
  config: Partial<IEntityFoldersColumnConfig> | null | undefined
): config is IEntityFoldersColumnConfig {
  return typeof config?.visible === 'boolean'
    && typeof config.hidden === 'boolean'
    && (config.visible || config.hidden);
}

/** Build the exact object persisted with the entity, retaining explicit false values. */
export function serializeFoldersColumnConfig(
  config: IEntityFoldersColumnConfig
): IEntityFoldersColumnConfig {
  return {
    visible: config.visible,
    hidden: config.hidden
  };
}
