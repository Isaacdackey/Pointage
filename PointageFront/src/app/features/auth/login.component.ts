import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService, UserRole } from '../../core/services/auth.service';
import { ToastService } from '../../shared/services/toast.service';
import { ThemeService } from '../../core/services/theme.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss'
})
export class LoginComponent {
  private router = inject(Router);
  private authService = inject(AuthService);
  private toastService = inject(ToastService);
  themeService = inject(ThemeService);

  selectedRole: UserRole = 'SUPER_ADMIN';
  username = '';
  password = '';
  rememberMe = true;
  showPassword = false;
  isSubmitting = false;

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  selectRole(role: UserRole): void {
    this.selectedRole = role;
    // Prefill uniquement l'identifiant (jamais de contournement de mot de passe)
    this.username = role === 'SUPER_ADMIN' ? 'admin@geofleet.sn' : 'logistique@geofleet.sn';
    this.password = '';
  }

  onSubmit(): void {
    const email = this.username.trim();
    if (!email || !this.password) {
      this.toastService.error('Veuillez renseigner votre adresse e-mail et votre mot de passe.');
      return;
    }

    if (this.isSubmitting) return;
    this.isSubmitting = true;

    this.authService.loginWithCredentials(email, this.password).subscribe({
      next: session => {
        this.isSubmitting = false;
        this.toastService.success(`Bienvenue ${session.fullName} (${session.roleLabel})`);
        this.router.navigate(['/dashboard']);
      },
      error: (err: HttpErrorResponse) => {
        this.isSubmitting = false;
        if (err.status === 401) {
          this.toastService.error('Identifiants incorrects (e-mail ou mot de passe).');
        } else if (err.status === 429) {
          this.toastService.error('Trop de tentatives. Veuillez patienter une minute.');
        } else {
          this.toastService.error('Impossible de joindre le serveur d\'authentification.');
        }
      }
    });
  }

  onForgotPassword(): void {
    this.toastService.info('Veuillez contacter le support informatique pour réinitialiser vos identifiants.');
  }
}
