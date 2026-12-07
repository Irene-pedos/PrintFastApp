<?php
/**
 * POST /api/cancel_job.php
 * Staff requester only: soft-deletes their own pending print request by setting deleted_at.
 * Keeps the database row, uploaded PDF file, and requester relationship intact.
 */

require_once __DIR__ . '/config.php';
requireMethod('POST');

$authUser = requireAuth();
requireRole($authUser, 'staff_requester');

$input = getInputData();
$requestId = (int)($input['request_id'] ?? 0);

$pdo = getDb();
$job = fetchJobOrFail($pdo, $requestId);

if ((int)$job['requester_id'] !== (int)$authUser['user_id']) {
    jsonError('Access denied. You can only cancel your own print requests.', 403);
}
if ($job['deleted_at'] !== null) {
    jsonError('This print request is already cancelled.', 409);
}
if ($job['status'] !== 'pending') {
    jsonError('Only pending print requests can be cancelled.', 409);
}

$stmt = $pdo->prepare(
    'UPDATE print_requests
     SET deleted_at = NOW()
     WHERE request_id = ? AND requester_id = ? AND status = ? AND deleted_at IS NULL'
);
$stmt->execute([$requestId, (int)$authUser['user_id'], 'pending']);

$cancelledJob = fetchJobOrFail($pdo, $requestId);

jsonSuccess([
    'job' => formatJobPayload($cancelledJob),
], 'Print request cancelled.');
