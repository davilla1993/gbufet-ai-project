import { Component, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import {
  PASSWORD_MIN_LENGTH, PasswordCriteria, PasswordStrength,
  checkPasswordCriteria, isPasswordCompliant, passwordStrength
} from '../../../shared/validators/password-policy';

@Component({
  selector: 'app-set-password',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './set-password.html',
  styleUrl: './set-password.scss'
})
export class SetPasswordComponent {
  newPassword     = '';
  confirmPassword = '';

  showNew     = signal(false);
  showConfirm = signal(false);
  loading     = signal(false);
  error       = signal<string | null>(null);

  readonly minLength = PASSWORD_MIN_LENGTH;

  get criteria(): PasswordCriteria { return checkPasswordCriteria(this.newPassword); }
  get strength(): PasswordStrength { return passwordStrength(this.criteria); }

  get isValid() {
    return isPasswordCompliant(this.newPassword) && this.newPassword === this.confirmPassword;
  }

  constructor(private authService: AuthService, private router: Router) {}

  submit() {
    if (!this.isValid) return;
    this.loading.set(true);
    this.error.set(null);

    this.authService.setPassword(this.newPassword).subscribe({
      next: () => this.router.navigate(['/dashboard']),
      error: (err) => {
        this.error.set(err?.error?.message ?? 'Erreur lors de la définition du mot de passe.');
        this.loading.set(false);
      }
    });
  }
}