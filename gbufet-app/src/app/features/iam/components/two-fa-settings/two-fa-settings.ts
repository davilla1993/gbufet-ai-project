import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TwoFaService } from '../../../auth/services/two-fa.service';
import { ModaleDirective } from '../../../shared/components/modale/modale';

@Component({
  selector: 'app-two-fa-settings',
  standalone: true,
  imports: [ModaleDirective, CommonModule],
  templateUrl: './two-fa-settings.html',
  styleUrl: './two-fa-settings.scss'
})
export class TwoFaSettingsComponent implements OnInit {
  enabled       = signal(false);
  loading       = signal(true);
  toggling      = signal(false);
  error         = signal<string | null>(null);
  successMsg    = signal<string | null>(null);
  confirmModal  = signal<{ action: 'enable' | 'disable' } | null>(null);

  constructor(private twoFaService: TwoFaService) {}

  ngOnInit() {
    this.loadStatus();
  }

  private loadStatus() {
    this.loading.set(true);
    this.twoFaService.getStatus().subscribe({
      next: (status) => {
        this.enabled.set(status.enabled);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Impossible de charger le statut de la double authentification.');
        this.loading.set(false);
      }
    });
  }

  requestToggle() {
    this.confirmModal.set({ action: this.enabled() ? 'disable' : 'enable' });
  }

  cancelToggle() {
    this.confirmModal.set(null);
  }

  confirmToggle() {
    const newValue = !this.enabled();
    this.confirmModal.set(null);
    this.toggling.set(true);
    this.error.set(null);
    this.successMsg.set(null);

    this.twoFaService.toggle(newValue).subscribe({
      next: (status) => {
        this.enabled.set(status.enabled);
        this.toggling.set(false);
        this.successMsg.set(
          status.enabled
            ? 'La double authentification a été activée.'
            : 'La double authentification a été désactivée.'
        );
        setTimeout(() => this.successMsg.set(null), 4000);
      },
      error: (err) => {
        this.error.set(err?.error?.message ?? 'Erreur lors de la modification.');
        this.toggling.set(false);
      }
    });
  }
}