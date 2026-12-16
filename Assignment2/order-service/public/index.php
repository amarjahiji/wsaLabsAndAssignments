<?php

declare(strict_types=1);

require __DIR__ . '/../src/HttpException.php';
require __DIR__ . '/../src/Database.php';
require __DIR__ . '/../src/OrderRepository.php';
require __DIR__ . '/../src/ServiceClient.php';
require __DIR__ . '/../src/OrderService.php';

function respond(int $status, mixed $body = null, array $headers = []): never
{
    http_response_code($status);
    foreach ($headers as $name => $value) {
        header("$name: $value");
    }
    if ($body !== null) {
        header('Content-Type: application/json');
        echo json_encode($body, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    }
    exit;
}

function jsonBody(): mixed
{
    $raw = file_get_contents('php://input');
    try {
        return json_decode($raw === '' ? 'null' : $raw, true, flags: JSON_THROW_ON_ERROR)
            ?? throw new JsonException('empty body');
    } catch (JsonException) {
        throw new HttpException(400, 'Request body must be valid JSON with Content-Type: application/json');
    }
}

function queryInt(string $name): ?int
{
    if (!isset($_GET[$name])) {
        return null;
    }
    $value = filter_var($_GET[$name], FILTER_VALIDATE_INT, ['options' => ['min_range' => 1]]);
    if ($value === false) {
        throw new HttpException(400, "Query parameter $name must be a positive integer");
    }
    return $value;
}

function queryString(string $name): ?string
{
    $value = $_GET[$name] ?? null;
    return is_string($value) && $value !== '' ? $value : null;
}

function methodNotAllowed(array $allowed): never
{
    respond(405, ['error' => 'Method not allowed'], ['Allow' => implode(', ', $allowed)]);
}

$method = $_SERVER['REQUEST_METHOD'];
$path = rtrim(parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH), '/') ?: '/';

try {
    if ($path === '/health') {
        Database::connect()->query('SELECT 1');
        respond(200, ['status' => 'ok']);
    }

    $service = new OrderService(
        new OrderRepository(Database::connect()),
        new ServiceClient('User service', getenv('USER_SERVICE_URL') ?: 'http://user-service:5000'),
        new ServiceClient('Catalog service', getenv('CATALOG_SERVICE_URL') ?: 'http://catalog-service:5000'),
    );

    if ($path === '/orders') {
        if ($method === 'GET') {
            respond(200, $service->list(queryString('user_id'), queryInt('book_id')));
        }
        if ($method === 'POST') {
            $order = $service->create(jsonBody());
            respond(201, $order, ['Location' => "/orders/{$order['id']}"]);
        }
        methodNotAllowed(['GET', 'POST']);
    }

    if (preg_match('#^/orders/(\d+)$#', $path, $matches)) {
        $id = (int) $matches[1];
        if ($method === 'GET') {
            respond(200, $service->get($id));
        }
        if ($method === 'PUT') {
            respond(200, $service->update($id, jsonBody()));
        }
        if ($method === 'DELETE') {
            $service->delete($id);
            respond(204);
        }
        methodNotAllowed(['GET', 'PUT', 'DELETE']);
    }

    throw new HttpException(404, "No route for $method $path");
} catch (HttpException $e) {
    $body = ['error' => $e->getMessage()];
    if ($e->details) {
        $body['details'] = $e->details;
    }
    respond($e->status, $body);
} catch (PDOException $e) {
    error_log('Database error: ' . $e->getMessage());
    respond($path === '/health' ? 503 : 500, ['error' => 'Database error']);
} catch (Throwable $e) {
    error_log((string) $e);
    respond(500, ['error' => 'Internal server error']);
}
