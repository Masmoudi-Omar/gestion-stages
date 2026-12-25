# Gestion des stages

Application de gestion et de suivi des stages etudiants : un back office SSR
(Thymeleaf) pour l'administrateur pedagogique et l'enseignant encadrant, et une
application Angular (CSR) pour l'etudiant stagiaire, servie par une API REST
Spring Boot.

## Architecture

| Conteneur | Role | Technologie | Port hote |
| --- | --- | --- | --- |
| `db` | Base de donnees | PostgreSQL 18 | interne (reseau Docker) |
| `backend` | API REST `/api/**`, pages SSR `/admin/**`, `/enseignant/**` | Spring Boot 4.2.1, Java 21, Maven | `8080` |
| `frontend` | Espace etudiant (CSR) | Angular + nginx | `80` |

Le navigateur ne parle qu'a une seule origine par interface : le back office
est servi par le backend sur `http://localhost:8080`, l'espace etudiant par
nginx sur `http://localhost` qui redirige `/api` vers `backend:8080`.
La base est persistee dans le volume nomme `pgdata`.

## Demarrage avec Docker

Prerequis : Docker Desktop (ou Docker Engine + Compose v2). Maven, Java et Node
ne sont **pas** necessaires sur la machine hote : les deux images sont
construites en multi-etapes.

```bash
git clone <url-du-depot> gestion-stages
cd gestion-stages
docker compose up --build
```

- Back office (administrateur, enseignant) : <http://localhost:8080>
  (page de connexion `/login`, puis `/admin` ou `/enseignant`).
- Espace etudiant : <http://localhost>.
- Base : accessible depuis le reseau Docker, par exemple
  `docker compose exec db psql -U postgres -d gestion_stages`.

> **Dependance en cours d'integration** : le service `frontend` construit
> `./frontend`, qui doit contenir le `Dockerfile` et la configuration nginx
> (proxy `/api` vers `backend:8080`) livres par l'etudiant D. Tant que ce
> fichier n'est pas present, lancer uniquement la base et le backend :
>
> ```bash
> docker compose up --build db backend
> ```

Arret et remise a zero :

```bash
docker compose down       # arrete les conteneurs, garde les donnees
docker compose down -v    # arrete et supprime aussi le volume pgdata (base vierge)
```

Au premier demarrage sur une base vierge, `DataInitializer` insere le jeu de
donnees de demonstration. Avec `SPRING_JPA_HIBERNATE_DDL_AUTO=update` (valeur
du compose), les donnees survivent aux redemarrages ; l'initialiseur detecte
une base deja peuplee et ne cree pas de doublons.

### Variables d'environnement

| Variable | Valeur par defaut (compose) | Role |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://db:5432/gestion_stages` | Base PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | Utilisateur de la base |
| `SPRING_DATASOURCE_PASSWORD` | `postgres` | Mot de passe de la base |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `update` dans Docker, `create` en local | Gestion du schema |
| `JWT_SECRET` | vide (cle aleatoire a chaque demarrage) | Cle de signature des jetons ; 32 caracteres minimum pour eviter de reconnecter les etudiants a chaque redemarrage |
| `APP_INIT_DATA` | `true` (absent = actif) | Mettre a `false` pour demarrer sans le jeu de demonstration |

Exemple avec une cle JWT stable :

```bash
JWT_SECRET=une-cle-de-plus-de-32-caracteres-aleatoire docker compose up --build
```

## Comptes de demonstration

| Identifiant | Mot de passe | Role | Acces |
| --- | --- | --- | --- |
| `admin` | `admin123` | Administrateur pedagogique | `/admin` |
| `mona` | `prof123` | Enseignant encadrant (Informatique) | `/enseignant` |
| `hedi` | `prof123` | Enseignant encadrant (Reseaux et telecoms) | `/enseignant` |
| `sami`, `lina`, `karim`, `nour`, `ines` | `etud123` | Etudiants stagiaires | espace Angular `/` (JWT) |

Le jeu de donnees contient aussi 3 entreprises (ACME Digital, TechnoSoft,
MediNet) et 7 stages : des historiques `TERMINE` a 100 %, des stages `EN_COURS`
a differents avancements (20 %, 40 %, avec une etape `SOUMISE` a valider) et des
stages `EN_ATTENTE` a 0 %. Le stage courant de Sami contient en plus deux
reunions, une observation et un livrable d'exemple. Les mots de passe sont
stockes haches en BCrypt.

## Developpement local (sans Docker)

Prerequis : JDK 21, Maven (ou le wrapper `mvnw` / `mvnw.cmd` fourni) et
PostgreSQL 18 sur `localhost:5432` avec la base `gestion_stages`
(utilisateur/mot de passe `postgres`/`postgres`, valeurs de
`backend/src/main/resources/application.properties`).

```bash
cd backend
./mvnw spring-boot:run          # Windows : mvnw.cmd spring-boot:run
```

En local, `spring.jpa.hibernate.ddl-auto=create` reconstruit le schema a chaque
demarrage : le jeu de donnees de demonstration est reinjecte a chaque fois.

### Tests

Les tests utilisent la meme base PostgreSQL (variable `SPRING_DATASOURCE_URL`
pour pointer vers une base de test) et desactivent le jeu de demonstration via
`backend/src/test/resources/application.properties` (`app.init-data=false`) :

```bash
cd backend
# Linux / macOS
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/gestion_stages ./mvnw test
# Windows PowerShell
$env:SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/gestion_stages'; .\mvnw.cmd test
```

## Structure du depot

```text
backend/     application Spring Boot (modele, repositories, services, securite,
             controleur et templates enseignant, initialisation, tests)
frontend/    application Angular de l'etudiant (etudiant D)
docs/        notes d'equipe, briefs par etudiant, chapitres du rapport
docker-compose.yml   pile db + backend + frontend
```

## Depannage rapide

- **Le port 8080 ou 80 est deja utilise** : modifier la partie gauche des
  mappings `ports` dans `docker-compose.yml` (par exemple `"8081:8080"`).
- **`frontend` ne construit pas** : verifier que `frontend/Dockerfile` existe
  (livrable de l'etudiant D), ou demarrer seulement `db` et `backend`.
- **Comptes absents** : la base contient deja des donnees ou
  `APP_INIT_DATA=false` ; pour repartir de zero, `docker compose down -v`.
- **Reconnexion apres redemarrage du backend** : definir `JWT_SECRET` (sinon
  la cle de signature change a chaque demarrage).
