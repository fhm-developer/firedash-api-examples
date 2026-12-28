<?php
// A small client for the FireDash public API. Needs PHP 7.2+ with cURL.

class FireDashError extends Exception
{
    public $retryAfter = null; // seconds, on HTTP 429
}

/** The key from the environment, or from .env in the top folder. */
function firedash_api_key()
{
    $key = getenv('FIREDASH_API_KEY') ?: '';
    $envFile = dirname(__DIR__) . '/.env';
    if ($key === '' && is_file($envFile)
        && preg_match('/^FIREDASH_API_KEY=(.*)$/m', file_get_contents($envFile), $match)) {
        $key = trim($match[1], " \t\r\n\"'");
    }
    if ($key === '') {
        throw new FireDashError(implode("\n", array(
            'No API key found.',
            '1. Create a developer account: https://developer.firedash.us/hub/register.php',
            '2. Create an application to get a key: https://developer.firedash.us/hub/?page=apps',
            '3. Copy .env.example to .env and paste the key in.',
        )), 401);
    }
    return $key;
}

/** Pass latitude, longitude and distance, or bbox. Returns a list, nearest first. */
function firedash_search_hydrants(array $params)
{
    $base = getenv('FIREDASH_API_URL') ?: 'https://api.firedash.us/v3';
    $retryAfter = null;

    $curl = curl_init($base . '/hydrants?' . http_build_query($params));
    curl_setopt_array($curl, array(
        CURLOPT_HTTPHEADER     => array('fd-api-key: ' . firedash_api_key()),
        CURLOPT_RETURNTRANSFER => true,
        CURLOPT_TIMEOUT        => 30,
        CURLOPT_HEADERFUNCTION => function ($curl, $line) use (&$retryAfter) {
            if (stripos($line, 'Retry-After:') === 0) {
                $retryAfter = (int) trim(substr($line, 12));
            }
            return strlen($line);
        },
    ));
    $body = curl_exec($curl);
    if ($body === false) {
        throw new FireDashError('Could not reach the API: ' . curl_error($curl));
    }
    $status = (int) curl_getinfo($curl, CURLINFO_RESPONSE_CODE);

    // Every reply is wrapped: {"response": ...}
    $decoded = json_decode($body, true);
    $result = isset($decoded['response']) ? $decoded['response'] : null;

    if ($status !== 200) {
        $help = array(
            401 => 'Check the key in .env. Keys are listed at https://developer.firedash.us/hub/?page=apps',
            402 => 'Your free evaluation has ended or a subscription is needed: https://developer.firedash.us/hub/?page=subscribe',
        );
        $message = isset($result['error']) ? $result['error'] : 'HTTP ' . $status;
        if (isset($help[$status])) {
            $message .= "\n" . $help[$status];
        }
        $error = new FireDashError($message, $status);
        $error->retryAfter = $retryAfter;
        throw $error;
    }
    return isset($result['hydrants']) ? $result['hydrants'] : array();
}
