# Chapitre 3 — Diagrammes de classes (partie de l'étudiant A)

## Couche `model`

![Diagramme de classes du modèle](diagrammes/classes-model.png)

*Figure 3.1 — Diagramme de classes de la couche `model`*

- Une double flèche représente une relation bidirectionnelle. `Stage` porte les clés étrangères
  vers l'étudiant, l'encadrant et l'entreprise.
- L'encadrant et l'entreprise sont facultatifs (`0..1`) : ils sont affectés après la création du stage.
- Le losange plein représente une composition : le suivi est supprimé avec le stage (`CascadeType.ALL`).
  Chaque élément du suivi connaît aussi son stage, dont il porte la clé étrangère.
- Les constructeurs, les accesseurs et `toString()` ne sont pas représentés.

## Package `security`

![Diagramme de classes de la sécurité](diagrammes/classes-securite.png)

*Figure 3.2 — Diagramme de classes de la sécurité*

- `AuthRestController` vérifie les identifiants et délivre le jeton.
- `JwtAuthFilter` contrôle ce jeton à chaque requête vers `/api/**`.
- `UtilisateurDetailsService` relie Spring Security aux comptes de la table `personne`. Il sert aux
  deux chaînes.
- `UserDetailsService`, `AuthenticationManager` et `OncePerRequestFilter` sont fournis par Spring.
