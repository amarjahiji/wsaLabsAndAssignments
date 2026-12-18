<?php
header('Content-Type: application/json');

function out($data, int $code = 200): void {
    http_response_code($code);
    if ($code !== 204) { echo json_encode($data); }
    exit;
}

function db(): PDO {
    static $pdo = null;
    if ($pdo) { return $pdo; }
    $dsn = 'mysql:host=' . getenv('DB_HOST') . ';dbname=' . getenv('DB_NAME') . ';charset=utf8mb4';
    for ($i = 0; $i < 30; $i++) {
        try {
            $pdo = new PDO($dsn, getenv('DB_USER'), getenv('DB_PASS'), [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false,
                PDO::ATTR_STRINGIFY_FETCHES => false,
            ]);
            $pdo->exec('CREATE TABLE IF NOT EXISTS orders (
                id INT AUTO_INCREMENT PRIMARY KEY,
                user_id VARCHAR(64) NOT NULL,
                book_id INT NOT NULL,
                quantity INT NOT NULL DEFAULT 1,
                status VARCHAR(20) NOT NULL DEFAULT "placed",
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )');
            if ((int)$pdo->query('SELECT COUNT(*) FROM orders')->fetchColumn() === 0) {
                $pdo->exec("INSERT INTO orders (user_id, book_id, quantity) VALUES ('u1', 1, 1)");
            }
            return $pdo;
        } catch (Throwable $e) {
            sleep(1);
        }
    }
    out(['error' => 'Database unavailable'], 503);
}

$method = $_SERVER['REQUEST_METHOD'];
$path   = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);
$parts  = array_values(array_filter(explode('/', $path)));
$body   = json_decode(file_get_contents('php://input'), true) ?? [];

if ($path === '/health') { out(['status' => 'ok']); }
if (($parts[0] ?? '') !== 'orders') { out(['error' => 'Not found'], 404); }

$id = $parts[1] ?? null;
if ($id !== null && !ctype_digit($id)) { out(['error' => 'Invalid order id'], 400); }

switch (true) {
    case $method === 'GET' && $id === null:
        if (!empty($_GET['user_id'])) {
            $st = db()->prepare('SELECT * FROM orders WHERE user_id = ? ORDER BY id');
            $st->execute([$_GET['user_id']]);
        } else {
            $st = db()->query('SELECT * FROM orders ORDER BY id');
        }
        out($st->fetchAll());

    case $method === 'GET':
        $st = db()->prepare('SELECT * FROM orders WHERE id = ?');
        $st->execute([$id]);
        $row = $st->fetch();
        $row ? out($row) : out(['error' => 'Order not found'], 404);

    case $method === 'POST' && $id === null:
        $qty = $body['quantity'] ?? 1;
        if (empty($body['user_id']) || !isset($body['book_id']) || !is_int($body['book_id']) || !is_int($qty) || $qty < 1) {
            out(['error' => 'user_id, book_id (int) and quantity (int >= 1) are required'], 400);
        }
        $st = db()->prepare('INSERT INTO orders (user_id, book_id, quantity) VALUES (?, ?, ?)');
        $st->execute([$body['user_id'], $body['book_id'], $qty]);
        $new = db()->prepare('SELECT * FROM orders WHERE id = ?');
        $new->execute([db()->lastInsertId()]);
        out($new->fetch(), 201);

    case $method === 'PUT' && $id !== null:
        if (empty($body['status'])) { out(['error' => 'status is required'], 400); }
        $st = db()->prepare('UPDATE orders SET status = ? WHERE id = ?');
        $st->execute([$body['status'], $id]);
        $get = db()->prepare('SELECT * FROM orders WHERE id = ?');
        $get->execute([$id]);
        $row = $get->fetch();
        $row ? out($row) : out(['error' => 'Order not found'], 404);

    case $method === 'DELETE' && $id !== null:
        $st = db()->prepare('DELETE FROM orders WHERE id = ?');
        $st->execute([$id]);
        $st->rowCount() ? out(null, 204) : out(['error' => 'Order not found'], 404);

    default:
        out(['error' => 'Method not allowed'], 405);
}
