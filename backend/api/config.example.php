<?php
/**
 * PrintFast API Configuration and Shared Helpers
 * Compatible with PHP 7.4+ and PHP 8.x on AwardSpace shared hosting.
 */

declare(strict_types=1);

// Prevent HTML error output from corrupting JSON responses.
ini_set('display_errors', '0');
error_reporting(E_ALL);

// =========================================================================
// UPDATE THESE DATABASE CREDENTIALS FROM YOUR AWARDSPACE MYSQL PANEL
// =========================================================================
define('DB_HOST', 'YOUR_AWARDSPACE_DB_HOST');     // e.g., fdb1030.awardspace.net
define('DB_NAME', 'YOUR_AWARDSPACE_DB_NAME');     // e.g., 1234567_printfast
define('DB_USER', 'YOUR_AWARDSPACE_DB_USER');     // e.g., 1234567_printfast
define('DB_PASS', 'YOUR_AWARDSPACE_DB_PASSWORD');     // e.g., your AwardSpace MySQL password

// Change this secret key to any random string before deploying if desired.
define('APP_SECRET', 'CHANGE_ME_RANDOM_SECRET');
define('TOKEN_TTL_SECONDS', 86400 * 7); // 7 days

// Uploaded PDFs live one level above /api/ in /uploads/
define('UPLOAD_DIR', dirname(__DIR__) . '/uploads');
define('MAX_PDF_BYTES', 10 * 1024 * 1024); // 10 MB

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization, X-Auth-Token');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

/**
 * Send a JSON response and terminate execution.
 */
