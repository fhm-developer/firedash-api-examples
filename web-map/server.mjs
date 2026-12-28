// A web page can't keep a secret, so the browser never sees your API key.
// It asks this server, and this server asks FireDash.
//
//   node server.mjs        then open http://localhost:3000
import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import { requireKey, searchHydrants, simplify } from '../node/firedash.mjs';

const PORT = Number(process.env.PORT) || 3000;
const PAGE = new URL('./public/index.html', import.meta.url);

// Repeat searches within a minute are answered from memory, so moving the map
// back and forth doesn't use up your request allowance.
const cache = new Map();
const CACHE_MS = 60_000;

/** Only pass on what we expect. Never forward a browser's query string as it is. */
function readSearch(query) {
  const numbers = (text, count) => {
    const list = (text ?? '').split(',').map((n) => (n.trim() === '' ? NaN : Number(n)));
    return list.length === count && list.every(Number.isFinite) ? list : null;
  };

  const search = {};
  const box = numbers(query.get('bbox'), 4);
  const point = numbers(`${query.get('latitude') ?? ''},${query.get('longitude') ?? ''}`, 2);
  if (box) {
    search.bbox = box.map((n) => n.toFixed(4)).join(',');
  } else if (point) {
    [search.latitude, search.longitude] = point;
    search.distance = Math.min(Math.max(Number(query.get('distance')) || 1000, 1), 2640);
  } else {
    return null;
  }
  // Also include hydrants that cities and utilities publish themselves.
  if (query.get('external') === '1') search.include_external = '1';
  return search;
}

async function hydrants(query) {
  const search = readSearch(query);
  if (!search) return [400, { error: 'Send a bbox, or a latitude and longitude.' }];

  const id = JSON.stringify(search);
  const saved = cache.get(id);
  if (saved && Date.now() - saved.time < CACHE_MS) return [200, saved.data];

  const result = await searchHydrants(search);
  const data = { hydrants: result.hydrants.map(simplify), partial: Boolean(result.partial) };
  if (cache.size > 200) cache.clear();
  cache.set(id, { time: Date.now(), data });
  return [200, data];
}

const server = createServer(async (request, response) => {
  const json = (status, data, headers = {}) => {
    response.writeHead(status, { 'Content-Type': 'application/json', ...headers });
    response.end(JSON.stringify(data));
  };

  try {
    const url = new URL(request.url, 'http://localhost');
    if (request.method !== 'GET') return json(405, { error: 'Use GET.' });
    if (url.pathname === '/api/hydrants') return json(...(await hydrants(url.searchParams)));
    if (url.pathname === '/') {
      response.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
      return response.end(await readFile(PAGE));
    }
    return json(404, { error: 'Not found.' });
  } catch (error) {
    // The full message is for you, in the terminal. Visitors get a short one.
    console.error(error.message);
    if (error.status === 429) {
      const wait = error.retryAfter || 60;
      return json(429, { error: `Too many requests. Try again in ${wait} seconds.` }, { 'Retry-After': wait });
    }
    return json(502, { error: 'Hydrants are unavailable right now. Check the server window.' });
  }
});

try {
  requireKey();
} catch (error) {
  console.error(error.message);
  process.exit(1);
}

// 127.0.0.1 keeps it on this computer. Before you put a server like this
// online, add sign-in or rate limits so strangers can't spend your allowance.
server.listen(PORT, '127.0.0.1', () => console.log(`Open http://localhost:${PORT}`));
