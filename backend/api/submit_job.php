<?php
/**
 * POST /api/submit_job.php
 * Staff requester only: submits a new print request with a required PDF upload.
 * New jobs always start as status = 'pending' and deleted_at = NULL.
 */

require_once __DIR__ . '/config.php';
requireMethod('POST');

$authUser = requireAuth();
requireRole($authUser, 'staff_requester');

$fields = validateJobFields($_POST);

if (empty($_FILES['pdf_file'])) {
    jsonError('Please attach a PDF document.', 400);
}

$filePath = saveUploadedPdf($_FILES['pdf_file'], (int)$authUser['user_id']);

$pdo = getDb();
$stmt = $pdo->prepare(
    'INSERT INTO print_requests (requester_id, document_title, page_count, copies, print_mode, file_path, status, deleted_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, NULL)'
);
$stmt->execute([
    (int)$authUser['user_id'],
    $fields['document_title'],
    $fields['page_count'],
    $fields['copies'],
    $fields['print_mode'],
    $filePath,
    'pending',
]);

$requestId = (int)$pdo->lastInsertId();
$createdJob = fetchJobOrFail($pdo, $requestId);

jsonSuccess([
    'job' => formatJobPayload($createdJob),
], 'Print request submitted successfully.', 201);
