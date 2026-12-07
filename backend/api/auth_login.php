<?php
/**
 * POST /api/auth_login.php
 * Authenticates staff_requester or print_operator and returns a signed token + user profile.
 */

require_once __DIR__ . '/config.php';
requireMethod('POST');

$input = getInputData();
$username = trim((string)($input['username'] ?? ''));
$password = (string)($input['password'] ?? '');

if ($username === '' || $password === '') {
    jsonError('Username and password are required.', 400);
}

$pdo = getDb();
$stmt = $pdo->prepare('SELECT user_id, full_name, username, password_hash, role FROM users WHERE username = ? LIMIT 1');
$stmt->execute([$username]);
$user = $stmt->fetch();

if (!$user || !password_verify($password, (string)$user['password_hash'])) {
    jsonError('Invalid username or password.', 401);
}

$userPayload = [
    'user_id' => (int)$user['user_id'],
    'full_name' => (string)$user['full_name'],
    'username' => (string)$user['username'],
    'role' => (string)$user['role'],
];

$token = createAuthToken($userPayload);

jsonSuccess([
    'token' => $token,
    'user' => $userPayload,
], 'Signed in successfully.');
