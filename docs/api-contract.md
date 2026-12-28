# Contrat d'API REST — espace étudiant (CSR)

Propriétaire : étudiant D. Toute évolution de ce contrat se discute avec A (sécurité)
et B (services `IStageService`, `IEtapeService`, `ILivrableService`, `IObservationService`).

L'API sert uniquement l'acteur **Étudiant stagiaire** consommé par l'application Angular
(`frontend/`). Le back-office (administrateur, enseignant) reste en SSR Thymeleaf et
n'utilise pas ces routes.

- Base : `/api` (même origine que l'application Angular : proxy `proxy.conf.json` en
  développement, nginx en Docker — aucune configuration CORS n'est nécessaire).
- Format : JSON UTF-8, `Content-Type: application/json`.
- Authentification : JWT stateless (`Authorization: Bearer <jeton>`) sur toutes les routes
  sauf `POST /api/auth/login`. Le jeton dure 2 heures.
- **Toutes les ressources sont limitées à l'étudiant connecté**, résolu depuis le jeton
  (`principal.getName()` = `username`), jamais depuis un paramètre de chemin ou de corps.
  Un stage, une étape, un livrable ou une observation appartenant à un autre étudiant
  répond `403`.

## Format d'erreur unique

Toute erreur de l'API (sécurité comprise) a la forme :

```json
{ "message": "Le titre doit contenir entre 2 et 100 caracteres", "statut": 400 }
```

| Statut | Cas |
| --- | --- |
| `400` | Validation `@Valid` (champ manquant, titre trop court, lien non `http(s)`…), corps JSON illisible, identifiant non numérique |
| `401` | Jeton absent, invalide, expiré ou compte désactivé ; identifiants de connexion incorrects |
| `403` | Ressource d'un autre étudiant, jeton sans `ROLE_ETUDIANT` (ex. administrateur) |
| `404` | Stage, étape, livrable ou observation inexistant |
| `409` | Règle métier non respectée : étape déjà soumise/validée, stage clos |

## DTO (miroir exact des interfaces TypeScript `frontend/src/app/core/models.ts`)

Les dates sont des chaînes `yyyy-MM-dd` (pas de timestamp, pas de fuseau horaire).
`null` est autorisé pour les champs optionnels indiqués.

### `StageDTO`

| Champ | Type | Description |
| --- | --- | --- |
| `id` | number | Identifiant du stage |
| `sujet` | string | Sujet du stage |
| `dateDebut` | string | Date de début `yyyy-MM-dd` |
| `dateFin` | string | Date de fin `yyyy-MM-dd` |
| `statut` | string | `EN_ATTENTE`, `EN_COURS`, `TERMINE` ou `ANNULE` |
| `anneeUniversitaire` | string \| null | Ex. `2026/2027` |
| `progression` | number | Pourcentage d'étapes `VALIDEE` (0 à 100), calculé par `IStageService` |
| `entreprise` | string \| null | Raison sociale de l'entreprise d'accueil |
| `villeEntreprise` | string \| null | Ville de l'entreprise d'accueil |
| `encadrant` | string \| null | `prenom nom` de l'enseignant encadrant |
| `etudiant` | string \| null | `prenom nom` de l'étudiant |

### `EtapeDTO`

| Champ | Type | Description |
| --- | --- | --- |
| `id` | number | Identifiant de l'étape |
| `libelle` | string | Libellé de l'étape |
| `ordre` | number | Position dans le stage (1 à 5) |
| `dateEcheance` | string \| null | Échéance éventuelle `yyyy-MM-dd` |
| `statut` | string | `EN_ATTENTE`, `SOUMISE`, `VALIDEE` ou `REJETEE` |
| `dateValidation` | string \| null | Date de validation `yyyy-MM-dd` (null si non validée) |
| `stageId` | number | Stage auquel l'étape appartient |

### `LivrableDTO`

| Champ | Type | Description |
| --- | --- | --- |
| `id` | number | Identifiant du livrable |
| `titre` | string | 2 à 100 caractères, obligatoire |
| `description` | string \| null | 500 caractères maximum, facultatif |
| `lien` | string | URL `http://` ou `https://`, 500 caractères maximum |
| `dateDepot` | string \| null | Date de dépôt `yyyy-MM-dd`, fixée à aujourd'hui par le serveur |
| `stageId` | number | Stage ciblé (obligatoire en `POST` ; envoyé aussi en `PUT`) |

Côté Angular, le corps envoyé en `POST`/`PUT` est l'interface `LivrableSaisie`
(`titre`, `description`, `lien`, `stageId`) : `id` et `dateDepot` sont ignorés par le
serveur (l'`id` de modification vient de l'URL, la date de dépôt est fixée à aujourd'hui).

### `ObservationDTO`

| Champ | Type | Description |
| --- | --- | --- |
| `id` | number | Identifiant de l'observation |
| `contenu` | string | Texte de l'observation ou de la recommandation |
| `type` | string \| null | Texte libre : `observation`, `recommandation`, etc. |
| `dateCreation` | string \| null | Date de création `yyyy-MM-dd` |
| `auteur` | string \| null | `prenom nom` de l'enseignant auteur |
| `stageId` | number | Stage concerné |

## Authentification

### `POST /api/auth/login`

Route publique (`AuthRestController`, propriétaire A).

Requête :

```json
{ "username": "sami", "password": "etud123" }
```

Réponse `200` :

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "username": "sami",
  "roles": ["ROLE_ETUDIANT"]
}
```

Erreur `401` : `{"message": "Identifiants incorrects", "statut": 401}`.
L'application Angular refuse un compte sans `ROLE_ETUDIANT` (les autres acteurs passent
par le back-office SSR).

## Endpoints de l'espace étudiant

Toutes les requêtes ci-dessous exigent `Authorization: Bearer <jeton>`.

| Méthode | Chemin | Corps | Réponse succès |
| --- | --- | --- | --- |
| GET | `/api/stages` | — | `200` `StageDTO[]` — historique, du plus récent au plus ancien |
| GET | `/api/stages/{id}` | — | `200` `StageDTO` |
| GET | `/api/stages/{id}/etapes` | — | `200` `EtapeDTO[]` — triées par `ordre` croissant |
| PUT | `/api/etapes/{id}/soumettre` | — | `200` `EtapeDTO` — `EN_ATTENTE`/`REJETEE` → `SOUMISE` |
| GET | `/api/stages/{id}/livrables` | — | `200` `LivrableDTO[]` — du plus récent au plus ancien |
| POST | `/api/livrables` | `LivrableDTO` | `201` `LivrableDTO` |
| PUT | `/api/livrables/{id}` | `LivrableDTO` | `200` `LivrableDTO` |
| DELETE | `/api/livrables/{id}` | — | `204` sans corps |
| GET | `/api/stages/{id}/observations` | — | `200` `ObservationDTO[]` — de la plus récente à la plus ancienne |

Valider ou rejeter une étape **n'est pas dans l'API** : c'est une action de l'enseignant
encadrant dans son espace SSR. Aucune route `POST/PUT/DELETE` sur les stages, étapes ou
observations n'existe côté étudiant.

### Détail par endpoint

#### `GET /api/stages`

```json
[
  {
    "id": 2,
    "sujet": "Refonte du portail intranet",
    "dateDebut": "2026-09-14",
    "dateFin": "2027-06-30",
    "statut": "EN_COURS",
    "anneeUniversitaire": "2026/2027",
    "progression": 40,
    "entreprise": "TechnoSoft",
    "villeEntreprise": "Sfax",
    "encadrant": "Mona Trabelsi",
    "etudiant": "Sami Ben Ali"
  }
]
```

#### `GET /api/stages/{id}`

Même objet `StageDTO`. `404` si le stage n'existe pas, `403` s'il appartient à un autre
étudiant.

#### `GET /api/stages/{id}/etapes`

```json
[
  {
    "id": 6,
    "libelle": "Cadrage du sujet et analyse des besoins",
    "ordre": 1,
    "dateEcheance": null,
    "statut": "VALIDEE",
    "dateValidation": "2026-12-28",
    "stageId": 2
  }
]
```

#### `PUT /api/etapes/{id}/soumettre`

Sans corps. Réponse `200` : l'`EtapeDTO` mise à jour (`statut: "SOUMISE"`,
`dateValidation: null`). Le statut du stage est recalculé par `IEtapeService`.

- `409` si l'étape est déjà `SOUMISE` ou `VALIDEE`, ou si le stage est `TERMINE`/`ANNULE`.
- `403` si l'étape appartient au stage d'un autre étudiant ; `404` si elle n'existe pas.

#### `GET /api/stages/{id}/livrables`

```json
[
  {
    "id": 1,
    "titre": "Cahier des charges",
    "description": "Premiere version du cahier des charges fonctionnel",
    "lien": "https://exemple.tn/cahier-des-charges",
    "dateDepot": "2026-12-28",
    "stageId": 2
  }
]
```

#### `POST /api/livrables`

Requête :

```json
{
  "titre": "Maquette",
  "description": "Ecrans principaux",
  "lien": "https://exemple.tn/maquette",
  "stageId": 2
}
```

Réponse `201` : `LivrableDTO` avec `id` généré et `dateDepot` fixée à aujourd'hui.
`400` si la validation échoue (`titre` 2–100 caractères, `lien` `https?://.+` et 500
caractères max, `description` 500 caractères max, `stageId` obligatoire) ; `403` si
`stageId` est le stage d'un autre étudiant ; `404` si le stage n'existe pas.

