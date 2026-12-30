/**
 * dbApi.ts
 * PharmaPOS Production Database API Service
 *
 * Inside the PharmaPOS app (Tauri on Android / desktop) every collection is
 * stored in a native SQLite database through the Rust `db_*` commands.
 * In a plain web browser (website preview) the same data is stored in
 * localStorage as a fallback.
 */

import {
  Product,
  StockBatch,
  SaleTransaction,
  PharmacyExpense,
  SupplierBill,
  CustomerDue,
  CashierClosing,
  AppUser,
  PharmacyProfile,
  SmsGatewayConfig,
  SmsLogEntry,
  BackupConfig,
  BackupSnapshot,
  OnboardingSetupPayload,
} from '../types/pharmacy';

import {
  INITIAL_PRODUCTS,
  INITIAL_BATCHES,
  INITIAL_EXPENSES,
  INITIAL_SUPPLIER_BILLS,
  INITIAL_CUSTOMER_DUES,
  INITIAL_APP_USERS,
  INITIAL_SMS_CONFIG,
  INITIAL_BACKUP_CONFIG,
  INITIAL_PHARMACY_PROFILE,
} from '../data/mockDatabase';

declare global {
  interface Window {
    __TAURI_INTERNALS__?: {
      invoke: <T>(cmd: string, args?: Record<string, unknown>) => Promise<T>;
    };
    __TAURI__?: {
      core?: {
        invoke: <T>(cmd: string, args?: Record<string, unknown>) => Promise<T>;
      };
      invoke?: <T>(cmd: string, args?: Record<string, unknown>) => Promise<T>;
    };
  }
}

/** Native Tauri runtime detection (Tauri v2 exposes __TAURI_INTERNALS__). */
export const isNativeApp: boolean =
  typeof window !== 'undefined' &&
  Boolean(window.__TAURI_INTERNALS__ || window.__TAURI__);

function tauriInvoke<T>(cmd: string, args?: Record<string, unknown>): Promise<T> {
  if (typeof window !== 'undefined') {
    const internals = window.__TAURI_INTERNALS__;
    if (internals && typeof internals.invoke === 'function') {
      return internals.invoke<T>(cmd, args);
    }
    const tauri = window.__TAURI__;
    if (tauri?.core?.invoke) return tauri.core.invoke<T>(cmd, args);
    if (tauri?.invoke) return tauri.invoke<T>(cmd, args);
  }
  return Promise.reject(new Error('Tauri native runtime not detected.'));
}

// -----------------------------------------------------------------------------
// Native SQLite store helpers
// -----------------------------------------------------------------------------

const SINGLETON_ID = 'main';

// On the first native launch the SQLite database is empty. Existing data from the
// older web-storage builds (localStorage) is copied into SQLite once, so no data is lost.
async function nativeList<T>(collection: string, seed?: T[]): Promise<T[]> {
  const rows = await tauriInvoke<T[]>('db_list', { collection });
  if (rows.length === 0 && seed && seed.length > 0) {
    // Seed oldest-last so that the list order is kept (db_list returns newest rowid first).
    for (let i = seed.length - 1; i >= 0; i--) {
      const item = seed[i] as unknown as { id?: string };
      await tauriInvoke('db_put', {
        collection,
        id: String(item.id ?? `seed-${i}`),
        data: seed[i],
      });
    }
    return seed;
  }
  return rows;
}

async function nativePut<T>(collection: string, item: T, id?: string): Promise<void> {
  const record = item as unknown as { id?: string };
  await tauriInvoke('db_put', {
    collection,
    id: String(id ?? record.id ?? SINGLETON_ID),
    data: item,
  });
}

async function nativeRemove(collection: string, id: string): Promise<void> {
  await tauriInvoke('db_delete', { collection, id });
}

async function nativeSingleton<T>(collection: string, seed: T): Promise<T> {
  const rows = await nativeList<T>(collection);
  if (rows.length === 0) {
    await nativePut(collection, seed, SINGLETON_ID);
    return seed;
  }
  return rows[0];
}

// -----------------------------------------------------------------------------
// Browser fallback helpers (localStorage)
// -----------------------------------------------------------------------------

