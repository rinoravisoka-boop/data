<?php
header("Content-Type: application/json; charset=UTF-8");

$host = "127.0.0.1";
$dbname = "voltix_servis";
$username = "root";
$password = "";

try {
    $pdo = new PDO("mysql:host=$host;dbname=$dbname;charset=utf8mb4", $username, $password, [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC
    ]);
} catch (PDOException $e) {
    http_response_code(500);
    echo json_encode(["error" => "Lidhja me databazën dështoi: " . $e->getMessage()]);
    exit;
}
?>
