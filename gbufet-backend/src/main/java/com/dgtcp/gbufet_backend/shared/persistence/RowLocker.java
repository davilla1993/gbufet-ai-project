package com.dgtcp.gbufet_backend.shared.persistence;

import com.dgtcp.gbufet_backend.shared.exception.ResourceNotFoundException;
import com.dgtcp.gbufet_backend.shared.util.ErrorMessages;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.metamodel.EntityType;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;

/**
 * Verrou pessimiste ({@code SELECT … FOR UPDATE}) sur une entité déjà chargée.
 *
 * <p>La ligne reste verrouillée jusqu'à la fin de la transaction : une seconde requête sur la même
 * donnée (double-clic, deuxième onglet, autre acteur) attend, puis relit l'état à jour. L'entité est
 * rechargée depuis la base : verrouiller <b>avant</b> toute lecture ou modification qui en dépend.
 *
 * <p>Ordre à respecter pour éviter les interblocages : exercice, puis trimestre, puis liquidation ou
 * aménagement, puis prestataire, puis ligne(s) budgétaire(s) par identifiant croissant, puis opération
 * du compte, puis compte de réserve.
 *
 * <p>Le prestataire ne s'interbloque avec rien : la suppression et la modification d'un prestataire le
 * verrouillent puis lisent les liquidations sans les verrouiller, donc n'attendent aucun autre verrou.
 * Une saisie de liquidation le verrouille après exercice, trimestre et liquidation, et le relit.
 */
@Component
@RequiredArgsConstructor
public class RowLocker {

    private final EntityManager entityManager;

    /**
     * Le verrou est posé par une requête sur la seule table de l'entité, puis l'entité est relue.
     * Un {@code refresh} verrouillant ne convient pas : Hibernate 7 y verrouille les tables jointes par
     * des requêtes séparées, et une ligne supprimée entre deux de ces requêtes lève une
     * {@code AssertionFailure} (erreur 500).
     *
     * <p>Une requête concurrente a pu supprimer la ligne pendant l'attente du verrou (brouillon supprimé
     * pendant sa soumission) : la requête ne trouve plus rien, ce qui devient un refus propre (404).
     */
    public <T> T lock(T entity) {
        EntityType<?> type = entityManager.getMetamodel().entity(Hibernate.getClass(entity));
        String idAttribut = type.getId(type.getIdType().getJavaType()).getName();
        Object id = entityManager.getEntityManagerFactory().getPersistenceUnitUtil().getIdentifier(entity);

        boolean existe = !entityManager
                .createQuery("select e." + idAttribut + " from " + type.getName() + " e where e." + idAttribut + " = :id")
                .setParameter("id", id)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList()
                .isEmpty();
        if (!existe) {
            throw new ResourceNotFoundException(ErrorMessages.RESOURCE_SUPPRIMEE);
        }

        // Ligne verrouillée : elle ne peut plus disparaître, la relecture donne l'état à jour
        entityManager.refresh(entity);
        return entity;
    }
}
