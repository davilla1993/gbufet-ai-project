import { Component, OnInit, inject, signal } from '@angular/core';
import { AuditLogDTO } from '../../models/audit-log.model';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule } from '@angular/forms';
import { AuditEcranService } from '../../services/audit-ecran.service';
import {
  ACTIONS, ENTITY_TYPES, PAGE_SIZES, STATUTS,
  actionLabel, entityLabel, fmtDate, fmtIp, statusClass, statusLabel,
} from '../../utils/audit-format';
import { dateEdition } from '../../utils/audit-print';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ChampInvalideDirective } from '../../../shared/directives/champ-invalide';

@Component({
  selector: 'app-audit',
  standalone: true,
  imports: [ChampInvalideDirective, ModaleDirective, CommonModule, ReactiveFormsModule],
  providers: [AuditEcranService],
  templateUrl: './audit.html',
  styleUrl: './audit.scss',
})
export class AuditComponent implements OnInit {
  readonly ecran = inject(AuditEcranService);

  // Valeurs et libellés d'affichage (utilitaires purs) exposés au template
  readonly PAGE_SIZES   = PAGE_SIZES;
  readonly STATUTS      = STATUTS;
  readonly ENTITY_TYPES = ENTITY_TYPES;
  readonly ACTIONS      = ACTIONS;
  readonly statusClass  = statusClass;
  readonly statusLabel  = statusLabel;
  readonly entityLabel  = entityLabel;
  readonly actionLabel  = actionLabel;
  readonly fmtDate      = fmtDate;
  readonly fmtIp        = fmtIp;

  today = dateEdition();

  /** Événement affiché dans la fenêtre de détail. */
  readonly detail = signal<AuditLogDTO | null>(null);

  ngOnInit(): void {
    this.ecran.load();
  }
}
