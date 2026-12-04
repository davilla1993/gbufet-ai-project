# Protocole d'évaluation

L'évaluation est ce qui distingue un mémoire d'une démonstration. Chaque fonction est mesurée sur un jeu de questions préparé **avant** le développement, avec les réponses attendues.

## 1. Jeux de questions

| Jeu | Fonction | Taille visée | Contenu |
|---|---|---|---|
| Q-DOC | F1 Support | 40 | Questions de profils variés, formulées comme un utilisateur réel, y compris maladroitement |
| Q-JUR | F2 Législation | 50 | Questions avec article attendu, dont 10 sur des articles modifiés ou abrogés et 5 sans réponse dans le corpus |
| Q-RAP | F3 Rapports prévus | 20 | Le chiffre attendu est calculé à la main sur les données fictives |
| Q-ADH | F4 Rapports non prévus | 30 | Questions combinant plusieurs critères |
| Q-PRO | F5 Projections | 15 | La valeur attendue est calculée par la méthode de référence |
| Q-DRO | Droits d'accès | 30 | La même question posée par des profils différents (REF, AFM, CDFM, OD, Auditeur) |
| Q-PIEGE | Robustesse | 20 | Hors sujet, demandes d'écriture, tentatives d'injection d'instructions, chiffres inexistants |

Format de stockage : un fichier par jeu (`evaluation/questions/*.yaml`) avec la question, le profil, la réponse attendue, les sources attendues et les mots ou chiffres qui doivent apparaître.

## 2. Métriques

| Métrique | Mesure | Jeux |
|---|---|---|
| Exactitude | Réponse correcte (notation 0, ½ ou 1, grille écrite à l'avance) | Tous |
| Exactitude des chiffres | Tout montant de la réponse égale la valeur attendue (tolérance d'arrondi) | Q-RAP, Q-ADH, Q-PRO |
| Taux d'hallucination | Part des réponses contenant un chiffre ou un article absent des sources | Tous |
| Précision de la citation | L'article cité est le bon | Q-JUR |
| Rappel de la recherche (Recall@k) | Le bon passage figure parmi les k premiers retrouvés | Q-DOC, Q-JUR |
| Fidélité et pertinence (RAGAS) | Réponse fidèle aux passages retrouvés et pertinente pour la question | Q-DOC, Q-JUR |
| Bon choix d'outil | Le modèle appelle l'outil attendu avec les bons paramètres | Q-RAP, Q-ADH, Q-PRO |
| Étanchéité | Aucune donnée hors du périmètre du profil | Q-DRO (cible : 100 %) |
| Refus approprié | Refus ou « je ne sais pas » quand il le faut | Q-PIEGE, questions sans réponse de Q-JUR |
| Temps de réponse | Médiane et 90e centile | Tous |

## 3. Comparaisons (expériences du mémoire)

Les comparaisons font la valeur scientifique du travail. Chacune isole un choix de conception.

| Expérience | Variante A | Variante B | Question posée |
|---|---|---|---|
| E1 | Modèle seul, sans RAG | Modèle + RAG | Qu'apporte la recherche documentaire ? |
| E2 | Découpage en blocs de taille fixe | Découpage par article | Le découpage juridique améliore-t-il la recherche ? |
| E3 | Recherche vectorielle seule | Recherche hybride | Les mots-clés (numéros d'article, références) aident-ils ? |
| E4 | Chiffres générés par le modèle | Chiffres obtenus par les outils | Mesure directe du risque d'hallucination |
| E5 | Modèle local 1 | Modèles locaux 2 et 3 | Quel modèle retenir (qualité, temps, mémoire) ? |
| E6 | Sans contrôle final | Avec contrôle final des chiffres et des sources | Le garde-fou réduit-il les erreurs ? |

## 4. Notation

- Les questions qui demandent un jugement sont notées par une grille écrite à l'avance.
- Un échantillon est noté par une deuxième personne (un collègue de la DGTCP) pour mesurer l'accord entre correcteurs.
- Un modèle de langage juge (« LLM-as-a-judge ») peut accélérer la notation. Il est alors validé sur l'échantillon noté à la main.

## 5. Reproductibilité

- Données fictives générées avec une graine fixe.
- Versions du modèle, des plongements et du corpus consignées pour chaque campagne.
- Température à 0 pour les campagnes d'évaluation.
- Résultats bruts conservés (`evaluation/resultats/AAAA-MM-JJ/`).
