<?php
// Fire hydrants near a point, nearest first.
//
//   php nearby.php [latitude] [longitude] [distance in feet, up to 2640]
require __DIR__ . '/firedash.php';

$latitude  = isset($argv[1]) ? $argv[1] : '32.546471';
$longitude = isset($argv[2]) ? $argv[2] : '-94.371426';
$distance  = isset($argv[3]) ? $argv[3] : '1000';

try {
    $hydrants = firedash_search_hydrants(array(
        'latitude'  => $latitude,
        'longitude' => $longitude,
        'distance'  => $distance,
    ));
} catch (FireDashError $error) {
    fwrite(STDERR, $error->getMessage() . "\n");
    if ($error->retryAfter) {
        fwrite(STDERR, "Try again in {$error->retryAfter} seconds.\n");
    }
    exit(1);
}

echo count($hydrants), " hydrant(s) within $distance ft of $latitude, $longitude\n\n";
foreach ($hydrants as $h) {
    // Numbers arrive as strings, and any field can be null.
    $labels  = array('1' => 'In service', '0' => 'OUT OF SERVICE');
    $status  = isset($labels[(string) $h['status']]) ? $labels[(string) $h['status']] : 'Status unknown';
    $flow    = (float) $h['gpm'] > 0 ? (float) $h['gpm'] . ' GPM' : 'flow not listed';
    $address = implode(', ', array_filter(array($h['street1'], $h['city'], $h['state'])));
    printf("%5d ft  %s, %s  %s\n", round((float) $h['distance_in_feet']), $status, $flow, $address);
}