const KEYS = {
  PRODUCTS: 'pharmapos_db_products',
  BATCHES: 'pharmapos_db_batches',
  SALES: 'pharmapos_db_sales',
  EXPENSES: 'pharmapos_db_expenses',
  SUPPLIER_BILLS: 'pharmapos_db_supplier_bills',
  CUSTOMER_DUES: 'pharmapos_db_customer_dues',
  CASHIER_CLOSINGS: 'pharmapos_db_cashier_closings',
  USERS: 'pharmapos_db_users',
  SHOP_PROFILE: 'pharmapos_db_shop_profile',
  SMS_CONFIG: 'pharmapos_db_sms_config',
  SMS_LOGS: 'pharmapos_db_sms_logs',
  BACKUP_CONFIG: 'pharmapos_db_backup_config',
  BACKUP_HISTORY: 'pharmapos_db_backup_history',
  SETUP_COMPLETED: 'pharmapos_db_setup_completed',
};

function readStorage<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw);
  } catch (err) {
    console.warn(`Failed reading storage for ${key}:`, err);
    return fallback;
  }
}

function writeStorage<T>(key: string, data: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(data));
  } catch (err) {
    console.error(`Failed writing storage for ${key}:`, err);
  }
}

function upsert<T extends { id: string }>(list: T[], item: T): T[] {
  const idx = list.findIndex((x) => x.id === item.id);
  if (idx >= 0) {
    const updated = [...list];
    updated[idx] = item;
    return updated;
  }
  return [item, ...list];
}

// -----------------------------------------------------------------------------
// Database API Exports
// -----------------------------------------------------------------------------

