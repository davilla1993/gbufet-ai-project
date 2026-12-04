import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { AuthService } from '../../../auth/services/auth.service';
import { ExerciceService } from '../../../budget/services/exercice.service';
import { ExerciceBudgetaireDTO, ExerciceStatus } from '../../../budget/models/exercice.model';
import { TrimestreService } from '../../../budget/services/trimestre.service';
import { ModaleDirective } from '../../../shared/components/modale/modale';
import { ClotureService } from '../../services/cloture.service';
import {
  DossiersEnCoursDTO, EtatClotureDTO, EtatTrimestreDTO, NatureVisa, decrireDossiers, dossiersBudget, dossiersCompte
} from '../../models/cloture.model';

/** Action en attente de confirmation. `saisie` : texte à retaper pour une clôture définitive. */
interface Confirmation {
  titre: string;
  lignes: string[];
  bouton: string;
  danger: boolean;
  saisie?: string;
  action: () => Observable<unknown>;
  succes: string;
}

/**
 * Écran « Clôtures » : l'OD ouvre et clôture les trimestres et clôture l'exercice ; le CDFM (budget)
 * et le TGE (compte) posent les visas sans lesquels la clôture est refusée. Chaque profil ne voit que
 * les boutons de ses permissions ; le serveur recontrôle tout.
 */
