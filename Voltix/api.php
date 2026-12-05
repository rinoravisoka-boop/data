<?php
require_once "db.php";

$action = $_GET["action"] ?? "";
$input = json_decode(file_get_contents("php://input"), true) ?? [];

switch ($action) {
    // 1. Load all folders with nested visits & items
    case "get_all":
        $foldersStmt = $pdo->query("SELECT id, name, car, serial, reg_date AS date FROM folders ORDER BY id DESC");
        $folders = $foldersStmt->fetchAll();

        $visitsStmt = $pdo->query("SELECT id, folder_id, visit_date AS date, visit_time AS time, km, price_parts AS priceParts, price_total AS priceTotal FROM visits ORDER BY id ASC");
        $visits = $visitsStmt->fetchAll();

        $servisStmt = $pdo->query("SELECT visit_id, item_name AS name, item_value AS value FROM visit_servis_items ORDER BY id ASC");
        $servisItems = $servisStmt->fetchAll();

        $extraStmt = $pdo->query("SELECT visit_id, item_name AS name, unit FROM visit_extra_items ORDER BY id ASC");
        $extraItems = $extraStmt->fetchAll();

        // Group items by visit_id
        $servisByVisit = [];
        foreach ($servisItems as $s) {
            $servisByVisit[$s["visit_id"]][] = ["name" => $s["name"], "value" => $s["value"]];
        }

        $extraByVisit = [];
        foreach ($extraItems as $ex) {
            $extraByVisit[$ex["visit_id"]][] = ["name" => $ex["name"], "unit" => $ex["unit"]];
        }

        // Attach items to visits and group visits by folder_id
        $visitsByFolder = [];
        foreach ($visits as $v) {
            $vid = $v["id"];
            $v["id"] = (string)$vid;
            $v["servisItems"] = $servisByVisit[$vid] ?? [];
            $v["extraItems"] = $extraByVisit[$vid] ?? [];
            $visitsByFolder[$v["folder_id"]][] = $v;
        }

        foreach ($folders as &$f) {
            $fid = $f["id"];
            $f["id"] = (string)$fid;
            $f["visits"] = $visitsByFolder[$fid] ?? [];
        }

        echo json_encode($folders);
        break;

    // 2. Create a new client folder
    case "create_folder":
        $stmt = $pdo->prepare("INSERT INTO folders (name, car, serial, reg_date) VALUES (?, ?, ?, ?)");
        $stmt->execute([
            trim($input["name"] ?? ""),
            trim($input["car"] ?? ""),
            trim($input["serial"] ?? ""),
            $input["date"] ?? date("Y-m-d")
        ]);
        echo json_encode(["id" => (string)$pdo->lastInsertId()]);
        break;

    // 3. Delete a client folder
    case "delete_folder":
        $stmt = $pdo->prepare("DELETE FROM folders WHERE id = ?");
        $stmt->execute([$input["id"] ?? 0]);
        echo json_encode(["success" => true]);
        break;

    // 4. Add a new service visit
    case "add_visit":
        $pdo->beginTransaction();
        try {
            $stmt = $pdo->prepare("INSERT INTO visits (folder_id, visit_date, visit_time, km, price_parts, price_total) VALUES (?, ?, ?, ?, ?, ?)");
            $stmt->execute([
                $input["folder_id"],
                $input["date"],
                $input["time"],
                $input["km"] ?? "",
                $input["priceParts"] ?? "",
                $input["priceTotal"] ?? ""
            ]);
            $visitId = $pdo->lastInsertId();

            if (!empty($input["servisItems"])) {
                $sStmt = $pdo->prepare("INSERT INTO visit_servis_items (visit_id, item_name, item_value) VALUES (?, ?, ?)");
                foreach ($input["servisItems"] as $item) {
                    $sStmt->execute([$visitId, $item["name"], $item["value"] ?? ""]);
                }
            }

            if (!empty($input["extraItems"])) {
                $eStmt = $pdo->prepare("INSERT INTO visit_extra_items (visit_id, item_name, unit) VALUES (?, ?, ?)");
                foreach ($input["extraItems"] as $ex) {
                    $eStmt->execute([$visitId, $ex["name"], $ex["unit"] ?? "copë"]);
                }
            }

            $pdo->commit();
            echo json_encode(["id" => (string)$visitId]);
        } catch (Exception $e) {
            $pdo->rollBack();
            http_response_code(500);
            echo json_encode(["error" => $e->getMessage()]);
        }
        break;

    // 5. Delete a single visit
    case "delete_visit":
        $stmt = $pdo->prepare("DELETE FROM visits WHERE id = ?");
        $stmt->execute([$input["id"] ?? 0]);
        echo json_encode(["success" => true]);
        break;

    // 6. Import JSON backup into MySQL
    case "import_json":
        if (!is_array($input)) {
            http_response_code(400);
            echo json_encode(["error" => "Formati JSON i gabuar"]);
            exit;
        }
        $pdo->beginTransaction();
        try {
            $fStmt = $pdo->prepare("INSERT INTO folders (name, car, serial, reg_date) VALUES (?, ?, ?, ?)");
            $vStmt = $pdo->prepare("INSERT INTO visits (folder_id, visit_date, visit_time, km, price_parts, price_total) VALUES (?, ?, ?, ?, ?, ?)");
            $sStmt = $pdo->prepare("INSERT INTO visit_servis_items (visit_id, item_name, item_value) VALUES (?, ?, ?)");
            $eStmt = $pdo->prepare("INSERT INTO visit_extra_items (visit_id, item_name, unit) VALUES (?, ?, ?)");

            foreach ($input as $folder) {
                $fStmt->execute([
                    $folder["name"] ?? "",
                    $folder["car"] ?? "",
                    $folder["serial"] ?? "",
                    $folder["date"] ?? date("Y-m-d")
                ]);
                $newFolderId = $pdo->lastInsertId();

                foreach ($folder["visits"] ?? [] as $visit) {
                    $vStmt->execute([
                        $newFolderId,
                        $visit["date"] ?? date("Y-m-d"),
                        $visit["time"] ?? "00:00",
                        $visit["km"] ?? "",
                        $visit["priceParts"] ?? "",
                        $visit["priceTotal"] ?? ""
                    ]);
                    $newVisitId = $pdo->lastInsertId();

                    foreach ($visit["servisItems"] ?? [] as $item) {
                        $sStmt->execute([$newVisitId, $item["name"], $item["value"] ?? ""]);
                    }
                    foreach ($visit["extraItems"] ?? [] as $ex) {
                        $eStmt->execute([$newVisitId, $ex["name"], $ex["unit"] ?? "copë"]);
                    }
                }
            }
            $pdo->commit();
            echo json_encode(["success" => true]);
        } catch (Exception $e) {
            $pdo->rollBack();
            http_response_code(500);
            echo json_encode(["error" => $e->getMessage()]);
        }
        break;

    default:
        http_response_code(400);
        echo json_encode(["error" => "Veprim i panjohur"]);
}
?>
