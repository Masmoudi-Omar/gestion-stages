# Espace étudiant — Application Angular (étudiant D)

Interface CSR de l'*étudiant stagiaire* : connexion JWT, historique des stages,
détail d'un stage, soumission des étapes, gestion des livrables et consultation des
observations de l'encadrant. Elle consomme l'API REST Spring Boot (`/api/**`) via un
proxy (nginx en Docker, `proxy.conf.json` en développement) : aucune configuration CORS.

## Périmètre — acteur étudiant uniquement

L'application Angular est l'interface **CSR** réservée à l'acteur *étudiant stagiaire*
(`ROLE_ETUDIANT`), conformément au découpage du projet : SSR et CSR couvrent des acteurs
différents, jamais les mêmes écrans. Les comptes administrateur (`ROLE_ADMIN`) et
enseignant (`ROLE_ENSEIGNANT`) utilisent le back-office SSR Thymeleaf du backend
(<http://localhost:8080>) : l'application refuse leur connexion (le rôle
`ROLE_ETUDIANT` est obligatoire) et l'API `/api/**` leur répond `403`.

## Prérequis

- Node.js 24+ et npm (ou Docker, voir plus bas : rien n'est requis sur la machine hôte).

## Démarrage en développement

```bash
cd frontend
npm install
npm start          # ng serve -> http://localhost:4200
```

Par défaut, `src/environments/environment.ts` a `useMock: false` : l'application
appelle l'API REST réelle. Lancer le backend Spring Boot (port 8080) à côté
(`cd ../backend && .\mvnw.cmd spring-boot:run` ou Docker) ; `proxy.conf.json` relaie
alors `/api` vers `http://localhost:8080`. Compte de démonstration : `sami` / `etud123`.

Pour démontrer l'interface **sans backend REST**, passer `useMock` à `true` — c'est le
seul changement. Un intercepteur (`src/app/core/mock/mock-backend.interceptor.ts`)
répond alors à toutes les routes `/api/**` avec les mêmes données de démonstration
(alignées sur `DataInitializer`).

> Les contrôleurs REST (`StageRestController`, `EtapeRestController`,
> `LivrableRestController`, `ObservationRestController`) et les DTO vivent côté
> `backend/src/main/java/spring/stage/{rest,dto}` (étudiant D, hors de ce dossier).

## Contrat d'API consommé

Toutes les requêtes (sauf le login) portent `Authorization: Bearer <jeton>` ; un 401
efface la session et renvoie vers `/login`. Les erreurs ont la forme
`{"message": "...", "statut": n}`.

| Méthode | Chemin | Corps | Réponse |
| --- | --- | --- | --- |
| POST | `/api/auth/login` | `{username, password}` | `{token, username, roles}` |
| GET | `/api/stages` | — | `Stage[]` (historique, plus récent d'abord) |
| GET | `/api/stages/{id}` | — | `Stage` |
| GET | `/api/stages/{id}/etapes` | — | `Etape[]` (triées par ordre) |
| PUT | `/api/etapes/{id}/soumettre` | — | `Etape` |
| GET | `/api/stages/{id}/livrables` | — | `Livrable[]` |
| POST | `/api/livrables` | `LivrableSaisie` | `Livrable`, 201 |
| PUT | `/api/livrables/{id}` | `LivrableSaisie` | `Livrable` |
| DELETE | `/api/livrables/{id}` | — | 204 |
| GET | `/api/stages/{id}/observations` | — | `Observation[]` |

Les interfaces TypeScript (`src/app/core/models.ts`) miroir des DTO Java :

- `Stage` : `id`, `sujet`, `dateDebut`, `dateFin`, `statut`, `anneeUniversitaire`,
  `progression`, `entreprise`, `villeEntreprise`, `encadrant`, `etudiant`.
- `Etape` : `id`, `libelle`, `ordre`, `dateEcheance`, `statut`, `dateValidation`, `stageId`.
- `Livrable` : `id`, `titre`, `description`, `lien`, `dateDepot`, `stageId`.
- `Observation` : `id`, `contenu`, `type`, `dateCreation`, `auteur`, `stageId`.
- `StatutStage` : `EN_ATTENTE | EN_COURS | TERMINE | ANNULE` ;
  `StatutEtape` : `EN_ATTENTE | SOUMISE | VALIDEE | REJETEE`.

Dates au format `yyyy-MM-dd`.

## Structure

```text
src/
  environments/            environment.ts (dev, API réelle ; useMock: true = démo sans backend), environment.prod.ts (Docker, API réelle)
  app/
    core/
      auth.service.ts      login, stockage du jeton, session
      jwt.interceptor.ts   en-tête Authorization + gestion du 401
      auth.guard.ts        protège les pages /stages/**
      api/                 stage.service.ts, etape.service.ts, livrable.service.ts, observation.service.ts
      mock/                backend simulé (mode mock uniquement)
      models.ts            interfaces TypeScript miroir des DTO
      libelles.ts          libellés et classes CSS des statuts
    pages/
      login/               connexion
      mes-stages/          historique des stages
      mon-stage/           détail d'un stage + accès rapide
      mes-etapes/          étapes et soumission
      mes-livrables/       liste + ajout / modification / suppression
      observations/        observations de l'encadrant
  styles.css               design system global
proxy.conf.json            proxy dev /api -> http://localhost:8080
nginx.conf                 hôte :80, SPA fallback + proxy /api -> backend:8080
Dockerfile                 build multi-étapes Node 24 -> nginx:alpine
```

## Tests et build

```bash
npm test           # Vitest (composant racine, AuthService, jwtInterceptor)
npm run build      # build production dans dist/gestion-stages-frontend/browser
```

## Docker

Le service `frontend` de `docker-compose.yml` construit ce dossier :

```bash
docker compose up --build db backend frontend   # depuis la racine du dépôt
```

L'application est servie sur <http://localhost> (port 80) et relaie `/api` vers
`http://backend:8080`. En production, `environment.prod.ts` met `useMock` à `false` :
l'application utilise le vrai backend.
