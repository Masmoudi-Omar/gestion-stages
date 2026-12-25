# Chapitre 3 – Diagrammes (partie de l'étudiant B)

## Couche `service`

Les cinq services métier de l'étudiant B suivent le schéma de l'atelier 02 : une interface
`I<Domaine>Service` et une implémentation `<Domaine>ServiceImpl` annotée `@Service`. Les
contrôleurs et la couche REST ne dépendent que des interfaces ; l'injection est faite par champ
avec `@Autowired`. Chaque implémentation est `@Transactional` et protège ses méthodes sensibles
par `@Secured`.

```mermaid
classDiagram
    direction LR

    class IStageService {
        <<interface>>
        +findByEtudiant(Long idEtudiant) List~Stage~
        +findEnCours(Long idEtudiant) Stage
        +findById(Long id) Stage
        +findByEncadrant(Long idEnseignant) List~Stage~
        +creer(Stage stage) Stage
        +affecterEntreprise(Long idStage, Long idEntreprise) Stage
        +changerStatut(Long idStage, StatutStage statut) void
        +calculerProgression(Long idStage) int
    }
    class StageServiceImpl {
        <<Service>>
        -StageRepository stageRepos
        -EtudiantRepository etudiantRepos
        -EnseignantRepository enseignantRepos
        -EntrepriseRepository entrepriseRepos
        -EtapeRepository etapeRepos
        -IEtapeService etapeService
        -verifierAucunAutreEnCours(Etudiant etudiant, Long idStage) void
    }
    class IEtapeService {
        <<interface>>
        +genererEtapes(Stage stage) List~Etape~
        +findByStage(Long idStage) List~Etape~
        +findById(Long idEtape) Etape
        +soumettre(Long idEtape) Etape
        +valider(Long idEtape) Etape
        +rejeter(Long idEtape) Etape
    }
    class EtapeServiceImpl {
        <<Service>>
        +ETAPES_PAR_DEFAUT List~String~
        -EtapeRepository etapeRepos
        -StageRepository stageRepos
        -recalculerStatutStage(Stage stage) void
        -verifierStageOuvert(Stage stage) void
    }
    class IReunionService {
        <<interface>>
        +findByStage(Long idStage) List~Reunion~
        +findById(Long id) Reunion
        +ajouter(Long idStage, Reunion reunion) Reunion
        +modifier(Long id, Reunion reunion) Reunion
        +supprimer(Long id) void
    }
    class ReunionServiceImpl {
        <<Service>>
        -ReunionRepository reunionRepos
        -StageRepository stageRepos
    }
    class IObservationService {
        <<interface>>
        +findByStage(Long idStage) List~Observation~
        +findByAuteur(Long idEnseignant) List~Observation~
        +findById(Long id) Observation
        +ajouter(Long idStage, Long idAuteur, Observation observation) Observation
        +modifier(Long id, Observation observation) Observation
        +supprimer(Long id) void
    }
    class ObservationServiceImpl {
        <<Service>>
        -ObservationRepository observationRepos
        -StageRepository stageRepos
        -EnseignantRepository enseignantRepos
        -verifierStageModifiable(Stage stage) void
    }
    class ILivrableService {
        <<interface>>
        +findByStage(Long idStage) List~Livrable~
        +findById(Long id) Livrable
        +ajouter(Long idStage, Livrable livrable) Livrable
        +modifier(Long id, Livrable livrable) Livrable
        +supprimer(Long id) void
    }
    class LivrableServiceImpl {
        <<Service>>
        -LivrableRepository livrableRepos
        -StageRepository stageRepos
        -verifierChamps(Livrable livrable) void
    }
    class StageRepository
    class EtapeRepository
    class EtudiantRepository
    class EnseignantRepository
    class EntrepriseRepository
    class ReunionRepository
    class ObservationRepository
    class LivrableRepository

    IStageService <|.. StageServiceImpl
    IEtapeService <|.. EtapeServiceImpl
    IReunionService <|.. ReunionServiceImpl
    IObservationService <|.. ObservationServiceImpl
    ILivrableService <|.. LivrableServiceImpl

    StageServiceImpl --> StageRepository
    StageServiceImpl --> EtudiantRepository
    StageServiceImpl --> EnseignantRepository
    StageServiceImpl --> EntrepriseRepository
    StageServiceImpl --> EtapeRepository
    StageServiceImpl --> IEtapeService : genere les etapes

    EtapeServiceImpl --> EtapeRepository
    EtapeServiceImpl --> StageRepository
    ReunionServiceImpl --> ReunionRepository
    ReunionServiceImpl --> StageRepository
    ObservationServiceImpl --> ObservationRepository
    ObservationServiceImpl --> StageRepository
    ObservationServiceImpl --> EnseignantRepository
    LivrableServiceImpl --> LivrableRepository
    LivrableServiceImpl --> StageRepository

    note for StageServiceImpl : @Transactional et @Secured par methode
    note for EtapeServiceImpl : Repositories seulement : pas de cycle avec IStageService
```

