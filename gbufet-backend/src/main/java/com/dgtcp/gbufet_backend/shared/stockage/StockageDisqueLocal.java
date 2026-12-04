package com.dgtcp.gbufet_backend.shared.stockage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Adaptateur du port {@link StockageFichiers} : fichiers rangés sur le disque du serveur, sous
 * {@code app.stockage.repertoire}.
 *
 * <p>Clé = {@code <2 premiers caractères>/<UUID>} : un nom aléatoire, réparti en sous-répertoires pour
 * ne pas accumuler des milliers de fichiers au même endroit. Toute clé est revérifiée (format et
 * appartenance à la racine) avant d'atteindre le disque.
 *
 * <p>L'écriture passe par un fichier temporaire renommé à la fin : un envoi interrompu ne laisse
 * jamais de fichier tronqué sous une clé valide.
 */
@Slf4j
@Component
@EnableConfigurationProperties(StockageProperties.class)
public class StockageDisqueLocal implements StockageFichiers {

    private static final Pattern FORMAT_CLE = Pattern.compile("^[0-9a-f]{2}/[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$");

    private final Path racine;

    public StockageDisqueLocal(StockageProperties proprietes) {
        this.racine = Path.of(proprietes.repertoire()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(racine);
        } catch (IOException e) {
            throw new IllegalStateException("Répertoire de stockage inutilisable : " + racine, e);
        }
        log.info("Stockage des fichiers sur disque : {}", racine);
    }

    @Override
    public String enregistrer(InputStream contenu) {
        String id = UUID.randomUUID().toString();
        String cle = id.substring(0, 2) + "/" + id;
        Path cible = resoudre(cle);
        Path temporaire = null;
        try {
            Files.createDirectories(cible.getParent());
            temporaire = Files.createTempFile(cible.getParent(), ".envoi-", ".tmp");
            Files.copy(contenu, temporaire, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporaire, cible, StandardCopyOption.ATOMIC_MOVE);
            return cle;
        } catch (IOException e) {
            supprimerSansErreur(temporaire);
            throw new StockageException("Échec de l'enregistrement d'un fichier", e);
        }
    }

    @Override
    public InputStream ouvrir(String cle) {
        try {
            return Files.newInputStream(resoudre(cle));
        } catch (NoSuchFileException e) {
            throw new StockageException("Fichier introuvable sur le disque : " + cle, e);
        } catch (IOException e) {
            throw new StockageException("Lecture impossible : " + cle, e);
        }
    }

    @Override
    public void supprimer(String cle) {
        supprimerSansErreur(resoudre(cle));
    }

    /** Clé → chemin, en refusant tout ce qui n'a pas été produit par {@link #enregistrer}. */
    private Path resoudre(String cle) {
        if (cle == null || !FORMAT_CLE.matcher(cle).matches()) {
            throw new StockageException("Clé de stockage invalide");
        }
        Path chemin = racine.resolve(cle).normalize();
        if (!chemin.startsWith(racine)) {
            throw new StockageException("Clé de stockage hors du répertoire racine");
        }
        return chemin;
    }

    /** Un fichier qui ne se supprime pas est signalé, sans faire échouer l'opération métier. */
    private void supprimerSansErreur(Path chemin) {
        if (chemin == null) return;
        try {
            Files.deleteIfExists(chemin);
        } catch (IOException e) {
            log.warn("Fichier non supprimé, à retirer à la main : {} ({})", chemin, e.getMessage());
        }
    }
}
