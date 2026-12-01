# AI_NOTES

Nom :
Outil(s) d'IA utilisé(s) : Copilot / ChatGPT / autre :

Pour chaque ticket, notez les prompts importants, ce que vous avez gardé, ce que vous
avez rejeté ou modifié, et pourquoi. Quelques lignes suffisent : on cherche vos
décisions, pas un roman.

## MED-201 - La pénalité de Mme Lefèvre

**Étape 1 (tests à partir du code)**
- Prompt :
Génère moi de tests JUNIT5 pour cette classe sans utiliser autre chose que JUNIT5 : code classe ....
- Résultat des tests :
CalculateurPenalitesTest.appliqueUnePenaliteApresLesJoursDeTolerance:114 expected: <0.20> but was: <0.40>


**Étape 2 (tests à partir de la spécification)**
- Prompt :
Génère moi des tests avec JUNIT5 uniquement pour cette spécification :
- **Tolérance de 3 jours** : un document rendu avec 3 jours de retard ou moins
  n'entraîne aucune pénalité.
- Au-delà, seuls les jours **au-delà de la tolérance** sont facturés.
  Exemple : un livre rendu avec 5 jours de retard → 2 jours facturés → 0,40 €.
- Les **enfants** ne paient jamais de pénalité.
- Le montant est plafonné à **5,00 € par emprunt**.
- Tarifs par jour : livre et BD 0,20 €, DVD 0,50 € (`src/main/resources/penalites.properties`).

Et en te basant sur la signature publique de cette classe :
public class CalculateurPenalites {
public CalculateurPenalites(GrilleTarifaire grille) {
        this.grille = grille;
    }
public BigDecimal calculer(Emprunt emprunt, LocalDate dateRetour) {
}
}

- Résultat des tests :
CalculateurPenalitesTest.appliqueUnePenaliteApresLesJoursDeTolerance:114 expected: <0.20> but was: <0.40>

**Pourquoi les tests de l'étape 1 étaient verts :**
Les tests étaient verts car ils vérifient uniquement qu'une pénalité à été appliqué et pas une valeur précise de pénalité.

## MED-202 - Mesurer la force des tests

| | Avant | Après |
|---|---|---|
| Couverture de lignes | 74 | 74 |
| Score de mutation | 71 | 73 |

**Mutants survivants**

| Classe, ligne | Mutant | Tué par quel test, ou pourquoi il ne peut pas l'être |
|---|---|---|
| `EmpruntRepositoryEnMemoire`, lambda ligne 29 | `BooleanTrueReturnValsMutator` : retourne `true` au lieu du résultat de comparaison | Test proposé : créer deux adhérents, enregistrer un emprunt pour chacun, puis vérifier avec `nombreEmpruntsEnCours("A-001")` que le résultat vaut exactement `1`. Le mutant compte aussi l'emprunt de l'autre adhérent et sera tué. |
| `CalculateurPenalites`, ligne 29 | `ConditionalsBoundaryMutator` : change `<= 0` en `< 0` | Probablement non tuable par une sortie publique : avec exactement 3 jours de retard facturables, les deux conditions renvoient `0.00`. Le mutant est équivalent pour les données observables. Proposition : test de frontière à 3 jours, conservé comme justification, mais il ne tue pas ce mutant. |

**Test proposé par l'IA, modifié ou rejeté :**

## MED-203 - Les réservations

**Cas listés sans IA**

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| R1 | Un document disponible ne peut pas être réservé | erreur |
| R2 | Un document ne peut pas être réservé deux fois par le même adhérent | erreur |
| R3 | 3 réservations maximum par adhérent, 1 pour un enfant | limite |
| R4 | Une réservation acceptée est en attente et les réservations du même document sont servies par ordre d'ancienneté | nominal |
| R5 | À la restitution du document, la réservation en attente la plus ancienne devient disponible | nominal |
| R6 | Une réservation disponible a une date limite de retrait calculée à partir du retour, avec fermeture et report au mardi | limite |
| R7 | Si aucune réservation n'est en attente, le document rendu revient dans les disponibilités | nominal |
| R8 | À la date limite incluse, la réservation reste valide ; elle expire le lendemain | limite |
| R9 | Lorsqu'une réservation expire, la suivante devient disponible et sa date limite est recalculée depuis l'expiration | nominal |

