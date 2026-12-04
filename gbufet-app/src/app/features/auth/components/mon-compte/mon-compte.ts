import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService, UserProfile } from '../../services/auth.service';

@Component({
  selector: 'app-mon-compte',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './mon-compte.html',
  styleUrl: './mon-compte.scss'
})
export class MonCompteComponent implements OnInit {
  profile  = signal<UserProfile | null>(null);
  loading  = signal(true);
  error    = signal<string | null>(null);

  readonly roleMap: Record<string, string> = {
    ADMIN:          'Administrateur',
    OP:             'Ordonnateur Principal',
    OD:             'Ordonnateur Délégué',
    TGE:            'Trésorier Général de l\'État',
    FONDE:          'Fondé de pouvoir',
    CDFM:           'Chef Division Finances',
    CDCF:           'Chef Division Consignation',
    AFM:            'Agent Finances et Matériel',
    ACF:            'Agent Consignation des Fonds',
    AUDITOR:        'Auditeur',
    REF:            'Référent budgétaire',
    DIRECTEUR:      'Directeur de direction',
  };

  constructor(private authService: AuthService) {}

  ngOnInit(): void {
    this.authService.getProfile().subscribe({
      next: p => { this.profile.set(p); this.loading.set(false); },
      error: () => { this.error.set('Impossible de charger le profil.'); this.loading.set(false); }
    });
  }

  get initials(): string {
    const p = this.profile();
    if (!p) return '??';
    return ((p.firstName?.[0] ?? '') + (p.lastName?.[0] ?? '')).toUpperCase();
  }

  roleLabel(role: string): string {
    return this.roleMap[role] ?? role;
  }
}