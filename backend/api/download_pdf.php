<?php
/**
 * GET /api/download_pdf.php?request_id=123
 * Streams the uploaded PDF file securely through the API.
 * - print_operator can retrieve any job's PDF (active or cancelled).
 * - staff_requester can only retrieve PDFs for their own jobs.
 */

require_once __DIR__ . '/config.php';
requireMethod('GET');

$authUser = requireAuth();
$requestId = (int)($_GET['request_id'] ?? 0);

$pdo = getDb();
$job = fetchJobOrFail($pdo, $requestId);

if ($authUser['role'] !== 'print_operator' && (int)$job['requester_id'] !== (int)$authUser['user_id']) {
    jsonError('Access denied. You do not have permission to view this PDF.', 403);
}

$relativePath = ltrim((string)$job['file_path'], '/\\');
$baseRoot = realpath(dirname(__DIR__));
$uploadsRoot = realpath(UPLOAD_DIR);

if ($baseRoot === false || $uploadsRoot === false) {
    jsonError('Upload storage directory is unavailable.', 500);
}

$fullPath = realpath($baseRoot . DIRECTORY_SEPARATOR . $relativePath);
if ($fullPath === false || strpos($fullPath, $uploadsRoot) !== 0 || !is_file($fullPath)) {
    jsonError('Uploaded PDF file was not found on the server.', 404);
}

$safeTitle = preg_replace('/[^a-zA-Z0-9_-]+/', '_', (string)$job['document_title']);
$downloadName = trim((string)$safeTitle, '_');
if ($downloadName === '') {
    $downloadName = 'print_request_' . $requestId;
}

header('Content-Type: application/pdf');
header('Content-Disposition: inline; filename="' . $downloadName . '.pdf"');
header('Content-Length: ' . filesize($fullPath));
header('Cache-Control: private, max-age=0, must-revalidate');
readfile($fullPath);
exit;