#### `PUT /api/livrables/{id}`

Même corps que `POST`. Seuls `titre`, `description` et `lien` changent : l'`id`, le stage
et la `dateDepot` ne sont jamais modifiés. `404` si le livrable n'existe pas, `403` s'il
appartient au stage d'un autre étudiant.

#### `DELETE /api/livrables/{id}`

Réponse `204 No Content`. `404` si le livrable n'existe pas, `403` s'il appartient au
stage d'un autre étudiant.

#### `GET /api/stages/{id}/observations`

```json
[
  {
    "id": 1,
    "contenu": "Bon travail sur le cadrage. Poursuivre avec la maquette des ecrans principaux.",
    "type": "recommandation",
    "dateCreation": "2026-12-28",
    "auteur": "Mona Trabelsi",
    "stageId": 2
  }
]
```

## Implémentation côté backend

| Fichier | Rôle |
| --- | --- |
| `dto/StageDTO.java`, `EtapeDTO.java`, `LivrableDTO.java`, `ObservationDTO.java` | Records DTO + contraintes Jakarta Validation sur `LivrableDTO` |
| `dto/Mapper.java` | `toDTO` / `toEntity` statiques, formatage des dates `yyyy-MM-dd`, noms complets |
| `rest/StageRestController.java` | `GET /api/stages`, `GET /api/stages/{id}` |
| `rest/EtapeRestController.java` | `GET /api/stages/{id}/etapes`, `PUT /api/etapes/{id}/soumettre` |
| `rest/LivrableRestController.java` | `GET /api/stages/{id}/livrables`, `POST/PUT/DELETE /api/livrables` |
| `rest/ObservationRestController.java` | `GET /api/stages/{id}/observations` |
| `rest/AccesEtudiant.java` | Résout l'étudiant depuis le `Principal` et vérifie la propriété d'un stage |
| `rest/GestionErreursRest.java` | `@RestControllerAdvice` : format `{"message", "statut"}` |
| `security/AuthRestController.java` (A) | `POST /api/auth/login` |
| `config/SecurityConfig.java` (A) | Chaîne `/api/**` stateless, JWT, `hasRole("ETUDIANT")` |

Les contrôleurs ne font que valider l'appartenance et déléguer aux services de B
(`IStageService`, `IEtapeService`, `ILivrableService`, `IObservationService`) :
aucune règle métier n'est réimplémentée dans `rest/`.

## Fichiers annexes

- `docs/mock.json` — réponses d'exemple pour chaque endpoint (jeu de données de
  `DataInitializer`, compte `sami` / `etud123`).
- `docs/gestion-stages.postman_collection.json` — collection Postman (importable dans
  ARC) : `POST /api/auth/login` mémorise le jeton dans la variable `token`, les autres
  requêtes l'envoient en `Bearer`.
- `frontend/` — application Angular consommant ce contrat. Par défaut elle appelle l'API
  réelle (`useMock: false`) ; `src/app/core/mock/mock-backend.interceptor.ts` permet de
  démontrer l'interface sans backend en repassant `useMock` à `true`.
