<?php
/**
 * GET /api/health.php
 * Quick verification endpoint to confirm PHP, MySQL connection, seeded accounts, and upload dir.
 */

require_once __DIR__ . '/config.php';
requireMethod('GET');

$pdo = getDb();
$userCount = (int)$pdo->query('SELECT COUNT(*) FROM users')->fetchColumn();
$uploadDirWritable = is_dir(UPLOAD_DIR) ? is_writable(UPLOAD_DIR) : is_writable(dirname(UPLOAD_DIR));

jsonSuccess([
    'php_version' => PHP_VERSION,
    'db_connected' => true,
    'users_count' => $userCount,
    'upload_dir_ready' => $uploadDirWritable,
], 'PrintFast API is healthy.');
