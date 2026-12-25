# Chapitre 5 – Collaboration et intégration (partie de l'étudiant B)

## 5.1 Répartition du travail

Le projet a été découpé en quatre périmètres fermés, chacun avec sa branche `feature/<initiale>-<sujet>`
et ses fichiers propres. Les frontières ont été respectées : aucun fichier d'un autre étudiant n'a
été modifié.

| Étudiant | Périmètre | Fichiers principaux |
| --- | --- | --- |
| A | Domaine, persistance, sécurité | `model/`, `repository/`, `security/`, `config/`, `application.properties`, `pom.xml`, `service/IUtilisateurService*` |
| B | Règles métier et espace enseignant | `service/IStageService*`, `IEtapeService*`, `IReunionService*`, `IObservationService*`, `ILivrableService*`, `controller/EnseignantController`, `templates/enseignant/`, `init/DataInitializer`, `backend/Dockerfile`, `docker-compose.yml`, `README.md` |
| C | Fondation SSR et administration | `templates/layout.html`, `fragments/`, `login.html`, `erreur/`, `admin/`, `statistiques/`, `static/`, `controller/AdminController`, `StatistiqueController`, services entreprise/affectation/statistiques |
| D | API REST et application Angular | `rest/`, `dto/`, `frontend/` |

## 5.2 Démarche Git

- Deux branches de référence : `main` (remise initiale) et `develop` (intégration).
- Une branche par fonctionnalité, créée depuis `develop`, nommée `feature/b-<sujet>`.
- Un commit par fonctionnalité, avec un message au format `type: description` (`feat(service): ...`,
  `feat(enseignant): ...`, `feat(init): ...`, `feat(docker): ...`), puis fusion dans `develop`
  avec `git merge --no-ff` pour conserver un commit de fusion par fonctionnalité (équivalent local
  d'une pull request ; l'outil `gh` n'étant pas disponible, les pull requests n'ont pas pu être
  ouvertes sur GitHub).
- Les branches de fonctionnalité et `develop` sont poussées sur `origin`.

| Branche | Commit de fonctionnalité | Fusion dans `develop` | Contenu |
| --- | --- | --- | --- |
| `feature/b-services-stage-etape` | `6e4e645` | `394c6bf` | `IStageService`/`StageServiceImpl`, `IEtapeService`/`EtapeServiceImpl`, tests `StageServiceTest`, `EtapeServiceTest` |
| `feature/b-services-suivi` | `6c221e1` | `cf6d114` | `IReunionService`/`ReunionServiceImpl`, `IObservationService`/`ObservationServiceImpl`, `ILivrableService`/`LivrableServiceImpl`, tests des trois services |
| `feature/b-enseignant-ssr` | `9c3b337` | `9d14705` | `EnseignantController`, 7 fichiers sous `templates/enseignant/`, `EnseignantControllerTest` |
| `feature/b-seed-data` | `b9609af` | `d3a5960` | `init/DataInitializer`, `src/test/resources/application.properties` |
| `feature/b-docker` | `ee83191` | `0a0115a` | `backend/Dockerfile`, `backend/.dockerignore`, `docker-compose.yml`, `README.md` |
| `feature/b-docs` | ce document et les chapitres 3, 4, 5, 6 | – | `docs/BRIEF-ETUDIANT-B.md`, diagrammes et chapitres de rapport |

## 5.3 Points d'intégration et écarts assumés

L'ordre de développement a suivi les dépendances réelles : les services s'appuient sur le modèle,
les repositories et la sécurité livrés par A ; le contrôleur et les templates s'appuient sur les
services de B ; l'initialisation utilise les services et les repositories ; le déploiement
enveloppe le tout.

Trois dépendances amont n'étaient pas encore livrées au moment où B en avait besoin. Chacune a
été traitée sans sortir de son périmètre :

1. **`templates/layout.html` et `login.html` (C) absents.** Les pages `templates/enseignant/`
   sont autonomes grâce au fragment local `fragments.html` (en-tête, CSS, messages). La
   connexion navigateur réelle attend la page de login de C ; les pages enseignant sont testées
   de bout en bout avec MockMvc, rendu Thymeleaf compris. Lorsque `layout.html` arrivera, seules
   les références `th:replace` changeront.
2. **`IEntrepriseService` (C) absent.** Le jeu de démonstration enregistre les trois entreprises
   par `EntrepriseRepository` (aucune règle métier n'est portée par cette création).
3. **`frontend/Dockerfile` (D) absent.** Le service `frontend` est déjà déclaré dans
   `docker-compose.yml` (port 80, dépendance vers `backend`), mais `docker compose up --build`
   ne pourra construire le frontend qu'après la livraison du Dockerfile et de `nginx.conf` par D.
   En attendant, `docker compose up --build db backend` démarre la base et le backend.

Autre adaptation technique : le plan citait le volume PostgreSQL sur `/var/lib/postgresql/data`.
L'image `postgres:18` utilise `/var/lib/postgresql/18/docker` comme `PGDATA` et recommande le
montage sur `/var/lib/postgresql` ; le compose monte donc le volume à cet endroit pour que les
données soient réellement persistées.

## 5.4 Ce que l'intégration a appris

- **Nommer explicitement les variables de chemin.** `@ModelAttribute` reçoit aussi les variables
  d'URI : un `{id}` lié à une entité `Reunion` ou `Observation` remplissait son champ `id`, et le
  service refusait alors la création (« une nouvelle entité ne doit pas avoir d'id »). Les noms
  `idStage`, `idEtape`, `idReunion`, `idObservation` ont corrigé le problème.
- **Tester avec le vrai contexte de sécurité.** Dans les tests MockMvc, `@WithMockUser` ne couvre
  que le thread de préparation ; chaque requête porte son utilisateur (`user("mona").roles(...)`)
  et son jeton CSRF (`csrf()`), et la chaîne de filtres vide le contexte à la fin de la requête.
- **Isoler les tests du jeu de démonstration.** Un fichier `application.properties` dans
  `src/test/resources` masque celui de `src/main/resources` ; il reprend donc les propriétés
  principales avec `app.init-data=false` pour que `DataInitializer` ne soit pas exécuté.
- **Vérifier les hypothèses du plan sur les images.** Le point de montage du volume PostgreSQL 18
  et la condition `service_healthy` sont des détails de déploiement qui se voient dès le premier
  démarrage sur une machine propre.
