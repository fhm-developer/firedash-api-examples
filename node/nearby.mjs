// Fire hydrants near a point, nearest first.
//
//   node nearby.mjs [latitude] [longitude] [distance in feet, up to 2640]
import { searchHydrants, simplify } from './firedash.mjs';

const [latitude = '32.546471', longitude = '-94.371426', distance = '1000'] = process.argv.slice(2);

try {
  const { hydrants } = await searchHydrants({ latitude, longitude, distance });
  console.log(`${hydrants.length} hydrant(s) within ${distance} ft of ${latitude}, ${longitude}\n`);
  for (const h of hydrants.map(simplify)) {
    const status = h.inService === null ? 'Status unknown' : h.inService ? 'In service' : 'OUT OF SERVICE';
    const flow = h.gpm ? `${h.gpm} GPM` : 'flow not listed';
    console.log(`${String(h.distanceFeet).padStart(5)} ft  ${status}, ${flow}  ${h.address}`);
  }
} catch (error) {
  console.error(error.message);
  if (error.retryAfter) console.error(`Try again in ${error.retryAfter} seconds.`);
  process.exitCode = 1;
}
