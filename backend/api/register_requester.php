<?php
/**
 * POST /api/register_requester.php
 * Print operator only: registers a new staff_requester account.
 */

require_once __DIR__ . '/config.php';
requireMethod('POST');

$authUser = requireAuth();
requireRole($authUser, 'print_operator');

$input = getInputData();
$fullName = trim((string)($input['full_name'] ?? ''));
$username = trim((string)($input['username'] ?? ''));
$password = (string)($input['password'] ?? '');

if ($fullName === '' || strlen($fullName) > 100) {
    jsonError('Full name is required (max 100 characters).', 400);
}
if (!preg_match('/^[a-zA-Z0-9_.-]{3,50}$/', $username)) {
    jsonError('Username must be 3-50 characters (letters, numbers, _, ., -).', 400);
}
if (strlen($password) < 6) {
    jsonError('Password must be at least 6 characters long.', 400);
}

$pdo = getDb();
$checkStmt = $pdo->prepare('SELECT user_id FROM users WHERE username = ? LIMIT 1');
$checkStmt->execute([$username]);
if ($checkStmt->fetch()) {
    jsonError('Username already exists. Choose another username.', 409);
}

$passwordHash = password_hash($password, PASSWORD_BCRYPT);
$insertStmt = $pdo->prepare(
    'INSERT INTO users (full_name, username, password_hash, role) VALUES (?, ?, ?, ?)'
);
$insertStmt->execute([$fullName, $username, $passwordHash, 'staff_requester']);

$newId = (int)$pdo->lastInsertId();

jsonSuccess([
    'user' => [
        'user_id' => $newId,
        'full_name' => $fullName,
        'username' => $username,
        'role' => 'staff_requester',
    ],
], 'Staff requester account registered successfully.', 201);
