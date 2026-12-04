import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';
import { PremierChampInvalideDirective } from '../../../shared/directives/champ-invalide';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [PremierChampInvalideDirective, ChampInvalideDirective, CommonModule, ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.scss'
})
export class LoginComponent implements OnInit {
  loginForm!: FormGroup;
  loading      = signal(false);
  error        = signal<string | null>(null);
  showPassword = signal(false);
  readonly annee = new Date().getFullYear();

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit() {
    this.loginForm = this.fb.group({
      username: ['', [Validators.required]],
      password: ['', [Validators.required]]
    });
  }

  submit() {
    if (this.loginForm.invalid) return;

    this.loading.set(true);
    this.error.set(null);

    const { username, password } = this.loginForm.value;

    this.authService.login(username, password).subscribe({
      next: ({ firstLogin, requiresMfa }) => {
        if (requiresMfa)  { this.router.navigate(['/auth/verify-2fa']); return; }
        if (firstLogin)   { this.router.navigate(['/auth/set-password']); return; }
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.error.set(err?.error?.message ?? 'Identifiants incorrects. Veuillez réessayer.');
        this.loading.set(false);
      },
    });
  }
}

