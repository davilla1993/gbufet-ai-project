package com.dgtcp.gbufet_backend.budget.service;

import com.dgtcp.gbufet_backend.auth.security.AppUserDetails;
import com.dgtcp.gbufet_backend.budget.dto.LigneHistoriqueDTO;
import com.dgtcp.gbufet_backend.budget.enums.ActionLigne;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaire;
import com.dgtcp.gbufet_backend.budget.model.LigneBudgetaireHistorique;
import com.dgtcp.gbufet_backend.budget.model.BudgetStatus;
import com.dgtcp.gbufet_backend.budget.model.Trimestre;
import com.dgtcp.gbufet_backend.budget.repository.BudgetStatusRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireHistoriqueRepository;
import com.dgtcp.gbufet_backend.budget.repository.LigneBudgetaireRepository;
import com.dgtcp.gbufet_backend.iam.enums.RoleName;
import com.dgtcp.gbufet_backend.iam.repository.UserRepository;
import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.security.DirectionScope;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Historique des lignes budgétaires : enregistrement d'une photo de la ligne à chaque action
 * (dans la transaction de l'action) et consultation, cloisonnée comme la lecture des lignes.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class LigneHistoriqueService {

    private final LigneBudgetaireHistoriqueRepository historiqueRepository;
    private final LigneBudgetaireRepository ligneRepository;
    private final UserRepository userRepository;
    private final BudgetStatusRepository statusRepository;
    private final DirectionScope directionScope;

    // ── Enregistrement ────────────────────────────────────────────────────────

    /** Photo de la ligne après l'action ; {@code statutAvant} est null à la création. */
    public void enregistrer(LigneBudgetaire ligne, ActionLigne action, String statutAvant, String motif) {
        enregistrer(ligne, action, statutAvant, motif, auteurCourant());
    }

    /** Auteur de l'action en cours (compte connecté, profil actif) ; à résoudre une fois pour un lot d'enregistrements. */
    public Auteur auteurCourant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "SYSTEM";
        String role = auth != null && auth.getPrincipal() instanceof AppUserDetails user ? user.getActiveRoleName() : null;
        String nom = userRepository.findByUsername(username)
                .map(u -> u.getFirstName() + " " + u.getLastName())
                .orElse(username);
        return new Auteur(username, nom, role);
    }

    /** Auteur d'une entrée d'historique. */
    public record Auteur(String username, String nom, String role) {
    }

    /** Photo de la ligne après l'action, avec un auteur déjà résolu. */
    public void enregistrer(LigneBudgetaire ligne, ActionLigne action, String statutAvant, String motif, Auteur auteur) {
        historiqueRepository.save(LigneBudgetaireHistorique.builder()
                .ligne(ligne)
                .dateAction(LocalDateTime.now())
                .auteurUsername(auteur.username())
                .auteurNom(auteur.nom())
                .auteurRole(auteur.role())
                .action(action)
                .statutAvant(statutAvant)
                .statutApres(ligne.getStatut().getCode())
                .nomActivite(ligne.getNomActivite())
                .imputationCode(ligne.getNomenclature() != null ? ligne.getNomenclature().getCode() : null)
                .quantite(ligne.getQuantite())
                .prixUnitaire(ligne.getPrixUnitaire())
                .montant(ligne.getMontantPrevisionnel())
                .trimestres(libellesTrimestres(ligne))
                .justification(ligne.getJustification())
                .motif(motif)
                .build());
    }

    /** Changement de statut du circuit : l'action se déduit de la transition. */
    public void enregistrerTransition(LigneBudgetaire ligne, String statutAvant, String motif) {
        enregistrerTransition(ligne, statutAvant, motif, auteurCourant());
    }

    /** Idem, avec un auteur déjà résolu (traitement par lot). */
    public void enregistrerTransition(LigneBudgetaire ligne, String statutAvant, String motif, Auteur auteur) {
        enregistrer(ligne, ActionLigne.depuisTransition(statutAvant, ligne.getStatut().getCode()), statutAvant, motif, auteur);
    }

    /** À appeler avant la suppression d'une ligne en saisie. */
    public void supprimerPour(LigneBudgetaire ligne) {
        historiqueRepository.deleteByLigne(ligne);
    }

    // ── Consultation ──────────────────────────────────────────────────────────

    /**
     * Historique d'une ligne, dans l'ordre chronologique. Mêmes règles que la lecture de la ligne :
     * cloisonnement par direction, brouillon (D0) d'une autre direction introuvable.
     */
    @Transactional(readOnly = true)
    public List<LigneHistoriqueDTO> consulter(String lignePublicId) {
        LigneBudgetaire ligne = ligneRepository.findByPublicId(lignePublicId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND));
        directionScope.assertCanAccess(ligne.getDirection());
        if ("D0".equals(ligne.getStatut().getCode())
                && !ligne.getDirection().getPublicId().equals(directionScope.currentUserDirectionPublicIdOrNull())) {
            throw new ResourceNotFoundException(ErrorMessages.RESOURCE_NOT_FOUND);
        }
        Map<String, String> libellesStatut = statusRepository.findAll().stream()
                .collect(Collectors.toMap(BudgetStatus::getCode, BudgetStatus::getLibelle, (a, b) -> a));
        return historiqueRepository.findChronologique(chaine(ligne)).stream()
                .map(h -> toDto(h, libellesStatut.getOrDefault(h.getStatutApres(), h.getStatutApres())))
                .toList();
    }

    /**
     * Lignes dont l'historique se lit ensemble : toute la chaîne de corrections, quelle que soit la ligne
     * ouverte. On remonte aux lignes rejetées d'origine, puis on redescend de correction en correction :
     * une direction voit ainsi, depuis sa ligne rejetée, la correction apportée par le bureau du DAM.
     */
    private List<LigneBudgetaire> chaine(LigneBudgetaire ligne) {
        LigneBudgetaire racine = ligne;
        java.util.Set<LigneBudgetaire> vues = new java.util.HashSet<>();
        while (racine.getLigneOrigine() != null && vues.add(racine)) {
            racine = racine.getLigneOrigine();
        }
        List<LigneBudgetaire> chaine = new java.util.ArrayList<>();
        for (LigneBudgetaire l = racine; l != null && !chaine.contains(l); l = ligneRepository.findByLigneOrigine(l).orElse(null)) {
            chaine.add(l);
        }
        return chaine;
    }

    private LigneHistoriqueDTO toDto(LigneBudgetaireHistorique h, String statutApresLibelle) {
        return new LigneHistoriqueDTO(
                h.getLigne().getPublicId(), h.getDateAction(), h.getAuteurNom(),
                h.getAuteurRole(), libelleRole(h.getAuteurRole()),
                h.getAction().name(), h.getAction().getLibelle(),
                h.getStatutAvant(), h.getStatutApres(), statutApresLibelle,
                h.getNomActivite(), h.getImputationCode(),
                h.getQuantite(), h.getPrixUnitaire(), h.getMontant(),
                h.getTrimestres(), h.getJustification(), h.getMotif());
    }

    private static String libelleRole(String role) {
        if (role == null) return null;
        return Arrays.stream(RoleName.values())
                .filter(r -> r.name().equals(role))
                .map(RoleName::getDisplayName)
                .findFirst().orElse(role);
    }

    private static String libellesTrimestres(LigneBudgetaire ligne) {
        return ligne.getTrimestres().stream()
                .map(Trimestre::getLibelle)
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
