<?php
/**
 * POST /api/update_status.php
 * Print operator only: moves active jobs strictly in order:
 *   pending -> in_progress -> ready
 */

require_once __DIR__ . '/config.php';
requireMethod('POST');

$authUser = requireAuth();
requireRole($authUser, 'print_operator');

$input = getInputData();
$requestId = (int)($input['request_id'] ?? 0);
$newStatus = trim((string)($input['status'] ?? $input['new_status'] ?? ''));

if (!in_array($newStatus, ['in_progress', 'ready'], true)) {
    jsonError('Invalid target status. Allowed target statuses: in_progress, ready.', 400);
}

$pdo = getDb();
$job = fetchJobOrFail($pdo, $requestId);

if ($job['deleted_at'] !== null) {
    jsonError('Cancelled print requests cannot change status.', 409);
}

$allowedTransitions = [
    'pending' => 'in_progress',
    'in_progress' => 'ready',
];

$currentStatus = (string)$job['status'];
if (!isset($allowedTransitions[$currentStatus]) || $allowedTransitions[$currentStatus] !== $newStatus) {
    jsonError(
        sprintf(
            'Invalid status transition from %s to %s. Jobs must move in order: pending -> in_progress -> ready.',
            $currentStatus,
            $newStatus
        ),
        409
    );
}

$stmt = $pdo->prepare(
    'UPDATE print_requests
     SET status = ?
     WHERE request_id = ? AND status = ? AND deleted_at IS NULL'
);
$stmt->execute([$newStatus, $requestId, $currentStatus]);

$updatedJob = fetchJobOrFail($pdo, $requestId);

jsonSuccess([
    'job' => formatJobPayload($updatedJob),
], 'Status updated to ' . $newStatus . '.');
