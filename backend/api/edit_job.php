<?php
/**
 * POST /api/edit_job.php
 * Staff requester only: edits their own pending, non-cancelled print request.
 * Optional replacement PDF (previous file is retained on disk; hard deletes prohibited).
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
    jsonError('Access denied. You can only edit your own print requests.', 403);
}
if ($job['deleted_at'] !== null) {
    jsonError('Cancelled print requests cannot be edited.', 409);
}
if ($job['status'] !== 'pending') {
    jsonError('Only pending print requests can be edited.', 409);
}

$fields = validateJobFields($input);
$filePath = (string)$job['file_path'];

if (!empty($_FILES['pdf_file']) && ($_FILES['pdf_file']['error'] ?? UPLOAD_ERR_NO_FILE) !== UPLOAD_ERR_NO_FILE) {
    // Save new PDF without deleting previous file from disk.
    $filePath = saveUploadedPdf($_FILES['pdf_file'], (int)$authUser['user_id']);
}

$stmt = $pdo->prepare(
    'UPDATE print_requests
     SET document_title = ?, page_count = ?, copies = ?, print_mode = ?, file_path = ?
     WHERE request_id = ? AND requester_id = ? AND status = ? AND deleted_at IS NULL'
);
$stmt->execute([
    $fields['document_title'],
    $fields['page_count'],
    $fields['copies'],
    $fields['print_mode'],
    $filePath,
    $requestId,
    (int)$authUser['user_id'],
    'pending',
]);

$updatedJob = fetchJobOrFail($pdo, $requestId);

jsonSuccess([
    'job' => formatJobPayload($updatedJob),
], 'Print request updated successfully.');
