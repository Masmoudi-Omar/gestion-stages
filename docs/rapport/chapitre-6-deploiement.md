# Chapitre 6 – Tests et déploiement (partie B : Docker et services)

## 6.1 Conteneurisation du backend

`backend/Dockerfile` est une construction en deux étapes :

1. **Étape de compilation** (`FROM maven:3.9-eclipse-temurin-21 AS build`) : le `pom.xml` puis
   `src/` sont copiés dans `/build`, et `mvn -B -q -DskipTests package` produit le jar
   exécutable `gestion-stages-0.0.1-SNAPSHOT.jar`. Les tests ne sont pas relancés pendant la
   construction de l'image : ils le sont séparément avec la base de test.
2. **Étape d'exécution** (`FROM eclipse-temurin:21-jre`) : seul le JRE 21 et le jar sont
   conservés. `COPY --from=build /build/target/gestion-stages-*.jar app.jar` récupère l'artefact
   de l'étape précédente, `EXPOSE 8080` documente le port, et
   `ENTRYPOINT ["java", "-jar", "/app/app.jar"]` lance l'application. Aucun Maven ni code
   source n'est présent dans l'image finale.

`backend/.dockerignore` exclut `target/`, `.mvn/`, les scripts `mvnw` et les fichiers IDE du
contexte de construction.

## 6.2 `docker-compose.yml`

Le fichier racine décrit trois services sur le réseau bridge par défaut de Compose :

| Service | Image / construction | Ports | Rôle |
| --- | --- | --- | --- |
| `db` | `postgres:18` | aucun port exposé (accès interne) | Base `gestion_stages`, utilisateur `postgres` |
| `backend` | `build: ./backend` | `8080:8080` | Application Spring Boot |
| `frontend` | `build: ./frontend` | `80:80` | Application Angular servie par nginx |

- **Santé de la base** : `healthcheck` exécute `pg_isready -U postgres -d gestion_stages` toutes
  les 5 secondes (10 essais). `backend` déclare
  `depends_on: db: condition: service_healthy` : il ne démarre qu'une fois PostgreSQL prêt,
  ce qui évite les échecs de connexion Hibernate au démarrage.
- **Volume** : `pgdata:/var/lib/postgresql`. Avec PostgreSQL 18, le répertoire de données par
  défaut est `/var/lib/postgresql/18/docker` et le volume doit être monté sur
  `/var/lib/postgresql` (le plan d'équipe citait `/var/lib/postgresql/data`, hérité des
  versions précédentes ; le point de montage a été adapté à l'image `postgres:18`).
- **Environnement du backend** :
  `SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/gestion_stages` (le nom d'hôte est le nom du
  service Compose), `SPRING_DATASOURCE_USERNAME=postgres`,
  `SPRING_DATASOURCE_PASSWORD=postgres`, `SPRING_JPA_HIBERNATE_DDL_AUTO=update` (les données du
  volume sont conservées entre deux démarrages) et `JWT_SECRET: ${JWT_SECRET:-}` (vide par
  défaut : clé aléatoire à chaque démarrage).
- **Frontend** : `depends_on: backend`. Le `frontend/Dockerfile` et la configuration nginx qui
  redirige `/api` vers `backend:8080` appartiennent à l'étudiant D ; le service est déjà
  déclaré dans le compose pour que la pile soit complète dès leur livraison.

## 6.3 Procédure d'installation sur une machine propre

Prérequis : Docker Desktop (Windows/macOS) ou Docker Engine avec le plugin Compose v2. Ni
Java, ni Maven, ni Node ne sont nécessaires sur la machine hôte.

```bash
git clone <url-du-depot> gestion-stages
cd gestion-stages
docker compose up --build
```

1. Compose construit l'image `backend` (compilation Maven dans le conteneur) et l'image
   `frontend` (une fois le `Dockerfile` de D livré), crée le volume `pgdata` et démarre `db`.
2. Quand `db` est saine, `backend` démarre. Hibernate met à jour le schéma (`update`) et
   `DataInitializer` insère le jeu de démonstration si la base est vide.
3. Accès :
   - back office (administrateur, enseignant) : `http://localhost:8080` ; la page de
     connexion `/login` et les pages `/admin`, `/enseignant` sont servies par le backend ;
   - espace étudiant : `http://localhost` (nginx, une fois le frontend livré) ;
   - comptes de démonstration : `admin` / `admin123`, `mona` ou `hedi` / `prof123`,
     `sami`, `lina`, `karim`, `nour`, `ines` / `etud123`.
4. Arrêt : `docker compose down` (le volume est conservé). Remise à zéro :
   `docker compose down -v` (supprime le volume, donc la base). Pour une clé JWT stable :
   `JWT_SECRET=<32 caractères minimum> docker compose up --build`.
5. Si le `frontend/Dockerfile` n'est pas encore présent :
   `docker compose up --build db backend` démarre seulement la base et le backend.

## 6.4 Tests JUnit

Les tests sont des tests d'intégration Spring Boot exécutés sur PostgreSQL (aucune base en
mémoire) : `@SpringBootTest` charge tout le contexte, `@Transactional` annule les écritures de
chaque test, et les tests MockMvc utilisent la vraie chaîne de sécurité. La base de test est
désignée par la variable d'environnement `SPRING_DATASOURCE_URL` ; le fichier
`backend/src/test/resources/application.properties` désactive `DataInitializer`
(`app.init-data=false`) pour que les fixtures gardent des identifiants libres.

