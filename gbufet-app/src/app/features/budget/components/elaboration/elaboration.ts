import { Component, OnInit, inject, signal, viewChild } from '@angular/core';
import { AvecSaisieNonEnregistree } from '../../../../core/guards/saisie-non-enregistree.guard';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../auth/services/auth.service';
import { LigneBudgetaireDTO } from '../../models/ligne-budgetaire.model';
import { ElaborationEcranService } from '../../services/elaboration-ecran.service';
import { formatAmount } from '../../utils/budget-format';
import { finalize } from 'rxjs/operators';
import { ouvrirFenetreImpression, printHtmlDocument } from '../../../shared/utils/print-window';
import { EtatComiteService } from '../../services/etat-comite.service';
import { construireEtatComite } from './etat-comite-regles';
import { buildEtatComitePrintHtml } from './etat-comite-print';
import { buildElaborationPrintHtml } from './elaboration-print';
import { buildElaborationCsv, elaborationCsvFilename } from './elaboration-export';
import { downloadTextFile } from '../../../shared/utils/download';
import { LigneEditModalComponent } from './ligne-edit-modal/ligne-edit-modal';
import { LigneDetailModalComponent } from './ligne-detail-modal/ligne-detail-modal';
import { LigneHistoriqueModalComponent } from './ligne-historique-modal/ligne-historique-modal';
import { SaisieLotComponent } from './saisie-lot/saisie-lot';
import { LignesTableComponent } from './lignes-table/lignes-table';
import { ElaborationFiltresComponent } from './elaboration-filtres/elaboration-filtres';
import { ElaborationActionsComponent } from './elaboration-actions/elaboration-actions';
import { afficherNoticeSoumissionDirecteur, afficherNoticeTge, afficherOnglets, libelleDirectionImpression, libelleOnglet } from './elaboration-regles';
import { libelleStatutPourProfil } from '../../../shared/pipes/statut-libelle.pipe';
import { ModaleDirective } from '../../../shared/components/modale/modale';

/**
 * Écran d'élaboration budgétaire : liaison au template et ouverture des fenêtres modales.
 * L'état et les actions sont dans ElaborationEcranService (fourni ici, il disparaît avec l'écran) ;
 * les règles pures dans elaboration-regles.ts.
 */
@Component({
  selector: 'app-elaboration',
  standalone: true,
  imports: [ModaleDirective, 
    CommonModule, FormsModule, LigneEditModalComponent, LigneDetailModalComponent, LigneHistoriqueModalComponent, SaisieLotComponent,
    LignesTableComponent, ElaborationFiltresComponent, ElaborationActionsComponent
  ],
  providers: [ElaborationEcranService],
  templateUrl: './elaboration.html',
  styleUrl: './elaboration.scss'
})
export class ElaborationComponent implements OnInit, AvecSaisieNonEnregistree {
  private readonly authService = inject(AuthService);
  readonly ecran = inject(ElaborationEcranService);
  private readonly etatComiteService = inject(EtatComiteService);

  // ── Vue active (liste ou formulaire de saisie) ────────────────────────────
  vue = signal<'list' | 'form'>('list');
  private readonly saisieLot = viewChild(SaisieLotComponent);

  /** Lot en cours de saisie non enregistré (route protégée par saisieNonEnregistreeGuard). */
  saisieNonEnregistree(): boolean {
    return this.vue() === 'form' && !!this.saisieLot()?.lotNonEnregistre();
  }

  // ── Modaux ────────────────────────────────────────────────────────────────
  showSubmitConfirm       = signal(false);
  showValidateConfirm     = signal(false);
  showRejectModal         = signal(false);
  showFermerSaisieConfirm = signal(false);

  toDelete    = signal<LigneBudgetaireDTO | null>(null);
  toEdit      = signal<LigneBudgetaireDTO | null>(null);
  detailLigne = signal<LigneBudgetaireDTO | null>(null);
  historiqueLigne = signal<LigneBudgetaireDTO | null>(null);
  toCorrect   = signal<LigneBudgetaireDTO | null>(null);
  motifRejet  = '';
  motifError  = signal('');

  readonly today = new Date().toLocaleDateString('fr-FR', { day: '2-digit', month: 'long', year: 'numeric' });

  // ── Règles d'affichage (elaboration-regles.ts) ────────────────────────────
  readonly afficherOnglets = afficherOnglets;
  readonly afficherNoticeTge = afficherNoticeTge;
  readonly afficherNoticeSoumissionDirecteur = afficherNoticeSoumissionDirecteur;
  readonly formatAmount = formatAmount;

  ngOnInit(): void {
    this.ecran.init();
  }

  // ── Navigation vers le formulaire ─────────────────────────────────────────
  /** Le formulaire (SaisieLotComponent) se construit à son ouverture, à partir du contexte de la page. */
  openForm(): void {
    this.vue.set('form');
  }

  backToList(): void {
    this.vue.set('list');
    this.ecran.loadLignes();
  }

  // ── Fermeture des saisies (CDFM) ──────────────────────────────────────────
  openFermerSaisieConfirm(): void   { this.showFermerSaisieConfirm.set(true); }
  cancelFermerSaisieConfirm(): void { this.showFermerSaisieConfirm.set(false); }

  confirmerFermerSaisie(): void {
    this.showFermerSaisieConfirm.set(false);
    this.ecran.fermerSaisie();
  }

  // ── Soumission par le directeur (D0 → D1) ou transmission à l'OD (D1 → D2)
  openSubmitConfirm(): void { if (this.ecran.selectedCount() > 0) this.showSubmitConfirm.set(true); }
  cancelSubmit(): void      { this.showSubmitConfirm.set(false); }

