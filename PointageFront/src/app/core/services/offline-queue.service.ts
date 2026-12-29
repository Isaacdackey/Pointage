import { Injectable } from '@angular/core';

export interface OfflineEventRecord {
  idempotencyKey: string;
  type: 'DEPART' | 'PAUSE' | 'REPRISE' | 'ARRIVEE' | 'INCIDENT';
  missionId: string;
  comment: string;
  timestamp: string;
}

const DB_NAME = 'geofleet_offline_db';
const DB_VERSION = 1;
const STORE_NAME = 'pending_events';
const FALLBACK_KEY = 'geofleet_driver_offline_queue';

/**
 * File d'attente hors-ligne persistee dans IndexedDB (PWA resilient),
 * avec fallback automatique vers localStorage si IndexedDB est indisponible.
 */
@Injectable({
  providedIn: 'root'
})
export class OfflineQueueService {
  private dbPromise?: Promise<IDBDatabase>;

  private getDb(): Promise<IDBDatabase> | null {
    if (typeof indexedDB === 'undefined') {
      return null;
    }
    if (!this.dbPromise) {
      this.dbPromise = new Promise<IDBDatabase>((resolve, reject) => {
        const req = indexedDB.open(DB_NAME, DB_VERSION);
        req.onupgradeneeded = () => {
          const db = req.result;
          if (!db.objectStoreNames.contains(STORE_NAME)) {
            db.createObjectStore(STORE_NAME, { keyPath: 'idempotencyKey' });
          }
        };
        req.onsuccess = () => resolve(req.result);
        req.onerror = () => reject(req.error);
      });
    }
    return this.dbPromise;
  }

  async getAll(): Promise<OfflineEventRecord[]> {
    const dbP = this.getDb();
    if (!dbP) {
      return this.readFallback();
    }
    try {
      const db = await dbP;
      return await new Promise<OfflineEventRecord[]>((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readonly');
        const req = tx.objectStore(STORE_NAME).getAll();
        req.onsuccess = () => resolve((req.result as OfflineEventRecord[]) ?? []);
        req.onerror = () => reject(req.error);
      });
    } catch {
      return this.readFallback();
    }
  }

  async enqueue(item: OfflineEventRecord): Promise<void> {
    const dbP = this.getDb();
    if (!dbP) {
      const current = this.readFallback();
      current.push(item);
      this.writeFallback(current);
      return;
    }
    try {
      const db = await dbP;
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).put(item);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
    } catch {
      const current = this.readFallback();
      current.push(item);
      this.writeFallback(current);
    }
  }

  async remove(idempotencyKey: string): Promise<void> {
    const dbP = this.getDb();
    if (!dbP) {
      this.writeFallback(this.readFallback().filter(i => i.idempotencyKey !== idempotencyKey));
      return;
    }
    try {
      const db = await dbP;
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(STORE_NAME, 'readwrite');
        tx.objectStore(STORE_NAME).delete(idempotencyKey);
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
    } catch {
      this.writeFallback(this.readFallback().filter(i => i.idempotencyKey !== idempotencyKey));
    }
  }

  private readFallback(): OfflineEventRecord[] {
    try {
      const raw = localStorage.getItem(FALLBACK_KEY);
      return raw ? (JSON.parse(raw) as OfflineEventRecord[]) : [];
    } catch {
      return [];
    }
  }

  private writeFallback(items: OfflineEventRecord[]): void {
    try {
      localStorage.setItem(FALLBACK_KEY, JSON.stringify(items));
    } catch {
      // ignore
    }
  }
}