```bash
cd backend
# Linux / macOS
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/gestion_stages ./mvnw test
# Windows PowerShell
$env:SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/gestion_stages'; .\mvnw.cmd test
```

### 6.4.1 Tests écrits par B (59 tests)

| Classe | Nombre | Règles couvertes |
| --- | --- | --- |
| `service.StageServiceTest` | 9 | création + 5 étapes générées + `EN_ATTENTE`, refus des données invalides, tri de l'historique et des stages par encadrant, `EN_COURS` unique, `TERMINE` conditionné aux étapes validées, affectation d'entreprise, calcul de progression, droits `@Secured` |
| `service.EtapeServiceTest` | 9 | cycle complet soumission → validation / rejet → nouveau statut du stage, transitions interdites, stage clos ou annulé figé, unicité du stage `EN_COURS`, génération refusée sur stage non enregistré ou déjà pourvu, droits par rôle (`ETUDIANT` soumet, `ENSEIGNANT` valide/rejette, `ADMIN` ne fait ni l'un ni l'autre) |
| `service.ReunionServiceTest` | 6 | ajout + tri par date décroissante, modification limitée aux trois champs, suppression, refus des données invalides, lecture seule pour l'étudiant, gestion par l'enseignant |
| `service.ObservationServiceTest` | 9 | stage/auteur/type/date renseignés par le service, refus d'un contenu invalide, tri par date, filtre par auteur, modification limitée à contenu/type, stage clos non modifiable, suppression, droits |
| `service.LivrableServiceTest` | 8 | stage et date de dépôt renseignés, tri, validation du titre et du lien `http(s)`, modification limitée aux trois champs, suppression, dépôt réservé à l'étudiant, lecture seule pour l'enseignant et l'administrateur |
| `controller.EnseignantControllerTest` | 18 | liste des étudiants et historique complet, isolation entre encadrants (Mona ne voit pas les stages de Hedi), rendu de la fiche complète, boutons d'étape seulement pour `SOUMISE`, validation/rejet et recalcul du statut, erreur flash sur transition interdite, CRUD réunion et observation (rendu, redirections, flash, base), validation des formulaires, CSRF obligatoire, observation d'un stage clos non modifiable, observation d'un collègue non modifiable, accès croisé interdit (403), rôle étudiant interdit |

Les tests MockMvc combinent deux mécanismes : `@WithMockUser` pour les appels de service du
`@BeforeEach`, et `SecurityMockMvcRequestPostProcessors.user("mona").roles("ENSEIGNANT")` sur
chaque requête HTTP (le contexte de sécurité du thread de test est vidé par la chaîne de
filtres à la fin de chaque requête). Les POST portent `.with(csrf())`, sauf le test qui vérifie
justement qu'un POST sans jeton est refusé (403). Les assertions relisent la base via
`EntityManager.flush()/clear()` et les repositories après chaque requête.

### 6.4.2 Résultat global

La suite complète (tests de l'étudiant A + tests de B) compte **101 tests, 0 échec,
0 erreur** : 18 tests contrôleur, 41 tests service de B (9 + 9 + 6 + 9 + 8), 21 tests de
repositories, 11 tests de sécurité, 9 tests du service utilisateur et 1 test de chargement de
contexte.

## 6.5 Vérifications effectuées et limites connues

- `docker compose config` valide la syntaxe et l'interpolation du compose (3 services, volume,
  dépendances). Le démon Docker n'étant pas démarré sur la machine de développement,
  `docker compose up --build` n'a pas pu être exécuté ; la construction de l'image backend
  devra être vérifiée sur une machine avec Docker actif.
- Le démarrage réel du jar du backend sur une base PostgreSQL vierge a été vérifié :
  `DataInitializer` crée 1 administrateur, 2 enseignants, 5 étudiants, 3 entreprises et 7 stages
  avec les statuts et progressions attendus (dont 2 réunions, 1 observation et 1 livrable), et
  les 8 mots de passe sont stockés hachés en BCrypt.
- L'espace enseignant est vérifié par les 18 tests MockMvc (rendu Thymeleaf compris). La
  connexion navigateur réelle dépend de la page `login.html` de l'étudiant C, non encore
  livrée ; de même, le service `frontend` du compose dépend du `Dockerfile` de l'étudiant D.
