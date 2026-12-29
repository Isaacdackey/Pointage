import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { ApiRestResponse, UserRole } from './auth.service';
import {
  Alert,
  AlertStatus,
  GeoSite,
  MaintenanceRecord,
  Mission,
  MissionStatus,
  ScheduledDeadline,
  ScheduledDeadlineType,
  SiteVisitLog,
  Vehicle
} from '../models/fleet.models';

export interface BackendUserResponse {
  id: number;
  fullName: string;
  email: string;
  role: UserRole;
  roleLabel: string;
  phone?: string;
  location?: string;
  active: boolean;
  canDelete: boolean;
  lastLogin?: string;
  createdAt?: string;
}

export interface CreateUserPayload {
  fullName: string;
  email: string;
  role: UserRole;
  phone?: string;
  location?: string;
  password: string;
}

export interface BackendDeadline {
  id: number;
  vehicleId: number;
  vehicleReg: string;
  type: ScheduledDeadlineType;
  title: string;
  dueDate: string;
  reminderLeadDays: number;
  odometerDueKm?: number;
  providerOrPolicyNumber?: string;
  notes?: string;
  status: 'VALIDE' | 'A_PREVOIR' | 'URGENT' | 'EXPIRE';
}

export interface CreateDeadlinePayload {
  vehicleId: number;
  type: ScheduledDeadlineType;
  title: string;
  dueDate: string;
  reminderLeadDays: number;
  odometerDueKm?: number;
  providerOrPolicyNumber?: string;
  notes?: string;
}

/**
 * Client HTTP centralise vers l'API REST Spring Boot (PointageBack).
 * Inclut les adaptateurs de contrat (ex: DeadlineStatus / providerOrPolicyNumber).
 */
@Injectable({
  providedIn: 'root'
})
export class ApiService {
  private http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  // --- Utilisateurs ---
  getUsers(): Observable<BackendUserResponse[]> {
    return this.http.get<ApiRestResponse<BackendUserResponse[]>>(`${this.baseUrl}/users`)
      .pipe(map(res => res.data ?? []));
  }

  createUser(payload: CreateUserPayload): Observable<BackendUserResponse> {
    return this.http.post<ApiRestResponse<BackendUserResponse>>(`${this.baseUrl}/users`, payload)
      .pipe(map(res => res.data));
  }

  // --- Flotte ---
  getVehicles(): Observable<Vehicle[]> {
    return this.http.get<ApiRestResponse<Vehicle[]>>(`${this.baseUrl}/fleet/vehicles`)
      .pipe(map(res => (res.data ?? []).map(v => ({ ...v, id: String(v.id) }))));
  }

  deleteVehicle(id: string): Observable<void> {
    return this.http.delete<ApiRestResponse<void>>(`${this.baseUrl}/fleet/vehicles/${id}`)
      .pipe(map(() => undefined));
  }

  // --- Missions ---
  getMissions(): Observable<Mission[]> {
    return this.http.get<ApiRestResponse<Mission[]>>(`${this.baseUrl}/missions`)
      .pipe(map(res => (res.data ?? []).map(m => ({ ...m, id: String(m.id), vehicleId: String(m.vehicleId), driverId: String(m.driverId) }))));
  }

  updateMissionStatus(id: string, status: MissionStatus): Observable<Mission> {
    const params = new HttpParams().set('status', status);
    return this.http.patch<ApiRestResponse<Mission>>(`${this.baseUrl}/missions/${id}/status`, null, { params })
      .pipe(map(res => ({ ...res.data, id: String(res.data.id) })));
  }

  exportMissionsCsv(): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/missions/export/csv`, { responseType: 'blob' });
  }

  // --- Sites & Visites ---
  getSites(): Observable<GeoSite[]> {
    return this.http.get<ApiRestResponse<GeoSite[]>>(`${this.baseUrl}/sites`)
      .pipe(map(res => (res.data ?? []).map(s => ({ ...s, id: String(s.id) }))));
  }

  getSiteVisits(): Observable<SiteVisitLog[]> {
    return this.http.get<ApiRestResponse<SiteVisitLog[]>>(`${this.baseUrl}/sites/visits/logs`)
      .pipe(map(res => (res.data ?? []).map(v => ({ ...v, id: String(v.id), siteId: String(v.siteId) }))));
  }

  // --- Alertes ---
  getAlerts(): Observable<Alert[]> {
    return this.http.get<ApiRestResponse<Alert[]>>(`${this.baseUrl}/alerts`)
      .pipe(map(res => (res.data ?? []).map(a => ({ ...a, id: String(a.id), vehicleId: String(a.vehicleId) }))));
  }

  updateAlertStatus(
    id: string,
    status: AlertStatus,
    details?: { assignedTo?: string; actionType?: string; resolutionNote?: string }
  ): Observable<Alert> {
    let params = new HttpParams().set('status', status);
    if (details?.assignedTo) params = params.set('assignedTo', details.assignedTo);
    if (details?.actionType) params = params.set('actionType', details.actionType);
    if (details?.resolutionNote) params = params.set('resolutionNote', details.resolutionNote);

    return this.http.patch<ApiRestResponse<Alert>>(`${this.baseUrl}/alerts/${id}/status`, null, { params })
      .pipe(map(res => ({ ...res.data, id: String(res.data.id) })));
  }

  // --- Maintenance & Echeances (avec mapping contrat Front <-> Back) ---
  getMaintenanceRecords(): Observable<MaintenanceRecord[]> {
    return this.http.get<ApiRestResponse<MaintenanceRecord[]>>(`${this.baseUrl}/maintenance`)
      .pipe(map(res => (res.data ?? []).map(r => ({ ...r, id: String(r.id), vehicleId: String(r.vehicleId) }))));
  }

  getDeadlines(type?: ScheduledDeadlineType): Observable<ScheduledDeadline[]> {
    const params = type ? new HttpParams().set('type', type) : undefined;
    return this.http.get<ApiRestResponse<BackendDeadline[]>>(`${this.baseUrl}/deadlines`, { params })
      .pipe(map(res => (res.data ?? []).map(d => this.mapDeadlineFromApi(d))));
  }

  createDeadline(payload: CreateDeadlinePayload): Observable<ScheduledDeadline> {
    return this.http.post<ApiRestResponse<BackendDeadline>>(`${this.baseUrl}/deadlines`, payload)
      .pipe(map(res => this.mapDeadlineFromApi(res.data)));
  }

  mapDeadlineFromApi(d: BackendDeadline): ScheduledDeadline {
    const statusMap: Record<BackendDeadline['status'], ScheduledDeadline['status']> = {
      VALIDE: 'A_JOUR',
      A_PREVOIR: 'A_VENIR',
      URGENT: 'EN_ALERTE',
      EXPIRE: 'EXPIREE'
    };

    return {
      id: String(d.id),
      vehicleId: String(d.vehicleId),
      vehicleReg: d.vehicleReg,
      type: d.type,
      title: d.title,
      dueDate: d.dueDate,
      reminderLeadDays: d.reminderLeadDays,
      odometerDueKm: d.odometerDueKm,
      provider: d.providerOrPolicyNumber,
      notes: d.notes,
      status: statusMap[d.status] ?? 'A_VENIR'
    };
  }
}