@Component({
  selector: 'app-clotures',
  standalone: true,
  imports: [CommonModule, ModaleDirective],
  templateUrl: './clotures.html',
  styleUrl: './clotures.scss'
})
export class CloturesComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly exerciceService = inject(ExerciceService);
  private readonly trimestreService = inject(TrimestreService);
  private readonly clotureService = inject(ClotureService);

  exercices = signal<ExerciceBudgetaireDTO[]>([]);
  exerciceId = signal('');
  etat = signal<EtatClotureDTO | null>(null);
  loading = signal(false);
  succes = signal<string | null>(null);
  erreur = signal<string | null>(null);

  confirmation = signal<Confirmation | null>(null);
  saisieConfirmation = signal('');
  enCours = signal(false);

  readonly exerciceOuvert = computed(() => this.etat()?.statut === ExerciceStatus.OUVERT);
  /** Seul trimestre ouvrable : le premier jamais ouvert, si l'exercice est ouvert, qu'aucun trimestre ne l'est et que les précédents sont clôturés. */
  readonly trimestreAOuvrir = computed(() => {
    const e = this.etat();
    if (!e || e.statut !== ExerciceStatus.OUVERT || e.trimestres.some(t => t.statut === 'OUVERT')) return null;
    const suivant = e.trimestres.find(t => t.statut !== 'CLOTURE');
    return suivant?.statut === 'INACTIF' ? suivant.publicId : null;
  });
  readonly confirmable = computed(() => {
    const c = this.confirmation();
    return !!c && (!c.saisie || this.saisieConfirmation().trim().toUpperCase() === c.saisie.toUpperCase());
  });

  readonly decrire = decrireDossiers;
  readonly dossiersBudget = dossiersBudget;
  readonly dossiersCompte = dossiersCompte;

  // ── Pouvoirs du profil actif ──────────────────────────────────────────────
  get peutGererTrimestres(): boolean { return this.auth.hasPermission('trimestre:write'); }
  get peutCloturerExercice(): boolean { return this.auth.hasPermission('exercice:display'); }
  get peutViserBudget(): boolean { return this.auth.hasPermission('cloture:visa-budget'); }
  get peutViserCompte(): boolean { return this.auth.hasPermission('cloture:visa-compte'); }

  ngOnInit(): void {
    this.exerciceService.getAll(0, 50).subscribe(page => {
      this.exercices.set(page.content); // le serveur les donne du plus récent au plus ancien
      const defaut = page.content.find(e => e.statut === ExerciceStatus.OUVERT) ?? page.content[0];
      if (defaut?.publicId) this.choisirExercice(defaut.publicId);
    });
  }

  choisirExercice(publicId: string): void {
    this.exerciceId.set(publicId);
    this.etat.set(null); // l'état de l'exercice précédent ne reste pas affiché pendant le chargement
    this.succes.set(null);
    this.erreur.set(null);
    this.charger();
  }

  private charger(): void {
    if (!this.exerciceId()) return;
    const demande = this.exerciceId();
    this.loading.set(true);
    this.clotureService.getEtat(demande).subscribe({
      next: etat => {
        // Réponse d'un exercice quitté entre-temps : ignorée, sinon un visa partirait sur le mauvais exercice
        if (demande !== this.exerciceId()) return;
        this.etat.set(etat);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        if (demande !== this.exerciceId()) return;
        this.loading.set(false);
        this.erreur.set(err?.error?.message || "Impossible de charger l'état des clôtures.");
      }
    });
  }

  total(d: DossiersEnCoursDTO): number {
    return d.lignes + d.liquidations + d.depassements + d.amenagements + d.operations;
  }

  // ── Trimestres ────────────────────────────────────────────────────────────
  ouvrirTrimestre(t: EtatTrimestreDTO): void {
    this.demander({
      titre: `Ouvrir ${t.libelle}`,
      lignes: [
        `L'ouverture de ${t.libelle} permet la saisie des liquidations sur ce trimestre.`,
        'Un seul trimestre peut être ouvert à la fois, et les trimestres s\'ouvrent dans l\'ordre.'
      ],
      bouton: "Confirmer l'ouverture", danger: false,
      action: () => this.trimestreService.ouvrirTrimestre(t.publicId),
      succes: `Trimestre ${t.libelle} ouvert.`
    });
  }

  viserTrimestre(t: EtatTrimestreDTO): void {
    this.demander({
      titre: `Viser la clôture de ${t.libelle}`,
      lignes: [
        `Vous attestez que plus aucun dossier n'est en cours sur ${t.libelle} : lignes budgétaires, liquidations, aménagements.`,
        "Votre visa permet à l'Ordonnateur Délégué de clôturer le trimestre. Vous pouvez le retirer tant que la clôture n'est pas prononcée."
      ],
      bouton: 'Poser mon visa', danger: false,
      action: () => this.clotureService.viserTrimestre(t.publicId),
      succes: `Visa posé pour la clôture de ${t.libelle}.`
    });
  }

  retirerVisaTrimestre(t: EtatTrimestreDTO): void {
    this.demander({
      titre: `Retirer le visa de ${t.libelle}`,
      lignes: [`Sans votre visa, l'Ordonnateur Délégué ne pourra plus clôturer ${t.libelle}.`],
      bouton: 'Retirer mon visa', danger: true,
      action: () => this.clotureService.retirerVisaTrimestre(t.publicId),
      succes: `Visa retiré pour ${t.libelle}.`
    });
  }

  cloturerTrimestre(t: EtatTrimestreDTO): void {
    this.demander({
      titre: `Clôturer ${t.libelle} — action irréversible`,
      lignes: [
        `Cette clôture est définitive : ${t.libelle} ne pourra plus jamais être rouvert.`,
        'Les crédits non consommés des lignes adoptées sont reportés automatiquement au trimestre suivant.'
      ],
      bouton: 'Clôturer définitivement', danger: true, saisie: t.libelle,
      action: () => this.trimestreService.cloturerTrimestre(t.publicId),
      succes: `Trimestre ${t.libelle} clôturé définitivement.`
    });
  }

  // ── Exercice ──────────────────────────────────────────────────────────────
  viserExercice(nature: NatureVisa): void {
    const e = this.etat();
    if (!e) return;
    const perimetre = nature === 'BUDGET'
      ? 'lignes budgétaires, liquidations, aménagements'
      : 'opérations du compte Fonds d\'Équipement et dépassements en attente';
    this.demander({
      titre: `Viser la clôture de l'exercice ${e.annee}`,
      lignes: [
        `Vous attestez que plus aucun dossier n'est en cours sur l'exercice ${e.annee} : ${perimetre}.`,
        "Votre visa est l'un des deux requis pour que l'Ordonnateur Délégué clôture l'exercice. Vous pouvez le retirer tant que la clôture n'est pas prononcée."
      ],
      bouton: 'Poser mon visa', danger: false,
      action: () => this.clotureService.viserExercice(e.exercicePublicId, nature),
      succes: `Visa posé pour la clôture de l'exercice ${e.annee}.`
    });
  }

  retirerVisaExercice(nature: NatureVisa): void {
    const e = this.etat();
    if (!e) return;
    this.demander({
      titre: `Retirer le visa de l'exercice ${e.annee}`,
      lignes: [`Sans votre visa, l'Ordonnateur Délégué ne pourra plus clôturer l'exercice ${e.annee}.`],
      bouton: 'Retirer mon visa', danger: true,
      action: () => this.clotureService.retirerVisaExercice(e.exercicePublicId, nature),
      succes: `Visa retiré pour l'exercice ${e.annee}.`
    });
  }

  cloturerExercice(): void {
    const e = this.etat();
    if (!e) return;
    this.demander({
      titre: `Clôturer l'exercice ${e.annee} — action irréversible`,
      lignes: [
        `Cette clôture est définitive : l'exercice ${e.annee} ne pourra plus être rouvert, et plus rien ne pourra y être saisi.`,
        "Le solde du compte Fonds d'Équipement sera reporté à la création de l'exercice suivant (écran « Exercices budgétaires »)."
      ],
      bouton: 'Clôturer définitivement', danger: true, saisie: String(e.annee),
      action: () => this.exerciceService.cloturer(e.exercicePublicId),
      succes: `Exercice ${e.annee} clôturé définitivement.`
    });
  }

  // ── Confirmation ──────────────────────────────────────────────────────────
  private demander(c: Confirmation): void {
    this.succes.set(null);
    this.erreur.set(null);
    this.saisieConfirmation.set('');
    this.confirmation.set(c);
  }

  annuler(): void {
    if (!this.enCours()) this.confirmation.set(null);
  }

  confirmer(): void {
    const c = this.confirmation();
    if (!c || !this.confirmable()) return;
    this.enCours.set(true);
    c.action().subscribe({
      next: () => {
        this.enCours.set(false);
        this.confirmation.set(null);
        this.succes.set(c.succes);
        this.charger();
      },
      error: (err: HttpErrorResponse) => {
        this.enCours.set(false);
        this.confirmation.set(null);
        this.erreur.set(err?.error?.message || 'Une erreur est survenue.');
        this.charger();
      }
    });
  }
}
