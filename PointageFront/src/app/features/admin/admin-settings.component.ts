import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { PageHeaderComponent } from '../../shared/components/page-header/page-header.component';
import { ToastService } from '../../shared/services/toast.service';

import { ModalA11yDirective } from '../../shared/directives/modal-a11y.directive';
import { SnPhoneMaskDirective } from '../../shared/directives/sn-phone-mask.directive';
import { UserRole } from '../../core/services/auth.service';
import { ApiService } from '../../core/services/api.service';
import { HttpErrorResponse } from '@angular/common/http';

interface AuditEntry {
  id: string;
  timestamp: string;
  actor: string;
  role: string;
  action: string;
  targetEntity: string;
  details: string;
  ipAddress: string;
}

export interface ManagedUser {
  id: string;
  fullName: string;
  email: string;
  role: UserRole;
  phone?: string;
  location?: string;
  lastLogin: string;
  status: 'ACTIF' | 'SUSPENDU';
}

@Component({
  selector: 'app-admin-settings',
  standalone: true,
  imports: [CommonModule, FormsModule, PageHeaderComponent, ModalA11yDirective, SnPhoneMaskDirective],
  templateUrl: './admin-settings.component.html',
  styleUrl: './admin-settings.component.scss'
})
export class AdminSettingsComponent implements OnInit {
  private toast = inject(ToastService);
  private apiService = inject(ApiService);

  activeTab: 'AUDIT' | 'THRESHOLDS' | 'USERS' = 'AUDIT';
  isLoadingAuditLogs = false;
  isLoadingUsers = false;

  ngOnInit(): void {
    this.loadFromApi();
  }

  private loadFromApi(): void {
    this.apiService.getSettings().subscribe({
      next: s => {
        this.initialThresholds = {
          maxSpeedKph: s.maxSpeedKph,
          signalLossMinutes: s.signalLossMinutes,
          departureDelayToleranceMinutes: s.departureDelayToleranceMinutes,
          geofenceRadiusMeters: s.geofenceRadiusMeters
        };
        this.thresholds = { ...this.initialThresholds };
        this.isDirty = false;
      },
      error: () => { /* Garde les valeurs affichees si backend temporairement injoignable */ }
    });

    this.isLoadingUsers = true;
    this.apiService.getUsers().subscribe({
      next: list => {
        this.users = list.map(u => ({
          id: String(u.id),
          fullName: u.fullName,
          email: u.email,
          role: u.role,
          phone: u.phone,
          location: u.location,
          lastLogin: u.lastLogin ? new Date(u.lastLogin).toLocaleString('fr-FR') : 'Jamais connecté',
          status: u.active ? 'ACTIF' : 'SUSPENDU'
        }));
        this.isLoadingUsers = false;
      },
      error: () => { this.isLoadingUsers = false; }
    });

    this.isLoadingAuditLogs = true;
    this.apiService.getAuditLogs().subscribe({
      next: logs => {
        this.auditLogs = logs.map(l => ({
          id: String(l.id),
          timestamp: l.occurredAt,
          actor: l.actor,
          role: l.role,
          action: l.action,
          targetEntity: l.targetEntity,
          details: l.details || '',
          ipAddress: l.ipAddress || '-'
        }));
        this.isLoadingAuditLogs = false;
      },
      error: () => { this.isLoadingAuditLogs = false; }
    });
  }

  initialThresholds = {
    maxSpeedKph: 90,
    signalLossMinutes: 15,
    departureDelayToleranceMinutes: 20,
    geofenceRadiusMeters: 500
  };

  thresholds = { ...this.initialThresholds };
  isDirty = false;

  auditLogs: AuditEntry[] = [];

  markDirty(): void {
    this.isDirty =
      this.thresholds.maxSpeedKph !== this.initialThresholds.maxSpeedKph ||
      this.thresholds.signalLossMinutes !== this.initialThresholds.signalLossMinutes ||
      this.thresholds.departureDelayToleranceMinutes !== this.initialThresholds.departureDelayToleranceMinutes ||
      this.thresholds.geofenceRadiusMeters !== this.initialThresholds.geofenceRadiusMeters;
  }