**Comparaison avec les tests générés par l'IA**
- Trouvés par l'IA, pas par moi : 11 tests couvrant les règles R1 à R9 ont été proposés dans `ServiceReservationTest`, notamment les refus R1/R2/R3, les deux quotas adulte/enfant, l'ordre FIFO de R4, le report au mardi de R6, l'expiration à J+1 de R8 et la mise à disposition de la réservation suivante de R9.
- Trouvés par moi, pas par l'IA : 
- Règles supposées par l'IA, absentes de la spécification : aucune. Les tests restent limités aux règles R1 à R9 ; les tests R8 utilisent uniquement les dates incluses/du lendemain explicitement prévues par la spécification.

**Décisions validées par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| | |

**Mutants survivants**

| Classe, ligne | Mutant | Tué par quel test, ou pourquoi il ne peut pas l'être |
|---|---|---|
| `ServiceReservation`, lambda ligne 51 | `BooleanTrueReturnValsMutator` : le filtre des réservations en cours remplace `statut != EXPIREE` par `true` | Ajouter un adhérent ayant une réservation déjà expirée puis une réservation en cours : le nombre de réservations en cours ne doit compter que cette dernière. Le mutant compte aussi l'expirée et peut dépasser le quota à tort. À exécuter dans `R3_un_adulte...` ou dans un test dédié. |
| `ServiceReservation`, ligne du quota | `ConditionalsBoundaryMutator` : modifie la frontière du contrôle du nombre maximal de réservations | Utiliser exactement 3 réservations pour un adulte, puis tenter une quatrième : le refus doit être déclenché à partir du troisième retenu. Le test limite `R3_un_adulte_ne_peut_pas_depasser_trois_reservations` couvre cette frontière. |
| `ServiceReservation`, lambda ligne 72 | `BooleanTrueReturnValsMutator` : le filtre remplace `statut == EN_ATTENTE` par `true` | Créer une première réservation disponible ou expirée sur le document, suivie d'une réservation en attente, puis appeler `documentRendu()`. Elle doit mettre à disposition uniquement la réservation en attente la plus ancienne. Le test doit vérifier que la disposition ne cible pas une réservation déjà disponible ou expirée. |
| `ReservationRepositoryEnMemoire`, lambda ligne 23 | `BooleanTrueReturnValsMutator` : le filtre de `duDocument` laisse toutes les réservations passer | Créer deux réservations sur deux documents différents, puis vérifier que `duDocument(codeDocument)` ne contient que celle du document demandé. Le test FIFO R4 peut être complété avec un deuxième document pour tuer ce mutant. |
| `Reservation`, ligne 37 | `NullReturnValsMutator` : `dateReservation()` retourne `null` | Mutant `NO_COVERAGE`, aucun test actuel ne vérifie directement l'accesseur. Ajouter un test qui construit une réservation à une date connue et vérifie `assertEquals(dateReservation, reservation.dateReservation())`. |

## MED-204 - Quality gate de mutation

- Score mesuré : 93 % dans le rapport PIT courant (75 mutations tuées sur 81, avec 6 mutations sans couverture ou équivalentes).
- Seuil choisi, et pourquoi : 90 %. Ce seuil est inférieur au score actuel de 93 %, ce qui évite un rejet immédiat tout en exigeant une marge. Il interdit une forte baisse de la force des tests, sans exiger artificiellement 100 %, notamment à cause des mutants sans couverture ou équivalents.
- Score de la Pull Request de preuve : 72 %. Dans une copie temporaire où tous les `assertEquals` de `ServiceReservationTest` ont été supprimés, PIT passe de 93 % à 72 % et échoue sous le seuil choisi de 90 %. Cette preuve vérifie que la CI détecterait bien l'affaiblissement des assertions. La branche ou Pull Request réelle reste à créer et fermer sans merge selon la procédure du projet.

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué :
- Avec instructions, Copilot a trouvé / manqué :
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ?
- Une approbation de Copilot doit-elle compter pour merger ? Ma position :