function sendJson(int $statusCode, array $payload): void
{
    http_response_code($statusCode);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($payload, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
    exit;
}

function jsonSuccess(array $data = [], string $message = 'Success', int $statusCode = 200): void
{
    sendJson($statusCode, array_merge([
        'success' => true,
        'message' => $message,
    ], $data));
}

function jsonError(string $message, int $statusCode = 400, array $extra = []): void
{
    sendJson($statusCode, array_merge([
        'success' => false,
        'message' => $message,
    ], $extra));
}

/**
 * Enforce expected HTTP request method.
 */
function requireMethod(string $method): void
{
    if (strtoupper($_SERVER['REQUEST_METHOD'] ?? '') !== strtoupper($method)) {
        jsonError('Method not allowed. Expected ' . strtoupper($method) . '.', 405);
    }
}

/**
 * Create a singleton PDO connection.
 */
function getDb(): PDO
{
    static $pdo = null;
    if ($pdo instanceof PDO) {
        return $pdo;
    }

    if (strpos(DB_HOST, 'YOUR_AWARDSPACE') !== false) {
        jsonError('Server database credentials are not configured in api/config.php.', 500);
    }

    $dsn = 'mysql:host=' . DB_HOST . ';dbname=' . DB_NAME . ';charset=utf8mb4';
    try {
        $pdo = new PDO($dsn, DB_USER, DB_PASS, [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]);
    } catch (PDOException $e) {
        jsonError('Database connection failed. Check AwardSpace MySQL configuration.', 500);
    }

    return $pdo;
}

/**
 * Read POST parameters from form-data, urlencoded, or raw JSON body.
 */
function getInputData(): array
{
    if (!empty($_POST)) {
        return $_POST;
    }
    $raw = file_get_contents('php://input');
    if ($raw !== false && trim($raw) !== '') {
        $decoded = json_decode($raw, true);
        if (is_array($decoded)) {
            return $decoded;
        }
    }
    return [];
}

function base64UrlEncode(string $data): string
{
    return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
}

function base64UrlDecode(string $data)
{
    $remainder = strlen($data) % 4;
    if ($remainder !== 0) {
        $data .= str_repeat('=', 4 - $remainder);
    }
    return base64_decode(strtr($data, '-_', '+/'), true);
}

/**
 * Generate a signed HMAC-SHA256 bearer token for the authenticated user.
 */
function createAuthToken(array $user): string
{
    $payload = [
        'user_id' => (int)$user['user_id'],
        'username' => (string)$user['username'],
        'full_name' => (string)$user['full_name'],
        'role' => (string)$user['role'],
        'exp' => time() + TOKEN_TTL_SECONDS,
    ];
    $encodedPayload = base64UrlEncode(json_encode($payload));
    $signature = hash_hmac('sha256', $encodedPayload, APP_SECRET, true);
    return $encodedPayload . '.' . base64UrlEncode($signature);
}

/**
 * Extract bearer token from headers or query string.
 */
function extractBearerToken(): ?string
{
    if (!empty($_SERVER['HTTP_X_AUTH_TOKEN'])) {
        return trim((string)$_SERVER['HTTP_X_AUTH_TOKEN']);
    }

    $authHeader = $_SERVER['HTTP_AUTHORIZATION']
        ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION']
        ?? '';
    if ($authHeader === '' && function_exists('getallheaders')) {
        $headers = getallheaders();
        foreach ($headers as $key => $value) {
            if (strtolower((string)$key) === 'x-auth-token') {
                return trim((string)$value);
            }
            if (strtolower((string)$key) === 'authorization') {
                $authHeader = (string)$value;
            }
        }
    }

    if (stripos($authHeader, 'Bearer ') === 0) {
        return trim(substr($authHeader, 7));
    }

    if (!empty($_GET['token'])) {
        return trim((string)$_GET['token']);
    }

    return null;
}

/**
 * Verify token signature, expiry, and ensure the user still exists in MySQL.
 */
function requireAuth(): array
{
    $token = extractBearerToken();
    if ($token === null || $token === '') {
        jsonError('Authentication required. Please sign in.', 401);
    }

    $parts = explode('.', $token);
    if (count($parts) !== 2) {
        jsonError('Invalid authentication token.', 401);
    }

    [$encodedPayload, $encodedSig] = $parts;
    $expectedSig = base64UrlEncode(hash_hmac('sha256', $encodedPayload, APP_SECRET, true));
    if (!hash_equals($expectedSig, $encodedSig)) {
        jsonError('Invalid authentication token signature.', 401);
    }

    $payloadJson = base64UrlDecode($encodedPayload);
    $payload = $payloadJson !== false ? json_decode($payloadJson, true) : null;
    if (!is_array($payload) || empty($payload['user_id']) || empty($payload['exp'])) {
        jsonError('Malformed authentication token.', 401);
    }

    if ((int)$payload['exp'] < time()) {
        jsonError('Session expired. Please sign in again.', 401);
    }

    $pdo = getDb();
    $stmt = $pdo->prepare('SELECT user_id, full_name, username, role FROM users WHERE user_id = ? LIMIT 1');
    $stmt->execute([(int)$payload['user_id']]);
    $user = $stmt->fetch();
    if (!$user) {
        jsonError('Authenticated account no longer exists.', 401);
    }

    $user['user_id'] = (int)$user['user_id'];
    return $user;
}

/**
 * Require the authenticated user to hold a specific role.
 */
function requireRole(array $user, string $requiredRole): void
{
    if (($user['role'] ?? '') !== $requiredRole) {
        jsonError('Access denied. This action requires the ' . $requiredRole . ' role.', 403);
    }
}

/**
 * Validate and store an uploaded PDF file into /uploads/.
 * Returns relative path stored in print_requests.file_path, e.g. "uploads/req_1_...pdf".
 */
function saveUploadedPdf(array $fileInfo, int $requesterId): string
{
    $errorCode = $fileInfo['error'] ?? UPLOAD_ERR_NO_FILE;
    if ($errorCode !== UPLOAD_ERR_OK) {
        jsonError('PDF upload failed (error code ' . $errorCode . ').', 400);
    }

    $tmpName = $fileInfo['tmp_name'] ?? '';
    if ($tmpName === '' || !is_uploaded_file($tmpName)) {
        jsonError('Invalid uploaded file.', 400);
    }

    $size = (int)($fileInfo['size'] ?? 0);
    if ($size <= 0) {
        jsonError('Uploaded PDF file is empty.', 400);
    }
    if ($size > MAX_PDF_BYTES) {
        jsonError('Uploaded PDF exceeds the 10 MB limit.', 400);
    }

    $originalName = (string)($fileInfo['name'] ?? '');
    $ext = strtolower(pathinfo($originalName, PATHINFO_EXTENSION));
    if ($ext !== '' && $ext !== 'pdf') {
        jsonError('Only PDF files (.pdf) are allowed.', 400);
    }

    // Verify PDF magic header bytes (%PDF-)
    $handle = fopen($tmpName, 'rb');
    $header = $handle ? fread($handle, 5) : '';
    if ($handle) {
        fclose($handle);
    }
    if ($header !== '%PDF-') {
        jsonError('Uploaded file is not a valid PDF document.', 400);
    }

    if (!is_dir(UPLOAD_DIR) && !mkdir(UPLOAD_DIR, 0755, true)) {
        jsonError('Server failed to prepare PDF upload directory.', 500);
    }

    try {
        $randomSuffix = bin2hex(random_bytes(6));
    } catch (Exception $e) {
        $randomSuffix = uniqid('', true);
    }

    $safeFileName = sprintf('req_%d_%d_%s.pdf', $requesterId, time(), $randomSuffix);
    $destination = UPLOAD_DIR . '/' . $safeFileName;

    if (!move_uploaded_file($tmpName, $destination)) {
        jsonError('Failed to save uploaded PDF file on server.', 500);
    }

    return 'uploads/' . $safeFileName;
}

/**
 * Validate job metadata fields shared by submit_job and edit_job.
 */
function validateJobFields(array $input): array
{
    $documentTitle = trim((string)($input['document_title'] ?? ''));
    $pageCount = filter_var($input['page_count'] ?? null, FILTER_VALIDATE_INT);
    $copies = filter_var($input['copies'] ?? null, FILTER_VALIDATE_INT);
    $printMode = trim((string)($input['print_mode'] ?? ''));

    if ($documentTitle === '' || strlen($documentTitle) > 255) {
        jsonError('Document title is required (max 255 characters).', 400);
    }
    if ($pageCount === false || $pageCount < 1 || $pageCount > 100000) {
        jsonError('Page count must be a positive whole number.', 400);
    }
    if ($copies === false || $copies < 1 || $copies > 10000) {
        jsonError('Number of copies must be a positive whole number.', 400);
    }
    if (!in_array($printMode, ['black_and_white', 'colour'], true)) {
        jsonError('Print mode must be black_and_white or colour.', 400);
    }

    return [
        'document_title' => $documentTitle,
        'page_count' => (int)$pageCount,
        'copies' => (int)$copies,
        'print_mode' => $printMode,
    ];
}

/**
 * Fetch a print_request row by ID or terminate with 404.
 */
function fetchJobOrFail(PDO $pdo, int $requestId): array
{
    if ($requestId <= 0) {
        jsonError('Valid request_id is required.', 400);
    }

    $stmt = $pdo->prepare(
        'SELECT pr.request_id, pr.requester_id, u.full_name AS requester_name,
                pr.document_title, pr.page_count, pr.copies, pr.print_mode,
                pr.file_path, pr.status, pr.created_at, pr.deleted_at
         FROM print_requests pr
         INNER JOIN users u ON u.user_id = pr.requester_id
         WHERE pr.request_id = ?
         LIMIT 1'
    );
    $stmt->execute([$requestId]);
    $job = $stmt->fetch();
    if (!$job) {
        jsonError('Print request not found.', 404);
    }

    return $job;
}

/**
 * Format a print_requests database row into a consistent API JSON object.
 */
function formatJobPayload(array $row): array
{
    $isCancelled = $row['deleted_at'] !== null;
    return [
        'request_id' => (int)$row['request_id'],
        'requester_id' => (int)$row['requester_id'],
        'requester_name' => (string)$row['requester_name'],
        'document_title' => (string)$row['document_title'],
        'page_count' => (int)$row['page_count'],
        'copies' => (int)$row['copies'],
        'print_mode' => (string)$row['print_mode'],
        'file_path' => (string)$row['file_path'],
        'status' => (string)$row['status'],
        'display_status' => $isCancelled ? 'cancelled' : (string)$row['status'],
        'created_at' => (string)$row['created_at'],
        'deleted_at' => $row['deleted_at'],
    ];
}
