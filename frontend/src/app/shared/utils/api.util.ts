/** Extract message from API error response, or return fallback. */
export function getApiErrorMessage(err: { error?: { message?: string; error?: string } }, fallback: string): string {
  const msg = err?.error?.message ?? err?.error?.error;
  return (typeof msg === 'string' && msg.trim()) ? msg : fallback;
}
