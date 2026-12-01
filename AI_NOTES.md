# AI_NOTES

Nom :
Outil(s) d'IA utilisé(s) : Copilot / ChatGPT / autre :

Pour chaque ticket, notez les prompts importants, ce que vous avez gardé, ce que vous
avez rejeté ou modifié, et pourquoi. Quelques lignes suffisent : on cherche vos
décisions, pas un roman.

## MED-201 - La pénalité de Mme Lefèvre

**Étape 1 (tests à partir du code)**
- Prompt : Tests JUnit 5 à partir de l'implémentation de `CalculateurPenalites`.
- Résultat des tests : Les tests basés sur le comportement visible dans le code peuvent rester verts,
  même sur les cas limites, car ils reprennent indirectement sa convention de calcul.

**Étape 2 (tests à partir de la spécification)**
- Prompt :Crée moi des tests JUnit 5 + context
- Résultat des tests : creation d'un test avec contexte 

**Pourquoi les tests de l'étape 1 étaient verts :**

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
- Le test « réservation disponible reste valable à sa date limite incluse » crée directement une réservation disponible pour tester R8 sans passer par `documentRendu`.
- Les tests R6 ont été corrigés pour utiliser des retours dont le J+3 tombe réellement un dimanche (19/11/2026) ou un lundi (20/11/2026).
- Renforcés pour tuer les mutants : filtrage par adhérent, distinction entre réservations expirées et en cours, et recherche exclusive d'une réservation en attente lors du retour.

## MED-203 - Les réservations

**Cas listés sans IA**

| Règle | Cas | Type (nominal, limite, erreur) |
|---|---|---|
| | | |

**Comparaison avec les tests générés par l'IA**
- Trouvés par l'IA, pas par moi :
- Trouvés par moi, pas par l'IA :
- Règles supposées par l'IA, absentes de la spécification :

**Décisions supposées à faire valider par Nadia**

| Question posée | Réponse de Nadia |
|---|---|
| Une réservation disponible compte-t-elle comme une réservation en cours pour R2/R3 ? | Retenu : oui, jusqu'à son retrait ou expiration. |
| Quel quota appliquer aux étudiants, catégorie non enfant ? | Retenu : 3 réservations en cours, comme un adulte. |

## MED-204 - Quality gate de mutation

- Score mesuré : 100 % sur le paquet `fr.tilleuls.mediatheque.reservation` (38 mutations générées, 38 tuées).
- Seuil choisi, et pourquoi :
- Score de la Pull Request de preuve :

## MED-205 (bonus) - Revue par Copilot

- Sans instructions, Copilot a trouvé / manqué :
- Avec instructions, Copilot a trouvé / manqué :
- Deux revues de la même Pull Request donnent-elles les mêmes remarques ?
- Une approbation de Copilot doit-elle compter pour merger ? Ma position :
