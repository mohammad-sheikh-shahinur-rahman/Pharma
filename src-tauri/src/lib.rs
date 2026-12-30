//! PharmaPOS Tauri core library.
//! Shared by the desktop binary (`main.rs`) and the mobile (Android/iOS) entry point.

mod database;
mod printer;

use base64::{Engine as _, engine::general_purpose};
use printer::ThermalPrinter;
use serde::{Deserialize, Serialize};
use std::fs;
use std::path::{Path, PathBuf};
use tauri::Manager;

/// Identifier of the app before the PharmaPOS rebrand.
const LEGACY_IDENTIFIER: &str = "com.softdows.boribox";

#[derive(Debug, Deserialize)]
pub struct PrintRequest {
    pub image_base64: String,    // PNG / JPEG Base64 rendered from React Canvas
    pub is_80mm: bool,           // false = 58mm (384 dots), true = 80mm (576 dots)
    pub transport_type: String,  // "usb" | "network" | "spooler"
    pub target_endpoint: String, // e.g. "/dev/usb/lp0" or "192.168.1.150"
}

#[derive(Debug, Serialize)]
pub struct PrintResponse {
    pub success: bool,
    pub bytes_written: usize,
    pub message: String,
}

/// Copy every missing file from one directory tree to another.
/// Existing files in `dst` are never overwritten.
fn copy_dir_all(src: &Path, dst: &Path) -> std::io::Result<()> {
    fs::create_dir_all(dst)?;
    for entry in fs::read_dir(src)? {
        let entry = entry?;
        let file_type = entry.file_type()?;
        let target = dst.join(entry.file_name());
        if file_type.is_dir() {
            copy_dir_all(&entry.path(), &target)?;
        } else if !target.exists() {
            fs::copy(entry.path(), &target)?;
        }
    }
    Ok(())
}

/// Copy data from the old app folder (`com.softdows.boribox`) into the new
/// identifier folder (`com.itamadersomajinc.pharmapos`). This keeps the old
/// desktop SQLite database, backups and webview storage usable after the rename.
/// The old folder is left untouched. Runs once, then writes a marker file.
fn migrate_legacy_app_data(label: &str, new_dir: Result<PathBuf, tauri::Error>) {
    let new_dir = match new_dir {
        Ok(dir) => dir,
        Err(e) => {
            eprintln!("Skipping {} migration: cannot resolve app folder: {}", label, e);
            return;
        }
    };
    let marker = new_dir.join(".legacy_data_migrated");
    if marker.exists() {
        return;
    }
    let Some(parent) = new_dir.parent() else {
        return;
    };
    let old_dir = parent.join(LEGACY_IDENTIFIER);
    if !old_dir.is_dir() {
        return;
    }
    match copy_dir_all(&old_dir, &new_dir) {
        Ok(()) => {
            let _ = fs::write(&marker, format!("Migrated from {}", LEGACY_IDENTIFIER));
            println!(
                "Migrated {} from {} to {}",
                label,
                old_dir.display(),
                new_dir.display()
            );
        }
        Err(e) => {
            eprintln!("Could not migrate {} from {}: {}", label, old_dir.display(), e);
        }
    }
}

/// Tauri Command: Receives pre-rendered Bengali invoice from React UI,
/// rasterizes to 1-bit monochrome ESC/POS "GS v 0" bitmap, and sends directly
/// to physical thermal printer hardware.
#[tauri::command]
async fn print_bengali_receipt(request: PrintRequest) -> Result<PrintResponse, String> {
    // 1. Strip potential data URL prefix ("data:image/png;base64,...")
    let clean_base64 = if let Some(idx) = request.image_base64.find("base64,") {
        &request.image_base64[(idx + 7)..]
    } else {
        &request.image_base64
    };

    // 2. Decode Base64 to image bytes
    let image_bytes = general_purpose::STANDARD
        .decode(clean_base64)
        .map_err(|e| format!("Base64 decoding failed: {}", e))?;

    // 3. Load image into memory buffer
    let img = image::load_from_memory(&image_bytes)
        .map_err(|e| format!("Failed to parse image from memory: {}", e))?;

    // 4. Rasterize to 1-bit ESC/POS binary stream
    let printer = ThermalPrinter::new(request.is_80mm);
    let escpos_payload = printer.rasterize_image(&img)?;
    let payload_len = escpos_payload.len();

    // 5. Send to hardware device depending on transport type
    match request.transport_type.as_str() {
        "network" => {
            printer.print_to_network_endpoint(&request.target_endpoint, &escpos_payload)?;
        }
        "usb" => {
            printer.print_to_usb_endpoint(&request.target_endpoint, &escpos_payload)?;
        }
        _ => {
            // Default: Fallback to USB or Linux device
            printer.print_to_usb_endpoint(&request.target_endpoint, &escpos_payload)?;
        }
    }

    Ok(PrintResponse {
        success: true,
        bytes_written: payload_len,
        message: "ইনভয়েস সফলভাবে থার্মাল প্রিন্টারে মুদ্রিত হয়েছে।".to_string(),
    })
}

// -----------------------------------------------------------------------------
// Native SQLite commands used by src/services/dbApi.ts
// -----------------------------------------------------------------------------

/// List every record of one collection (newest write first).
#[tauri::command]
fn db_list(
    collection: String,
    db: tauri::State<'_, database::Database>,
) -> Result<Vec<serde_json::Value>, String> {
    db.list(&collection)
}

/// Insert or replace one record of a collection.
#[tauri::command]
fn db_put(
    collection: String,
    id: String,
    data: serde_json::Value,
    db: tauri::State<'_, database::Database>,
) -> Result<(), String> {
    db.put(&collection, &id, &data)
}

/// Delete one record of a collection.
#[tauri::command]
fn db_delete(
    collection: String,
    id: String,
    db: tauri::State<'_, database::Database>,
) -> Result<(), String> {
    db.delete(&collection, &id)
}

/// Read a small key/value flag.
#[tauri::command]
fn db_get_meta(
    key: String,
    db: tauri::State<'_, database::Database>,
) -> Result<Option<String>, String> {
    db.get_meta(&key)
}

/// Write a small key/value flag.
#[tauri::command]
fn db_set_meta(
    key: String,
    value: String,
    db: tauri::State<'_, database::Database>,
) -> Result<(), String> {
    db.set_meta(&key, &value)
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .setup(|app| {
            // Keep old desktop data usable after the identifier change.
            migrate_legacy_app_data("app data", app.path().app_data_dir());
            migrate_legacy_app_data("app local data", app.path().app_local_data_dir());

            // Open the native SQLite database inside the app data folder.
            match app.path().app_data_dir() {
                Ok(dir) => {
                    if let Err(e) = fs::create_dir_all(&dir) {
                        eprintln!("Could not create app data folder: {}", e);
                    } else {
                        let db_path = dir.join("pharmapos.db");
                        match database::Database::open(&db_path) {
                            Ok(db) => {
                                app.manage(db);
                            }
                            Err(e) => {
                                eprintln!("Could not open database {}: {}", db_path.display(), e);
                            }
                        }
                    }
                }
                Err(e) => eprintln!("Could not resolve app data folder: {}", e),
            }
            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            print_bengali_receipt,
            db_list,
            db_put,
            db_delete,
            db_get_meta,
            db_set_meta
        ])
        .run(tauri::generate_context!())
        .expect("error while running PharmaPOS desktop application");
}