*Figure 3.3 – Diagramme de classes de la couche `service` (source : `diagrammes/classes-services.mmd`)*

- **Sens des dépendances.** Les flèches pleines vont de l'implémentation vers les repositories
  utilisés. `StageServiceImpl` est le seul service à dépendre d'un autre service :
  `IEtapeService`, pour générer les cinq étapes par défaut juste après la création d'un stage.
  `EtapeServiceImpl` n'appelle pas `IStageService` ; il recalcule le statut du stage directement
  avec `StageRepository`, ce qui évite un cycle de beans Spring.
- **Méthodes privées.** Seules les méthodes privées qui portent une règle métier sont
  représentées (`verifierAucunAutreEnCours`, `recalculerStatutStage`,
  `verifierStageModifiable`...). Les accesseurs et les constructeurs ne le sont pas.
- **Sécurité.** `@Secured` est appliqué sur chaque méthode : lecture pour les rôles concernés,
  écriture des étapes par `ROLE_ETUDIANT` (soumission) ou `ROLE_ENSEIGNANT`
  (validation/rejet), gestion des livrables réservée à `ROLE_ETUDIANT`, gestion des réunions et
  observations par `ROLE_ADMIN` et `ROLE_ENSEIGNANT`. Un contrôleur ne peut donc pas contourner
  ces règles, même en appelant la méthode directement.
- **Exceptions.** Les méthodes lèvent `IllegalArgumentException` (données invalides),
  `IllegalStateException` (règle de transition non respectée) ou `NoSuchElementException`
  (identifiant inconnu). Le contrôleur enseignant transforme `IllegalStateException` en message
  d'erreur flash ; les autres exceptions remontent au gestionnaire d'erreurs de Spring.

## Déploiement

```mermaid
flowchart TB
    subgraph hote["Machine hote (Docker Desktop)"]
        navigateur["Navigateur<br/>http://localhost (Angular)<br/>http://localhost:8080 (SSR)"]

        subgraph compose["docker compose : reseau bridge, 3 conteneurs"]
            subgraph frontend["frontend (nginx:alpine) - port 80:80"]
                nginx["Angular dist/ + nginx.conf<br/>proxy /api vers backend:8080"]
            end
            subgraph backend["backend (eclipse-temurin:21-jre) - port 8080:8080"]
                jar["app.jar<br/>Spring Boot 4.2.1<br/>SSR + API REST + DataInitializer"]
            end
            subgraph db["db (postgres:18)"]
                pg[("PostgreSQL 18<br/>base gestion_stages")]
                volume[("volume nomme pgdata<br/>/var/lib/postgresql")]
            end
        end
    end

    navigateur -->|"HTTP :80"| nginx
    navigateur -->|"HTTP :8080 /login /admin /enseignant"| jar
    nginx -->|"proxy /api"| jar
    jar -->|"JDBC :5432"| pg
    pg --- volume
```

*Figure 3.4 – Diagramme de déploiement Docker (source : `diagrammes/deploiement.mmd`)*

- **Trois conteneurs, un seul réseau.** Le navigateur accède à l'espace étudiant par le port 80
  (nginx) et au back office par le port 8080 (Spring Boot). nginx transmet `/api` à
  `backend:8080` : le navigateur ne voit qu'une origine par interface, d'où l'absence de CORS.
- **Volumes et persistance.** Seule la base possède un volume nommé (`pgdata`). Le backend et le
  frontend sont sans état : ils peuvent être reconstruits ou remplacés sans perte de données.
  Avec PostgreSQL 18, le point de montage est `/var/lib/postgresql` (le répertoire de données
  par défaut est `/var/lib/postgresql/18/docker`).
- **Images multi-étapes.** `backend/Dockerfile` compile avec `maven:3.9-eclipse-temurin-21`
  puis ne conserve que le JRE 21 (`eclipse-temurin:21-jre`) et le jar Spring Boot. Aucun
  Maven n'est nécessaire sur la machine hôte. Le `Dockerfile` du frontend (Node puis
  `nginx:alpine`) appartient à l'étudiant D.
- **Démarrage ordonné.** Le service `db` expose un `healthcheck` (`pg_isready`) ; `backend`
  attend `condition: service_healthy` avant de démarrer, sinon Hibernate échouerait à la
  connexion. `frontend` dépend de `backend`.
- **Configuration.** `SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/gestion_stages` remplace
  `localhost` par le nom du service Docker. `SPRING_JPA_HIBERNATE_DDL_AUTO=update` conserve le
  schéma et les données du volume entre deux démarrages. `JWT_SECRET` peut être fourni par
  l'environnement pour garder les jetons valides après un redémarrage.