  get isValid(): boolean {
    return (
      this.thresholds.maxSpeedKph >= 40 &&
      this.thresholds.maxSpeedKph <= 150 &&
      this.thresholds.signalLossMinutes >= 5 &&
      this.thresholds.signalLossMinutes <= 120 &&
      this.thresholds.departureDelayToleranceMinutes >= 5 &&
      this.thresholds.departureDelayToleranceMinutes <= 60 &&
      this.thresholds.geofenceRadiusMeters >= 100 &&
      this.thresholds.geofenceRadiusMeters <= 5000
    );
  }

  formatTimestamp(iso: string): string {
    return new Date(iso).toLocaleString('fr-FR');
  }

  saveSettings(): void {
    if (!this.isValid) {
      this.toast.error('Veuillez corriger les valeurs hors limites avant de sauvegarder.');
      return;
    }

    this.apiService.updateSettings({ ...this.thresholds }).subscribe({
      next: saved => {
        this.initialThresholds = {
          maxSpeedKph: saved.maxSpeedKph,
          signalLossMinutes: saved.signalLossMinutes,
          departureDelayToleranceMinutes: saved.departureDelayToleranceMinutes,
          geofenceRadiusMeters: saved.geofenceRadiusMeters
        };
        this.thresholds = { ...this.initialThresholds };
        this.isDirty = false;
        this.toast.success('Seuils et règles de détection enregistrés en base avec succès.');
      },
      error: (err: HttpErrorResponse) => {
        this.toast.error(err.error?.message || 'Erreur lors de l\'enregistrement des seuils.');
      }
    });
  }

  // Gestion des Utilisateurs (Conformité Retranscription 23 Octobre)
  users: ManagedUser[] = [];

  isUserModalOpen = false;
  showPassword = false;

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }
  newUser = {
    fullName: '',
    email: '',
    role: 'USER' as UserRole,
    phone: '',
    location: '',
    password: ''
  };

  openUserModal(): void {
    this.showPassword = false;
    this.newUser = {
      fullName: '',
      email: '',
      role: 'USER',
      phone: '',
      location: 'Dakar Siège',
      password: ''
    };
    this.isUserModalOpen = true;
  }

  closeUserModal(): void {
    this.isUserModalOpen = false;
  }

  saveUser(): void {
    if (!this.newUser.fullName.trim() || !this.newUser.email.trim()) {
      this.toast.error('Veuillez renseigner le nom complet et l\'adresse e-mail.');
      return;
    }

    if (!this.newUser.password || this.newUser.password.length < 6) {
      this.toast.error('Le mot de passe temporaire doit contenir au moins 6 caractères.');
      return;
    }

    this.apiService.createUser({
      fullName: this.newUser.fullName.trim(),
      email: this.newUser.email.trim().toLowerCase(),
      role: this.newUser.role,
      phone: this.newUser.phone.trim() || undefined,
      location: this.newUser.location.trim() || 'Exploitation',
      password: this.newUser.password
    }).subscribe({
      next: created => {
        const mapped: ManagedUser = {
          id: String(created.id),
          fullName: created.fullName,
          email: created.email,
          role: created.role,
          phone: created.phone,
          location: created.location,
          lastLogin: created.lastLogin || 'Jamais connecté',
          status: created.active ? 'ACTIF' : 'SUSPENDU'
        };
        this.users = [mapped, ...this.users];
        this.toast.success(`Compte ${created.fullName} créé avec succès en rôle ${created.role === 'SUPER_ADMIN' ? 'Super Admin' : 'Responsable Logistique'}.`);
        this.closeUserModal();
      },
      error: (err: HttpErrorResponse) => {
        const msg = err.error?.message || 'Erreur lors de la création du compte sur le serveur.';
        this.toast.error(msg);
      }
    });
  }
}
