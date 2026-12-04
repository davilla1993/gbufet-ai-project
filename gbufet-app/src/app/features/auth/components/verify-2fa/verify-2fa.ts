import { Component, OnInit, OnDestroy, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { TwoFaService } from '../../services/two-fa.service';
import { ERROR_CODES } from '../../../shared/models/error-codes';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  selector: 'app-verify-2fa',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './verify-2fa.html',
  styleUrl: './verify-2fa.scss'
})
export class VerifyTwoFaComponent implements OnInit, OnDestroy {
  digits = signal<string[]>(['', '', '', '', '', '']);

  loading     = signal(false);
  resending   = signal(false);
  error       = signal<string | null>(null);
  resendMsg   = signal<string | null>(null);
  /** Session fermée côté serveur (trop d'essais, renvois épuisés, expiration) : seule la reconnexion reste possible. */
  sessionClosed = signal(false);

  secondsLeft = signal(0);
  /** Secondes avant de pouvoir redemander un code (même délai que le serveur). */
  resendIn    = signal(0);
  private timerHandle?: ReturnType<typeof setInterval>;

  maskedEmail = computed(() => this.authService.pendingMfaEmail());

  get code() { return this.digits().join(''); }

  get timeDisplay() {
    const s = this.secondsLeft();
    const m = Math.floor(s / 60).toString().padStart(2, '0');
    const sec = (s % 60).toString().padStart(2, '0');
    return `${m}:${sec}`;
  }

  get isExpired() { return this.secondsLeft() <= 0; }

  constructor(
    private authService: AuthService,
    private twoFaService: TwoFaService,
    private router: Router
  ) {}

  ngOnInit() {
    if (!this.authService.pendingMfaToken()) {
      this.router.navigate(['/login']);
      return;
    }
    this.secondsLeft.set(this.authService.pendingMfaTtl() * 60);
    this.resendIn.set(this.authService.pendingMfaResendCooldown());
    this.startCountdown();
  }

  ngOnDestroy() {
    clearInterval(this.timerHandle);
  }

  onDigitInput(event: Event, index: number) {
    const input = event.target as HTMLInputElement;
    const value = input.value.replace(/\D/g, '').slice(-1);
    input.value = value;

    this.digits.update(d => {
      const next = [...d];
      next[index] = value;
      return next;
    });

    if (value && index < 5) {
      const nextInput = document.getElementById(`otp-${index + 1}`) as HTMLInputElement;
      nextInput?.focus();
    }

    if (this.code.length === 6) this.submit();
  }

  onDigitKeydown(event: KeyboardEvent, index: number) {
    if (event.key === 'Backspace' && !this.digits()[index] && index > 0) {
      const prevInput = document.getElementById(`otp-${index - 1}`) as HTMLInputElement;
      prevInput?.focus();
    }
  }

  onPaste(event: ClipboardEvent) {
    event.preventDefault();
    const text = event.clipboardData?.getData('text') ?? '';
    const nums = text.replace(/\D/g, '').slice(0, 6).split('');
    this.digits.update(() => {
      const next = ['', '', '', '', '', ''];
      nums.forEach((n, i) => { next[i] = n; });
      return next;
    });
    const lastFilled = Math.min(nums.length, 5);
    (document.getElementById(`otp-${lastFilled}`) as HTMLInputElement)?.focus();
    if (nums.length === 6) setTimeout(() => this.submit(), 100);
  }

  submit() {
    if (this.code.length !== 6 || this.loading()) return;
    const tempToken = this.authService.pendingMfaToken();
    if (!tempToken) { this.router.navigate(['/login']); return; }

    this.loading.set(true);
    this.error.set(null);

    this.twoFaService.verify(tempToken, this.code).subscribe({
      next: (response) => {
        this.authService.completeLogin(response);
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.handleError(err, 'Code incorrect ou expiré.');
        this.loading.set(false);
        if (!this.sessionClosed()) this.clearDigits();
      }
    });
  }

  resend() {
    const tempToken = this.authService.pendingMfaToken();
    if (!tempToken || this.resending()) return;

    this.resending.set(true);
    this.resendMsg.set(null);
    this.error.set(null);

    this.twoFaService.resend(tempToken).subscribe({
      next: () => {
        this.resendMsg.set('Un nouveau code a été envoyé à votre adresse email.');
        this.secondsLeft.set(this.authService.pendingMfaTtl() * 60);
        this.resendIn.set(this.authService.pendingMfaResendCooldown());
        this.resending.set(false);
        this.clearDigits();
        (document.getElementById('otp-0') as HTMLInputElement)?.focus();
      },
      error: (err) => {
        this.handleError(err, 'Impossible de renvoyer le code.');
        this.resending.set(false);
      }
    });
  }

  backToLogin() {
    this.router.navigate(['/login']);
  }

  private handleError(err: HttpErrorResponse, fallback: string) {
    this.error.set(err?.error?.message ?? fallback);
    if (err?.error?.code === ERROR_CODES.OTP_SESSION_CLOSED) {
      this.sessionClosed.set(true);
      clearInterval(this.timerHandle);
    }
  }

  private startCountdown() {
    this.timerHandle = setInterval(() => {
      this.secondsLeft.update(s => Math.max(0, s - 1));
      this.resendIn.update(s => Math.max(0, s - 1));
    }, 1000);
  }

  private clearDigits() {
    this.digits.set(['', '', '', '', '', '']);
    setTimeout(() => (document.getElementById('otp-0') as HTMLInputElement)?.focus(), 50);
  }
}