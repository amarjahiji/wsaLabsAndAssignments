<?php

declare(strict_types=1);

final class OrderRepository
{
    private const COLUMNS = 'id, user_id, book_id, quantity, status, created_at, updated_at';

    public function __construct(private readonly PDO $pdo)
    {
    }

    /**
     * @return list<array<string, mixed>>
     */
    public function findAll(?string $userId = null, ?int $bookId = null): array
    {
        $conditions = [];
        $params = [];
        if ($userId !== null) {
            $conditions[] = 'user_id = :user_id';
            $params['user_id'] = $userId;
        }
        if ($bookId !== null) {
            $conditions[] = 'book_id = :book_id';
            $params['book_id'] = $bookId;
        }

        $sql = 'SELECT ' . self::COLUMNS . ' FROM orders';
        if ($conditions) {
            $sql .= ' WHERE ' . implode(' AND ', $conditions);
        }
        $statement = $this->pdo->prepare($sql . ' ORDER BY id');
        $statement->execute($params);

        return array_map([self::class, 'hydrate'], $statement->fetchAll());
    }

    /**
     * @return array<string, mixed>|null
     */
    public function find(int $id): ?array
    {
        $statement = $this->pdo->prepare('SELECT ' . self::COLUMNS . ' FROM orders WHERE id = :id');
        $statement->execute(['id' => $id]);
        $row = $statement->fetch();

        return $row === false ? null : self::hydrate($row);
    }

    /**
     * @param array{user_id: string, book_id: int, quantity: int, status: string} $order
     * @return array<string, mixed>
     */
    public function create(array $order): array
    {
        $statement = $this->pdo->prepare(
            'INSERT INTO orders (user_id, book_id, quantity, status)
             VALUES (:user_id, :book_id, :quantity, :status)'
        );
        $statement->execute($order);

        return $this->find((int) $this->pdo->lastInsertId());
    }

    /**
     * @param array{user_id: string, book_id: int, quantity: int, status: string} $order
     * @return array<string, mixed>|null
     */
    public function update(int $id, array $order): ?array
    {
        if ($this->find($id) === null) {
            return null;
        }

        $statement = $this->pdo->prepare(
            'UPDATE orders
             SET user_id = :user_id, book_id = :book_id, quantity = :quantity, status = :status
             WHERE id = :id'
        );
        $statement->execute([...$order, 'id' => $id]);

        return $this->find($id);
    }

    public function delete(int $id): bool
    {
        $statement = $this->pdo->prepare('DELETE FROM orders WHERE id = :id');
        $statement->execute(['id' => $id]);

        return $statement->rowCount() > 0;
    }

    /**
     * @param array<string, mixed> $row
     * @return array<string, mixed>
     */
    private static function hydrate(array $row): array
    {
        $utc = new DateTimeZone('UTC');
        foreach (['created_at', 'updated_at'] as $column) {
            $row[$column] = (new DateTimeImmutable($row[$column], $utc))->format(DATE_ATOM);
        }

        return $row;
    }
}
