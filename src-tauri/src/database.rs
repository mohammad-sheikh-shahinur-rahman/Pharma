//! Native SQLite persistence for PharmaPOS.
//!
//! Every app collection (products, batches, sales, users, settings, ...) is
//! stored as JSON rows in a real SQLite database inside the app data folder.
//! On Android this is the app's own private storage, not the WebView browser
//! storage, so data survives restarts, updates and WebView cache clears.

use rusqlite::{params, Connection};
use serde_json::Value;
use std::path::Path;
use std::sync::Mutex;

pub struct Database {
    conn: Mutex<Connection>,
}

impl Database {
    pub fn open(path: &Path) -> Result<Self, String> {
        let conn = Connection::open(path).map_err(|e| format!("cannot open database: {e}"))?;
        conn.execute_batch(
            "PRAGMA journal_mode = WAL;
             PRAGMA synchronous = NORMAL;
             CREATE TABLE IF NOT EXISTS records (
                 collection TEXT NOT NULL,
                 id TEXT NOT NULL,
                 data TEXT NOT NULL,
                 updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                 PRIMARY KEY (collection, id)
             );
             CREATE TABLE IF NOT EXISTS meta (
                 key TEXT PRIMARY KEY,
                 value TEXT NOT NULL
             );",
        )
        .map_err(|e| format!("cannot prepare database: {e}"))?;
        Ok(Self {
            conn: Mutex::new(conn),
        })
    }

    /// List every record of one collection, newest write first.
    pub fn list(&self, collection: &str) -> Result<Vec<Value>, String> {
        let conn = self.conn.lock().map_err(|_| "database is busy".to_string())?;
        let mut stmt = conn
            .prepare("SELECT data FROM records WHERE collection = ?1 ORDER BY rowid DESC")
            .map_err(|e| e.to_string())?;
        let rows = stmt
            .query_map(params![collection], |row| row.get::<_, String>(0))
            .map_err(|e| e.to_string())?;
        let mut items = Vec::new();
        for row in rows {
            let raw = row.map_err(|e| e.to_string())?;
            if let Ok(value) = serde_json::from_str::<Value>(&raw) {
                items.push(value);
            }
        }
        Ok(items)
    }

    /// Insert or replace one record of a collection.
    pub fn put(&self, collection: &str, id: &str, data: &Value) -> Result<(), String> {
        let json = serde_json::to_string(data).map_err(|e| e.to_string())?;
        let conn = self.conn.lock().map_err(|_| "database is busy".to_string())?;
        conn.execute(
            "INSERT OR REPLACE INTO records (collection, id, data, updated_at)
             VALUES (?1, ?2, ?3, CURRENT_TIMESTAMP)",
            params![collection, id, json],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }

    /// Delete one record of a collection.
    pub fn delete(&self, collection: &str, id: &str) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|_| "database is busy".to_string())?;
        conn.execute(
            "DELETE FROM records WHERE collection = ?1 AND id = ?2",
            params![collection, id],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }

    /// Read a small key/value flag (for example the first-run setup flag).
    pub fn get_meta(&self, key: &str) -> Result<Option<String>, String> {
        let conn = self.conn.lock().map_err(|_| "database is busy".to_string())?;
        let mut stmt = conn
            .prepare("SELECT value FROM meta WHERE key = ?1")
            .map_err(|e| e.to_string())?;
        let mut rows = stmt.query(params![key]).map_err(|e| e.to_string())?;
        match rows.next().map_err(|e| e.to_string())? {
            Some(row) => Ok(Some(row.get::<_, String>(0).map_err(|e| e.to_string())?)),
            None => Ok(None),
        }
    }

    /// Write a small key/value flag.
    pub fn set_meta(&self, key: &str, value: &str) -> Result<(), String> {
        let conn = self.conn.lock().map_err(|_| "database is busy".to_string())?;
        conn.execute(
            "INSERT INTO meta (key, value) VALUES (?1, ?2)
             ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            params![key, value],
        )
        .map_err(|e| e.to_string())?;
        Ok(())
    }
}