  confirmSubmit(): void {
    this.showSubmitConfirm.set(false);
    this.ecran.soumettre();
  }

  // ── Validation OD/OP ──────────────────────────────────────────────────────
  openValidateConfirm(): void { if (this.ecran.canValidateAction()) this.showValidateConfirm.set(true); }
  cancelValidate(): void      { this.showValidateConfirm.set(false); }

  confirmValidate(): void {
    this.showValidateConfirm.set(false);
    this.ecran.valider();
  }

  // ── Rejet OD/OP (individuel + motif obligatoire) ──────────────────────────
  openRejectModal(): void {
    if (!this.ecran.canReject()) return;
    this.motifRejet = '';
    this.motifError.set('');
    this.showRejectModal.set(true);
  }
  cancelReject(): void { this.showRejectModal.set(false); }

  confirmReject(): void {
    if (!this.motifRejet.trim()) {
      this.motifError.set('Le motif du rejet est obligatoire.');
      return;
    }
    if (this.ecran.rejeter(this.motifRejet)) this.showRejectModal.set(false);
  }

  // ── Suppression (D1 uniquement) ───────────────────────────────────────────
  askDelete(l: LigneBudgetaireDTO): void { this.toDelete.set(l); }
  cancelDelete(): void                   { this.toDelete.set(null); }

  confirmDelete(): void {
    const l = this.toDelete();
    if (l) this.ecran.supprimer(l, () => this.toDelete.set(null));
  }

  // ── Édition (D1 uniquement) : LigneEditModalComponent ─────────────────────
  openEdit(l: LigneBudgetaireDTO): void { this.toEdit.set(l); }

  onEditSaved(): void {
    this.toEdit.set(null);
    this.ecran.loadLignes();
  }

  // ── Détail : LigneDetailModalComponent ────────────────────────────────────
  openDetail(l: LigneBudgetaireDTO): void { this.detailLigne.set(l); }
  closeDetail(): void                     { this.detailLigne.set(null); }

  // ── Correction d'une ligne rejetée : LigneEditModalComponent en mode correction ──
  openCorrection(l: LigneBudgetaireDTO): void { this.toCorrect.set(l); }

  onCorrectionSaved(): void {
    this.toCorrect.set(null);
    this.ecran.afficherSucces('Ligne corrigée, à soumettre de nouveau.');
    this.ecran.loadLignes();
  }

  // ── Historique : LigneHistoriqueModalComponent (depuis le tableau ou la fiche) ──
  openHistorique(l: LigneBudgetaireDTO): void { this.detailLigne.set(null); this.historiqueLigne.set(l); }
  closeHistorique(): void                     { this.historiqueLigne.set(null); }

  // ── Export Excel (CSV) : lignes de l'onglet actif, filtres appliqués ─────
  exportExcel(): void {
    const tab = this.ecran.activeTab();
    const csv = '﻿' + buildElaborationCsv(this.ecran.processedLignes(), tab,
      (code, libelle) => libelleStatutPourProfil(code, libelle, perm => this.authService.hasPermission(perm)));
    downloadTextFile(csv, elaborationCsvFilename(this.ecran.selectedExerciceLabel(), tab), 'text/csv;charset=utf-8;');
  }

  // ── État pour le comité de direction (budget:review) ──────────────────────
  // Toutes les lignes « Soumis pour étude » de toutes les directions, sans les filtres de l'écran.
  readonly etatComiteEnCours = signal(false);

  imprimerEtatComite(): void {
    const exerciceId = this.ecran.selectedExerciceId();
    if (!exerciceId || this.etatComiteEnCours()) return;
    // Fenêtre ouverte pendant le clic : ouverte après le chargement, le navigateur la bloquerait
    const fenetre = ouvrirFenetreImpression();
    if (!fenetre) {
      this.ecran.afficherErreur('Veuillez autoriser les fenêtres pop-up pour imprimer.');
      return;
    }
    this.etatComiteEnCours.set(true);
    this.etatComiteService.charger(exerciceId)
      .pipe(finalize(() => this.etatComiteEnCours.set(false)))
      .subscribe({
        next: ({ lignes, nomenclatures }) => {
          const etat = construireEtatComite(lignes, nomenclatures);
          if (etat.nbLignes === 0) {
            fenetre.fermer();
            this.ecran.afficherErreur('Aucune ligne au statut « Soumis pour étude » pour cet exercice.');
            return;
          }
          fenetre.imprimer(buildEtatComitePrintHtml({
            etat,
            exerciceLabel: this.ecran.selectedExerciceLabel(),
            today: this.today,
            origin: document.baseURI.replace(/\/$/, ''),
          }));
        },
        error: () => {
          fenetre.fermer();
          this.ecran.afficherErreur('Impossible de préparer l\'état pour le comité de direction.');
        }
      });
  }

  // ── Impression ────────────────────────────────────────────────────────────
  printTable(): void {
    const html = buildElaborationPrintHtml({
      lignes: this.ecran.processedLignes(),
      exerciceLabel: this.ecran.selectedExerciceLabel(),
      directionLabel: libelleDirectionImpression(
        this.ecran.directions(), this.ecran.selectedDirectionIdFilter(), this.authService.currentUser(),
        this.ecran.droits().isGlobalView
      ),
      tabLabel: libelleOnglet(this.ecran.activeTab()),
      // Libellés tels qu'affichés à l'écran imprimé (profil actif)
      statutLibelle: (code, libelle) => libelleStatutPourProfil(code, libelle, perm => this.authService.hasPermission(perm)),
      today: this.today,
      origin: document.baseURI.replace(/\/$/, ''),
    });
    if (!printHtmlDocument(html)) {
      this.ecran.afficherErreur('Veuillez autoriser les fenêtres pop-up pour imprimer.');
    }
  }
}
