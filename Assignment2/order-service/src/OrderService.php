<?php

declare(strict_types=1);

final class OrderService
{
    public const STATUSES = ['pending', 'confirmed', 'completed', 'cancelled'];

    public function __construct(
        private readonly OrderRepository $orders,
        private readonly ServiceClient $users,
        private readonly ServiceClient $catalog,
    ) {
    }

    /**
     * @return list<array<string, mixed>>
     */
    public function list(?string $userId, ?int $bookId): array
    {
        return $this->orders->findAll($userId, $bookId);
    }

    /**
     * @return array<string, mixed>
     */
    public function get(int $id): array
    {
        return $this->orders->find($id) ?? throw self::notFound($id);
    }

    /**
     * @return array<string, mixed>
     */
    public function create(mixed $input): array
    {
        $order = $this->validate($input, requireStatus: false);
        $this->assertReferencesExist($order);

        return $this->orders->create($order);
    }

    /**
     * @return array<string, mixed>
     */
    public function update(int $id, mixed $input): array
    {
        $order = $this->validate($input, requireStatus: true);
        $this->get($id);
        $this->assertReferencesExist($order);

        return $this->orders->update($id, $order) ?? throw self::notFound($id);
    }

    public function delete(int $id): void
    {
        if (!$this->orders->delete($id)) {
            throw self::notFound($id);
        }
    }

    /**
     * @return array{user_id: string, book_id: int, quantity: int, status: string}
     */
    private function validate(mixed $input, bool $requireStatus): array
    {
        if (!is_array($input) || ($input !== [] && array_is_list($input))) {
            throw new HttpException(400, 'Request body must be a JSON object');
        }

        $errors = [];

        $userId = $input['user_id'] ?? null;
        if (!is_string($userId) || !preg_match('/^[a-f0-9]{24}$/i', $userId)) {
            $errors['user_id'] = 'is required and must be a 24 character user id';
        }

        $bookId = $input['book_id'] ?? null;
        if (!is_int($bookId) || $bookId < 1) {
            $errors['book_id'] = 'is required and must be a positive integer';
        }

        $quantity = $input['quantity'] ?? 1;
        if (!is_int($quantity) || $quantity < 1 || $quantity > 10) {
            $errors['quantity'] = 'must be an integer between 1 and 10';
        }

        $status = $input['status'] ?? ($requireStatus ? null : 'pending');
        if (!in_array($status, self::STATUSES, true)) {
            $errors['status'] = ($requireStatus ? 'is required and ' : '')
                . 'must be one of: ' . implode(', ', self::STATUSES);
        }

        if ($errors) {
            throw new HttpException(422, 'Validation failed', $errors);
        }

        return [
            'user_id' => strtolower($userId),
            'book_id' => $bookId,
            'quantity' => $quantity,
            'status' => $status,
        ];
    }

    /**
     * @param array{user_id: string, book_id: int} $order
     */
    private function assertReferencesExist(array $order): void
    {
        $errors = [];
        if (!$this->users->exists('/users/' . $order['user_id'])) {
            $errors['user_id'] = "user {$order['user_id']} does not exist";
        }
        if (!$this->catalog->exists('/catalog/' . $order['book_id'])) {
            $errors['book_id'] = "book {$order['book_id']} does not exist";
        }

        if ($errors) {
            throw new HttpException(422, 'Validation failed', $errors);
        }
    }

    private static function notFound(int $id): HttpException
    {
        return new HttpException(404, "Order $id not found");
    }
}
