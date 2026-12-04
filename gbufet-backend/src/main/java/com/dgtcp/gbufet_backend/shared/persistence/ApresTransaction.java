package com.dgtcp.gbufet_backend.shared.persistence;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Actions à faire hors de la base, selon l'issue de la transaction en cours.
 *
 * <p>Sert à garder un support externe (fichiers) d'accord avec la base : un fichier enregistré est
 * effacé si la transaction échoue ({@link #siAnnulee}), un fichier n'est effacé qu'une fois sa
 * suppression validée en base ({@link #siValidee}).
 */
public final class ApresTransaction {

    private ApresTransaction() {
    }

    /** Exécute l'action une fois la transaction validée (rien si elle est annulée). */
    public static void siValidee(Runnable action) {
        exiger();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    /** Exécute l'action si la transaction est annulée (rien si elle est validée). */
    public static void siAnnulee(Runnable action) {
        exiger();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int statut) {
                if (statut != STATUS_COMMITTED) {
                    action.run();
                }
            }
        });
    }

    private static void exiger() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Aucune transaction active");
        }
    }
}
