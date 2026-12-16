<?php

declare(strict_types=1);

/**
 * Looks up records owned by another microservice over its HTTP API.
 */
final class ServiceClient
{
    public function __construct(
        private readonly string $name,
        private readonly string $baseUrl,
        private readonly int $timeoutSeconds = 3,
    ) {
    }

    public function exists(string $path): bool
    {
        $handle = curl_init(rtrim($this->baseUrl, '/') . $path);
        curl_setopt_array($handle, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_TIMEOUT => $this->timeoutSeconds,
            CURLOPT_HTTPHEADER => ['Accept: application/json'],
        ]);

        $body = curl_exec($handle);
        $status = curl_getinfo($handle, CURLINFO_RESPONSE_CODE);

        if ($body === false) {
            error_log("{$this->name} request failed: " . curl_error($handle));
            throw new HttpException(503, "{$this->name} is unavailable");
        }

        return match ($status) {
            200 => true,
            404 => false,
            default => throw new HttpException(503, "{$this->name} returned an unexpected status ($status)"),
        };
    }
}
