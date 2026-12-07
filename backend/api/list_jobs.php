<?php
/**
 * GET /api/list_jobs.php
 * - staff_requester: lists only their own active jobs (deleted_at IS NULL).
 * - print_operator:
 *     ?view=active (default): lists all active jobs (deleted_at IS NULL) with requester_name.
 *     ?view=cancelled: lists cancelled jobs (deleted_at IS NOT NULL) with requester_name and display_status = 'cancelled'.
 */

require_once __DIR__ . '/config.php';
requireMethod('GET');

$authUser = requireAuth();
$view = strtolower(trim((string)($_GET['view'] ?? 'active')));

if (!in_array($view, ['active', 'cancelled'], true)) {
    jsonError('Invalid view parameter. Use active or cancelled.', 400);
}

if ($authUser['role'] === 'staff_requester' && $view === 'cancelled') {
    jsonError('Only print operators can view cancelled jobs history.', 403);
}

$pdo = getDb();

if ($authUser['role'] === 'staff_requester') {
    $sql = 'SELECT pr.request_id, pr.requester_id, u.full_name AS requester_name,
                   pr.document_title, pr.page_count, pr.copies, pr.print_mode,
                   pr.file_path, pr.status, pr.created_at, pr.deleted_at
            FROM print_requests pr
            INNER JOIN users u ON u.user_id = pr.requester_id
            WHERE pr.requester_id = ? AND pr.deleted_at IS NULL
            ORDER BY pr.created_at DESC, pr.request_id DESC';
    $stmt = $pdo->prepare($sql);
    $stmt->execute([$authUser['user_id']]);
} else {
    $condition = ($view === 'cancelled') ? 'pr.deleted_at IS NOT NULL' : 'pr.deleted_at IS NULL';
    $orderBy = ($view === 'cancelled')
        ? 'pr.deleted_at DESC, pr.request_id DESC'
        : 'pr.created_at DESC, pr.request_id DESC';

    $sql = "SELECT pr.request_id, pr.requester_id, u.full_name AS requester_name,
                   pr.document_title, pr.page_count, pr.copies, pr.print_mode,
                   pr.file_path, pr.status, pr.created_at, pr.deleted_at
            FROM print_requests pr
            INNER JOIN users u ON u.user_id = pr.requester_id
            WHERE {$condition}
            ORDER BY {$orderBy}";
    $stmt = $pdo->query($sql);
}

$rows = $stmt->fetchAll();
$jobs = array_map('formatJobPayload', $rows);

jsonSuccess([
    'view' => $view,
    'jobs' => $jobs,
], 'Jobs retrieved successfully.');