export const dbApi = {
  /** True when data is stored in the native SQLite database. */
  isNative: isNativeApp,

  // --- Products ---
  async getProducts(): Promise<Product[]> {
    if (isNativeApp) {
      try {
        return await nativeList<Product>('products', readStorage(KEYS.PRODUCTS, INITIAL_PRODUCTS));
      } catch (err) {
        console.warn('Native getProducts failed, using web storage:', err);
      }
    }
    return readStorage<Product[]>(KEYS.PRODUCTS, INITIAL_PRODUCTS);
  },

  async saveProduct(product: Product): Promise<Product> {
    if (isNativeApp) {
      try {
        await nativePut('products', product);
        return product;
      } catch (err) {
        console.warn('Native saveProduct failed, using web storage:', err);
      }
    }
    const current = readStorage<Product[]>(KEYS.PRODUCTS, INITIAL_PRODUCTS);
    writeStorage(KEYS.PRODUCTS, upsert(current, product));
    return product;
  },

  async deleteProduct(id: string): Promise<boolean> {
    if (isNativeApp) {
      try {
        await nativeRemove('products', id);
        return true;
      } catch (err) {
        console.warn('Native deleteProduct failed, using web storage:', err);
      }
    }
    const current = readStorage<Product[]>(KEYS.PRODUCTS, INITIAL_PRODUCTS);
    writeStorage(
      KEYS.PRODUCTS,
      current.filter((p) => p.id !== id)
    );
    return true;
  },

  // --- Stock Batches ---
  async getBatches(): Promise<StockBatch[]> {
    if (isNativeApp) {
      try {
        return await nativeList<StockBatch>('batches', readStorage(KEYS.BATCHES, INITIAL_BATCHES));
      } catch (err) {
        console.warn('Native getBatches failed, using web storage:', err);
      }
    }
    return readStorage<StockBatch[]>(KEYS.BATCHES, INITIAL_BATCHES);
  },

  async saveBatch(batch: StockBatch): Promise<StockBatch> {
    if (isNativeApp) {
      try {
        await nativePut('batches', batch);
        return batch;
      } catch (err) {
        console.warn('Native saveBatch failed, using web storage:', err);
      }
    }
    const current = readStorage<StockBatch[]>(KEYS.BATCHES, INITIAL_BATCHES);
    writeStorage(KEYS.BATCHES, upsert(current, batch));
    return batch;
  },

  async toggleBatchRecall(batchId: string): Promise<StockBatch[]> {
    if (isNativeApp) {
      try {
        const current = await nativeList<StockBatch>('batches', readStorage(KEYS.BATCHES, INITIAL_BATCHES));
        const updated = current.map((b) =>
          b.id === batchId ? { ...b, is_recalled: !b.is_recalled } : b
        );
        const changed = updated.find((b) => b.id === batchId);
        if (changed) await nativePut('batches', changed);
        return updated;
      } catch (err) {
        console.warn('Native toggleBatchRecall failed, using web storage:', err);
      }
    }
    const current = readStorage<StockBatch[]>(KEYS.BATCHES, INITIAL_BATCHES);
    const updated = current.map((b) =>
      b.id === batchId ? { ...b, is_recalled: !b.is_recalled } : b
    );
    writeStorage(KEYS.BATCHES, updated);
    return updated;
  },

  // --- Sales ---
  async getSales(): Promise<SaleTransaction[]> {
    if (isNativeApp) {
      try {
        return await nativeList<SaleTransaction>('sales', readStorage(KEYS.SALES, []));
      } catch (err) {
        console.warn('Native getSales failed, using web storage:', err);
      }
    }
    return readStorage<SaleTransaction[]>(KEYS.SALES, []);
  },

  async createSale(sale: SaleTransaction): Promise<SaleTransaction> {
    if (isNativeApp) {
      try {
        // 1. Save sale record
        await nativePut('sales', sale);

        // 2. Deduct sold pieces from each allocated stock batch
        const currentBatches = await nativeList<StockBatch>('batches', readStorage(KEYS.BATCHES, INITIAL_BATCHES));
        const updatedBatches = [...currentBatches];
        const changedIds = new Set<string>();
        sale.items.forEach((item) => {
          item.allocated_batches.forEach((alloc) => {
            const idx = updatedBatches.findIndex(
              (b) => b.batch_number === alloc.batch_number && b.product_id === item.product.id
            );
            if (idx >= 0) {
              updatedBatches[idx] = {
                ...updatedBatches[idx],
                available_pieces: Math.max(
                  0,
                  updatedBatches[idx].available_pieces - alloc.pieces_deducted
                ),
              };
              changedIds.add(updatedBatches[idx].id);
            }
          });
        });
        for (const batch of updatedBatches) {
          if (changedIds.has(batch.id)) await nativePut('batches', batch);
        }

        // 3. If credit sale with customer due, insert the due record
        const dueAmount = Math.max(0, sale.net_payable - sale.paid_amount);
        if (dueAmount > 0) {
          const newDue: CustomerDue = {
            id: `due-${Date.now()}`,
            customer_name: sale.customer_name || 'সাধারণ গ্রাহক',
            customer_phone: sale.customer_phone || '',
            invoice_number: sale.invoice_number,
            invoice_date: sale.timestamp.split('T')[0] || new Date().toISOString().split('T')[0],
            total_bill: sale.net_payable,
            paid_amount: sale.paid_amount,
            due_amount: dueAmount,
            status: sale.paid_amount > 0 ? 'PARTIAL' : 'DUE',
          };
          await nativePut('customer_dues', newDue);
        }

        return sale;
      } catch (err) {
        console.warn('Native createSale failed, using web storage:', err);
      }
    }

    // Web storage path
    const currentSales = readStorage<SaleTransaction[]>(KEYS.SALES, []);
    writeStorage(KEYS.SALES, [sale, ...currentSales]);

    const currentBatches = readStorage<StockBatch[]>(KEYS.BATCHES, INITIAL_BATCHES);
    const updatedBatches = [...currentBatches];
    sale.items.forEach((item) => {
      item.allocated_batches.forEach((alloc) => {
        const idx = updatedBatches.findIndex(
          (b) => b.batch_number === alloc.batch_number && b.product_id === item.product.id
        );
        if (idx >= 0) {
          updatedBatches[idx] = {
            ...updatedBatches[idx],
            available_pieces: Math.max(0, updatedBatches[idx].available_pieces - alloc.pieces_deducted),
          };
        }
      });
    });
    writeStorage(KEYS.BATCHES, updatedBatches);

    const dueAmount = Math.max(0, sale.net_payable - sale.paid_amount);
    if (dueAmount > 0) {
      const currentDues = readStorage<CustomerDue[]>(KEYS.CUSTOMER_DUES, INITIAL_CUSTOMER_DUES);
      const newDue: CustomerDue = {
        id: `due-${Date.now()}`,
        customer_name: sale.customer_name || 'সাধারণ গ্রাহক',
        customer_phone: sale.customer_phone || '',
        invoice_number: sale.invoice_number,
        invoice_date: sale.timestamp.split('T')[0] || new Date().toISOString().split('T')[0],
        total_bill: sale.net_payable,
        paid_amount: sale.paid_amount,
        due_amount: dueAmount,
        status: sale.paid_amount > 0 ? 'PARTIAL' : 'DUE',
      };
      writeStorage(KEYS.CUSTOMER_DUES, [newDue, ...currentDues]);
    }

    return sale;
  },

  // --- Expenses ---
  async getExpenses(): Promise<PharmacyExpense[]> {
    if (isNativeApp) {
      try {
        return await nativeList<PharmacyExpense>('expenses', readStorage(KEYS.EXPENSES, INITIAL_EXPENSES));
      } catch (err) {
        console.warn('Native getExpenses failed, using web storage:', err);
      }
    }
    return readStorage<PharmacyExpense[]>(KEYS.EXPENSES, INITIAL_EXPENSES);
  },

  async addExpense(expense: PharmacyExpense): Promise<PharmacyExpense> {
    if (isNativeApp) {
      try {
        await nativePut('expenses', expense);
        return expense;
      } catch (err) {
        console.warn('Native addExpense failed, using web storage:', err);
      }
    }
    const current = readStorage<PharmacyExpense[]>(KEYS.EXPENSES, INITIAL_EXPENSES);
    writeStorage(KEYS.EXPENSES, [expense, ...current]);
    return expense;
  },

  // --- Supplier Bills ---
  async getSupplierBills(): Promise<SupplierBill[]> {
    if (isNativeApp) {
      try {
        return await nativeList<SupplierBill>('supplier_bills', readStorage(KEYS.SUPPLIER_BILLS, INITIAL_SUPPLIER_BILLS));
      } catch (err) {
        console.warn('Native getSupplierBills failed, using web storage:', err);
      }
    }
    return readStorage<SupplierBill[]>(KEYS.SUPPLIER_BILLS, INITIAL_SUPPLIER_BILLS);
  },

  async updateSupplierBill(bill: SupplierBill): Promise<SupplierBill> {
    if (isNativeApp) {
      try {
        await nativePut('supplier_bills', bill);
        return bill;
      } catch (err) {
        console.warn('Native updateSupplierBill failed, using web storage:', err);
      }
    }
    const current = readStorage<SupplierBill[]>(KEYS.SUPPLIER_BILLS, INITIAL_SUPPLIER_BILLS);
    writeStorage(KEYS.SUPPLIER_BILLS, upsert(current, bill));
    return bill;
  },

  // --- Customer Dues ---
  async getCustomerDues(): Promise<CustomerDue[]> {
    if (isNativeApp) {
      try {
        return await nativeList<CustomerDue>('customer_dues', readStorage(KEYS.CUSTOMER_DUES, INITIAL_CUSTOMER_DUES));
      } catch (err) {
        console.warn('Native getCustomerDues failed, using web storage:', err);
      }
    }
    return readStorage<CustomerDue[]>(KEYS.CUSTOMER_DUES, INITIAL_CUSTOMER_DUES);
  },

  async updateCustomerDue(due: CustomerDue): Promise<CustomerDue> {
    if (isNativeApp) {
      try {
        await nativePut('customer_dues', due);
        return due;
      } catch (err) {
        console.warn('Native updateCustomerDue failed, using web storage:', err);
      }
    }
    const current = readStorage<CustomerDue[]>(KEYS.CUSTOMER_DUES, INITIAL_CUSTOMER_DUES);
    writeStorage(KEYS.CUSTOMER_DUES, upsert(current, due));
    return due;
  },

  // --- Cashier Shift Closings ---
  async getCashierClosings(): Promise<CashierClosing[]> {
    if (isNativeApp) {
      try {
        return await nativeList<CashierClosing>('cashier_closings', readStorage(KEYS.CASHIER_CLOSINGS, []));
      } catch (err) {
        console.warn('Native getCashierClosings failed, using web storage:', err);
      }
    }
    return readStorage<CashierClosing[]>(KEYS.CASHIER_CLOSINGS, []);
  },

  async saveCashierClosing(closing: CashierClosing): Promise<CashierClosing> {
    if (isNativeApp) {
      try {
        await nativePut('cashier_closings', closing);
        return closing;
      } catch (err) {
        console.warn('Native saveCashierClosing failed, using web storage:', err);
      }
    }
    const current = readStorage<CashierClosing[]>(KEYS.CASHIER_CLOSINGS, []);
    writeStorage(KEYS.CASHIER_CLOSINGS, [closing, ...current]);
    return closing;
  },

  // --- Users & RBAC ---
  async getUsers(): Promise<AppUser[]> {
    if (isNativeApp) {
      try {
        return await nativeList<AppUser>('users', readStorage(KEYS.USERS, INITIAL_APP_USERS));
      } catch (err) {
        console.warn('Native getUsers failed, using web storage:', err);
      }
    }
    return readStorage<AppUser[]>(KEYS.USERS, INITIAL_APP_USERS);
  },

  async saveUser(user: AppUser): Promise<AppUser> {
    if (isNativeApp) {
      try {
        await nativePut('users', user, user.id);
        return user;
      } catch (err) {
        console.warn('Native saveUser failed, using web storage:', err);
      }
    }
    const current = readStorage<AppUser[]>(KEYS.USERS, INITIAL_APP_USERS);
    const idx = current.findIndex((u) => u.id === user.id || u.username === user.username);
    let updated: AppUser[];
    if (idx >= 0) {
      updated = [...current];
      updated[idx] = user;
    } else {
      updated = [user, ...current];
    }
    writeStorage(KEYS.USERS, updated);
    return user;
  },

  // --- Shop Profile ---
  async getShopProfile(): Promise<PharmacyProfile> {
    if (isNativeApp) {
      try {
        return await nativeSingleton<PharmacyProfile>('shop_profile', readStorage(KEYS.SHOP_PROFILE, INITIAL_PHARMACY_PROFILE));
      } catch (err) {
        console.warn('Native getShopProfile failed, using web storage:', err);
      }
    }
    return readStorage<PharmacyProfile>(KEYS.SHOP_PROFILE, INITIAL_PHARMACY_PROFILE);
  },

  async saveShopProfile(profile: PharmacyProfile): Promise<PharmacyProfile> {
    if (isNativeApp) {
      try {
        await nativePut('shop_profile', profile, SINGLETON_ID);
        return profile;
      } catch (err) {
        console.warn('Native saveShopProfile failed, using web storage:', err);
      }
    }
    writeStorage(KEYS.SHOP_PROFILE, profile);
    return profile;
  },

  // --- SMS Configuration ---
  async getSmsConfig(): Promise<SmsGatewayConfig> {
    if (isNativeApp) {
      try {
        return await nativeSingleton<SmsGatewayConfig>('sms_config', readStorage(KEYS.SMS_CONFIG, INITIAL_SMS_CONFIG));
      } catch (err) {
        console.warn('Native getSmsConfig failed, using web storage:', err);
      }
    }
    return readStorage<SmsGatewayConfig>(KEYS.SMS_CONFIG, INITIAL_SMS_CONFIG);
  },

  async saveSmsConfig(config: SmsGatewayConfig): Promise<SmsGatewayConfig> {
    if (isNativeApp) {
      try {
        await nativePut('sms_config', config, SINGLETON_ID);
        return config;
      } catch (err) {
        console.warn('Native saveSmsConfig failed, using web storage:', err);
      }
    }
    writeStorage(KEYS.SMS_CONFIG, config);
    return config;
  },

  async getSmsLogs(): Promise<SmsLogEntry[]> {
    if (isNativeApp) {
      try {
        return await nativeList<SmsLogEntry>('sms_logs', readStorage(KEYS.SMS_LOGS, []));
      } catch (err) {
        console.warn('Native getSmsLogs failed, using web storage:', err);
      }
    }
    return readStorage<SmsLogEntry[]>(KEYS.SMS_LOGS, []);
  },

  async addSmsLog(log: SmsLogEntry): Promise<SmsLogEntry> {
    if (isNativeApp) {
      try {
        await nativePut('sms_logs', log);
        return log;
      } catch (err) {
        console.warn('Native addSmsLog failed, using web storage:', err);
      }
    }
    const current = readStorage<SmsLogEntry[]>(KEYS.SMS_LOGS, []);
    writeStorage(KEYS.SMS_LOGS, [log, ...current]);
    return log;
  },

  // --- Backup Configuration ---
  async getBackupConfig(): Promise<BackupConfig> {
    if (isNativeApp) {
      try {
        return await nativeSingleton<BackupConfig>('backup_config', readStorage(KEYS.BACKUP_CONFIG, INITIAL_BACKUP_CONFIG));
      } catch (err) {
        console.warn('Native getBackupConfig failed, using web storage:', err);
      }
    }
    return readStorage<BackupConfig>(KEYS.BACKUP_CONFIG, INITIAL_BACKUP_CONFIG);
  },

  async saveBackupConfig(config: BackupConfig): Promise<BackupConfig> {
    if (isNativeApp) {
      try {
        await nativePut('backup_config', config, SINGLETON_ID);
        return config;
      } catch (err) {
        console.warn('Native saveBackupConfig failed, using web storage:', err);
      }
    }
    writeStorage(KEYS.BACKUP_CONFIG, config);
    return config;
  },

  async getBackupHistory(): Promise<BackupSnapshot[]> {
    if (isNativeApp) {
      try {
        return await nativeList<BackupSnapshot>('backup_history', readStorage(KEYS.BACKUP_HISTORY, []));
      } catch (err) {
        console.warn('Native getBackupHistory failed, using web storage:', err);
      }
    }
    return readStorage<BackupSnapshot[]>(KEYS.BACKUP_HISTORY, []);
  },

  async addBackupSnapshot(snapshot: BackupSnapshot): Promise<BackupSnapshot> {
    if (isNativeApp) {
      try {
        await nativePut('backup_history', snapshot);
        return snapshot;
      } catch (err) {
        console.warn('Native addBackupSnapshot failed, using web storage:', err);
      }
    }
    const current = readStorage<BackupSnapshot[]>(KEYS.BACKUP_HISTORY, []);
    writeStorage(KEYS.BACKUP_HISTORY, [snapshot, ...current]);
    return snapshot;
  },

  // --- First-Run & Onboarding ---
  async checkIsFirstRun(): Promise<boolean> {
    if (isNativeApp) {
      try {
        const flag = await tauriInvoke<string | null>('db_get_meta', { key: 'setup_completed' });
        if (flag === null) return true;
        return flag !== 'true';
      } catch (err) {
        console.warn('Native checkIsFirstRun failed, using web storage:', err);
      }
    }
    const flag = localStorage.getItem(KEYS.SETUP_COMPLETED);
    if (flag === null) {
      return true;
    }
    return flag !== 'true';
  },

  async bootstrapFirstTimeSetup(payload: OnboardingSetupPayload): Promise<boolean> {
    if (isNativeApp) {
      try {
        const currentProfile = await nativeSingleton<PharmacyProfile>(
          'shop_profile',
          INITIAL_PHARMACY_PROFILE
        );
        await nativePut(
          'shop_profile',
          {
            ...currentProfile,
            pharmacy_name: payload.pharmacy.pharmacy_name,
            owner_name: payload.pharmacy.owner_name,
            drug_license_no: payload.pharmacy.drug_license_no,
            address: payload.pharmacy.address,
            phone: payload.pharmacy.phone,
            printer_paper_width: payload.pharmacy.printer_paper_width,
            logo_url: payload.pharmacy.logo_url,
          },
          SINGLETON_ID
        );

        const admin: AppUser = {
          id: `usr-admin-${Date.now()}`,
          name: payload.admin.name,
          username: payload.admin.username,
          role: 'SUPER_ADMIN',
          pin: payload.admin.pin,
          phone: payload.admin.phone,
          status: 'ACTIVE',
          created_at: new Date().toISOString().split('T')[0],
        };
        await nativePut('users', admin, admin.id);
        await tauriInvoke('db_set_meta', { key: 'setup_completed', value: 'true' });
        return true;
      } catch (err) {
        console.warn('Native bootstrapFirstTimeSetup failed, using web storage:', err);
      }
    }

    const currentProfile = readStorage<PharmacyProfile>(KEYS.SHOP_PROFILE, INITIAL_PHARMACY_PROFILE);
    const profile: PharmacyProfile = {
      ...currentProfile,
      pharmacy_name: payload.pharmacy.pharmacy_name,
      owner_name: payload.pharmacy.owner_name,
      drug_license_no: payload.pharmacy.drug_license_no,
      address: payload.pharmacy.address,
      phone: payload.pharmacy.phone,
      printer_paper_width: payload.pharmacy.printer_paper_width,
      logo_url: payload.pharmacy.logo_url,
    };
    writeStorage(KEYS.SHOP_PROFILE, profile);

    const admin: AppUser = {
      id: `usr-admin-${Date.now()}`,
      name: payload.admin.name,
      username: payload.admin.username,
      role: 'SUPER_ADMIN',
      pin: payload.admin.pin,
      phone: payload.admin.phone,
      status: 'ACTIVE',
      created_at: new Date().toISOString().split('T')[0],
    };
    const users = readStorage<AppUser[]>(KEYS.USERS, []);
    writeStorage(KEYS.USERS, [admin, ...users.filter((u) => u.username !== admin.username)]);
    writeStorage(KEYS.SETUP_COMPLETED, 'true');
    return true;
  },
};
