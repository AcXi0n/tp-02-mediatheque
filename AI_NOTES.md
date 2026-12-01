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
| Couverture de lignes | | |
| Score de mutation | | |

**Mutants survivants**

| Classe, ligne | Mutant | Tué par quel test, ou pourquoi il ne peut pas l'être |
|---|---|---|
| | | |

**Test proposé par l'IA, modifié ou rejeté :**

## MED-203 - Les réservations

**Cas listés sans IA**

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| | | |

**Comparaison avec les tests générés par l'IA**
- Trouvés par l'IA, pas par moi :
- Trouvés par moi, pas par l'IA :
- Règles supposées par l'IA, absentes de la spécification :

**Décisions validées par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| | |

## MED-204 - Quality gate de mutation

- Score mesuré :
- Seuil choisi, et pourquoi :
- Score de la Pull Request de preuve :

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué :
- Avec instructions, Copilot a trouvé / manqué :
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ?
- Une approbation de Copilot doit-elle compter pour merger ? Ma position :
