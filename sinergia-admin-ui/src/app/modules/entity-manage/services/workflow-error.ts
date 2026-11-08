/** Snackbar messages are outcome translation keys, not raw server prose. */
export function workflowError(err: any): string {
  return err?.error?.code || (typeof err?.error === 'string' ? err.error : 'INTERNAL_SERVER_ERROR');
}
