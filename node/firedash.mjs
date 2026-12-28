// A small client for the FireDash public API. No packages needed.
import { fileURLToPath } from 'node:url';

// Read .env from the top folder. Variables that are already set win.
try {
  process.loadEnvFile(fileURLToPath(new URL('../.env', import.meta.url)));
} catch {
  // No .env file; use the environment as it is.
}

const API_URL = process.env.FIREDASH_API_URL || 'https://api.firedash.us/v3';

const HELP = {
  401: 'Check the key in .env. Keys are listed at https://developer.firedash.us/hub/?page=apps',
  402: 'Your free evaluation has ended or a subscription is needed: https://developer.firedash.us/hub/?page=subscribe',
};

export class FireDashError extends Error {
  constructor(status, message, retryAfter = null) {
    super(message);
    this.status = status;
    this.retryAfter = retryAfter; // seconds, on HTTP 429
  }
}

export function requireKey() {
  if (process.env.FIREDASH_API_KEY) return process.env.FIREDASH_API_KEY;
  throw new FireDashError(401, [
    'No API key found.',
    '1. Create a developer account: https://developer.firedash.us/hub/register.php',
    '2. Create an application to get a key: https://developer.firedash.us/hub/?page=apps',
    '3. Copy .env.example to .env and paste the key in.',
  ].join('\n'));
}

/**
 * Search for hydrants. Pass either { latitude, longitude, distance } or { bbox }.
 * Returns { hydrants: [...] }, nearest first.
 */
export async function searchHydrants(params) {
  const key = requireKey();
  const response = await fetch(`${API_URL}/hydrants?${new URLSearchParams(params)}`, {
    headers: { 'fd-api-key': key },
    signal: AbortSignal.timeout(30_000),
  });

  // Every reply is wrapped: {"response": ...}
  const body = await response.json().catch(() => null);
  const result = body?.response;

  if (!response.ok) {
    const parts = [result?.error || `HTTP ${response.status}`, HELP[response.status]];
    throw new FireDashError(
      response.status,
      parts.filter(Boolean).join('\n'),
      Number(response.headers.get('Retry-After')) || null,
    );
  }
  if (!Array.isArray(result?.hydrants)) {
    throw new FireDashError(502, 'The API sent a reply this example does not understand.');
  }
  return result;
}

/** Numbers arrive as strings and fields can be null, so tidy a record up. */
export function simplify(hydrant) {
  const gpm = Number(hydrant.gpm);
  return {
    id: hydrant.hydrantId,
    latitude: Number(hydrant.latitude),
    longitude: Number(hydrant.longitude),
    distanceFeet: Math.round(Number(hydrant.distance_in_feet ?? hydrant.distance) || 0),
    inService: { 1: true, 0: false }[hydrant.status] ?? null, // null means unknown
    gpm: gpm > 0 ? gpm : null,
    address: [hydrant.street1, hydrant.city, hydrant.state].filter(Boolean).join(', '),
    // Where the record came from. Always show this for outside data.
    source: hydrant.is_external
      ? hydrant.source_label || hydrant.source_name || 'Public map data'
      : 'Agency record',
  };
}
