# Gestion des stages — 4-person team plan

Dec 25, 2026 · @Fatma

## Going from the subject’s three roles to our four

**Student A starts alone on the entities and repositories. The other three start the same day on work that needs no Java from A: the layout, the service interfaces, and the API contract.** That is the whole plan in one sentence.

The subject proposes three roles:

| Subject’s role | What it covers |
| --- | --- |
| Étudiant 1 | SSR: Thymeleaf pages, MVC controllers, forms, navigation |
| Étudiant 2 | REST controllers, DTOs, the CSR interface and its HTTP calls |
| Étudiant 3 | Services, repositories, JPA entities and relations, Docker, persistence tests |

Role 3 is the bottleneck: nothing compiles until the entities exist, and nothing works until the services exist. Role 1 is the largest by volume — three actors, roughly twenty screens.

So the fourth person comes from **splitting role 3 in two**, combined with the professor’s ruling that SSR and CSR must cover **different actors working simultaneously**, never the same screens twice:

- **SSR (Thymeleaf)** renders the back office — *Administrateur pédagogique* and *Enseignant encadrant*.
- **CSR (Angular)** renders the intern’s space — *Étudiant stagiaire*, as a separate application in its own container, consuming the REST API.

No feature is built twice. One back end, one database, two interfaces aimed at different people.

That gives four roles:

- **A** takes the persistence half of role 3 — entities, repositories — plus the whole security stack, which now spans two very different clients.
- **B** takes the business half of role 3 — the services that drive the internship follow-up — plus the teacher’s SSR area and the backend container.
- **C** takes the shared SSR foundation (layout, CSS, fragments) plus the administrator’s SSR area and the statistics screen.
- **D** keeps role 2 whole and grows: REST controllers, DTOs, and the entire Angular application with its own container.

Each student owns a vertical slice wherever possible — the services behind their own screens — so the only cross-team contracts are A’s entities, which everyone reads, and B’s `IStageService`, `IEtapeService` and `ILivrableService`, which D’s REST layer consumes.

Two consequences worth stating up front:

1. **The model is frozen at the end of week 1.** After that, only A edits `model/`, and only through a reviewed pull request. This single rule prevents most of the merge pain.
2. **B publishes the service interfaces before writing a line of implementation.** C and D compile against those interfaces from day two, with stub implementations returning fixed objects. Nobody waits.

One departure from the ateliers to note now: the subject explicitly asks for a **service layer** (“Développer les services et les repositories”) and for **DTOs** on the REST side. The ateliers 03 to 06 have neither — their controllers call repositories directly. We follow the subject here, using the interface + `@Service` pattern from atelier 02. DTOs stay on the REST side only; the Thymeleaf controllers bind entities directly, exactly as the ateliers do.

## What the subject mandates vs what we decide

Keeping these apart matters: the first column is non-negotiable and must appear in the report; the second is ours to justify in chapter 2 (“justification des choix”).

**Explicitly required by the subject**

| Requirement | Where it is stated |
| --- | --- |
| Spring Boot, Spring MVC, Spring Data JPA, Thymeleaf for SSR | Objectifs pédagogiques |
| REST services exposed for a CSR interface | Objectifs pédagogiques |
| Code organised in layers and coherent packages | Objectifs pédagogiques |
| Services, repositories, JPA entities and their relations | Rôle étudiant 3 |
| REST controllers and DTOs | Rôle étudiant 2 |
| Git, GitHub, branches, Pull Requests | Objectifs + rapport ch. 5 |
| Docker and Docker Compose | Objectifs + rapport ch. 6 |
| Package diagram, class diagrams per layer, deployment diagram | Rapport ch. 3 |
| Sequence diagram for one SSR and one CSR scenario | Rapport ch. 3, marked “si possible” |
| Validation and error handling | Rapport ch. 4 |
| A test strategy and its results | Rapport ch. 6 |
| Three actors with the listed features | Fonctionnalités |
| 15–20 page report + source code + video | Travail demandé |

**Our decisions, now settled**

| Decision | Settled as | Source |
| --- | --- | --- |
| Database | **PostgreSQL 18** | Team decision |
| Java | **21** | Team decision |
| Root package | `spring.stage` | Mirrors the course’s `spring.jpa` convention |
| Person modelling | `Personne` entity, `@Inheritance(SINGLE_TABLE)`, subclasses `Etudiant`, `Enseignant`, `Administrateur` | Atelier 03 part 10 |
| Student / stage | **One student, several stages (historique)** — `@OneToMany` | Professor, Q11 |
| SSR scope | **Administrateur + Enseignant**, Thymeleaf | Professor, Q2 |
| CSR scope | **Étudiant stagiaire only**, Angular | Professor, Q2 + Q3 |
| CSR packaging | **Separate Angular app, its own container** | Professor, Q3 + Q9 |
| Containers | **Three**: `db`, `backend`, `frontend` | Professor, Q9 |
| Authentication | **Required.** Form login + session for SSR, JWT stateless for `/api/**` | Professor, Q4; atelier 06 parts 01 and 02 |
| Password storage | **`BCryptPasswordEncoder`** | Best practice; the ateliers use `NoOpPasswordEncoder` for demonstration only |
| CSRF | **On** for the SSR chain, off for the stateless `/api` chain | Best practice; the standard pairing for JWT |
| CORS | **None needed** — nginx proxies `/api` to the backend in Docker, Angular’s `proxy.conf.json` does the same in dev | Best practice |
| REST base path | `/api/...`, plural nouns | Keeps REST paths clear of the SSR paths |
| DTOs | REST side only | Subject puts DTOs in role 2; SSR binds entities, as the ateliers do |
| Étapes workflow | Fixed list generated with the stage; student submits, teacher validates or rejects | Professor, Q5 |
| Livrables | Title, description, URL. **No file upload** | Professor, Q6 |
| Statistics | Count by status, company and supervisor, plus average progression | Professor, Q7 |
| Sequence diagrams | **Mandatory**, one SSR and one CSR | Professor, Q8 |
| Tests | JUnit on repositories and the main service rules | Professor, Q10 |
| Validation | Jakarta constraints on the entity + `@Valid`/`BindingResult` (SSR), `@Valid` + advice (REST) | Atelier 04 part 04 |
| Schema generation | `ddl-auto=create` until week 3, then `update` | Atelier 04 part 02 |
| Branching | `main` / `develop` / `feature/<initials>-<topic>` | Team decision |

**Where we now go beyond the ateliers, and why.** The brief is to follow the subject, and to use best practice where the subject is silent. Six items qualify, each small, each defensible in report chapter 2:

| Beyond the course | Why it is justified here |
| --- | --- |
| PostgreSQL instead of MySQL | Our choice; nothing in the subject names a database |
| JWT + a second `SecurityFilterChain` | A separate Angular origin cannot use the session chain cleanly. Atelier 06 part 02 sets this exact exercise — secure the REST API with JWT, consume it from a separate front end |
| `BCryptPasswordEncoder` | The ateliers use `NoOpPasswordEncoder` to keep the demo readable; clear-text passwords in a graded project are not defensible |
| CSRF kept on for the SSR chain | The course disables it to simplify ARC testing; we have no such need on the form pages |
| One `@RestControllerAdvice` | Report chapter 4 asks for error handling; 25 lines, one class, no new layer |
| `@Enumerated(EnumType.STRING)` for status fields | Standard JPA, one annotation, safer than free-text status strings |

Everything else stays inside what the professor demonstrated. We are not adding MapStruct, Lombok, Flyway, a `@ControllerAdvice` hierarchy, profiles, or an interface per repository.

## The data model

Everything the four of us build reads from or writes to this. Agreeing it in the kickoff meeting, field by field, is the single most valuable hour of the project.

*Diagram: Stage is the hub: all the follow-up hangs off it (data model · 10 entities, Stage at the centre)*

+ Proposed data model, 10 entities
+ Etudiant · matricule, filiere
+ Enseignant · departement
+ Entreprise · raisonSociale, ville
+ Stage (highlighted) · sujet, dateDebut, dateFin statut
+ Etape · libelle, statut
+ Livrable · titre, lien
+ Reunion · date, compteRendu
+ Observation · contenu, type
+ Etudiant, Enseignant and Administrateur extend Personne (SINGLE\_TABLE) · Personne N-N Role for security
+ Etudiant — Stage: 1-N
+ Enseignant — Stage: N-1
+ Entreprise — Stage: N-1
+ Stage — Etape: 1-N
+ Stage — Livrable: 1-N
+ Stage — Reunion: 1-N
+ Stage — Observation: 1-N

`Stage` is deliberately the hub: every follow-up entity points at it, so a controller only ever needs a stage id to find what it needs. The supervising teacher is carried by `Stage`, not by `Etudiant` — the subject says “affecter un enseignant à un étudiant”, but since a student now keeps a history of several internships, the assignment has to live on the internship being supervised.

| Entity | Key fields | Relations | Owner of the FK |
| --- | --- | --- | --- |
| `Personne` | `id`, `nom`, `prenom`, `email`, `username`, `password`, `actived` | `@ManyToMany` to `Role` | `personne_roles` join table |
| `Etudiant` | `matricule`, `filiere` | extends `Personne`; `@OneToMany(mappedBy="etudiant")` to `Stage` — **the historique** | inverse side |
| `Enseignant` | `departement` | extends `Personne`; `@OneToMany(mappedBy="encadrant")` to `Stage` | inverse side |
| `Administrateur` | — | extends `Personne` | — |
| `Role` | `role`, `description` | `@ManyToMany(mappedBy="roles")` | inverse side |
| `Entreprise` | `raisonSociale`, `adresse`, `ville`, `secteur`, `contact` | `@OneToMany(mappedBy="entreprise")` to `Stage` | inverse side |
| `Stage` | `sujet`, `dateDebut`, `dateFin`, `statut`, `annneeUniversitaire` | `@ManyToOne Etudiant`, `@ManyToOne Enseignant encadrant`, `@ManyToOne Entreprise`, four `@OneToMany` | **owns all four FKs** |
| `Etape` | `libelle`, `ordre`, `dateEcheance`, `statut`, `dateValidation` | `@ManyToOne Stage` | owns `stage_id` |
| `Livrable` | `titre`, `description`, `lien`, `dateDepot` | `@ManyToOne Stage` | owns `stage_id` |
| `Reunion` | `dateReunion`, `modalite`, `compteRendu` | `@ManyToOne Stage` | owns `stage_id` |
| `Observation` | `contenu`, `type`, `dateCreation` | `@ManyToOne Stage`, `@ManyToOne Enseignant auteur` | owns both FKs |

**The historique changes three things.** A student now has a collection of stages, so: the FK between `Etudiant` and `Stage` moves to `Stage` as a `@ManyToOne`; the Angular app needs a stage list before a stage detail; and “my current internship” becomes a query rather than a field. `StageRepository` carries it:

```java
List<Stage> findByEtudiantOrderByDateDebutDesc(Etudiant etudiant);
Stage findByEtudiantAndStatut(Etudiant etudiant, StatutStage statut);
List<Stage> findByEncadrant(Enseignant encadrant);
```

**Cascade decisions, settled now rather than after the first failure.** `Stage` cascades `ALL` to its `Etape`, `Livrable`, `Reunion` and `Observation` collections — deleting a stage removes its follow-up, which is what we want. `Entreprise`, `Enseignant` and `Etudiant` cascade nothing: deleting a company must not delete the internships that reference it, it must be refused. A owns these annotations and nobody else changes them.

**`@JsonIgnore` on every inverse collection** — `Stage.getEtapes()`, `Entreprise.getStages()`, `Etudiant.getStages()`, and so on. Without it, D’s REST endpoints recurse forever on the bidirectional relations. A adds these when the model is written, not when D hits the bug.

**Four PostgreSQL details that will bite if we miss them**

1. **`@GeneratedValue(strategy = GenerationType.IDENTITY)`**, not the bare `@GeneratedValue` the ateliers use. On PostgreSQL, bare `@GeneratedValue` makes Hibernate create sequences; `IDENTITY` maps cleanly to `bigserial` and behaves like the MySQL auto-increment we are used to.
2. **There is no `createDatabaseIfNotExist`** on a PostgreSQL JDBC URL. The database is created by the `POSTGRES_DB` environment variable in `docker-compose.yml`, or once by hand with `createdb gestion_stages`.
3. **Avoid column names that collide with keywords.** `user`, `date`, `order`, `group`, `end`. That is why `Reunion.date` is `dateReunion`, `Observation.date` is `dateCreation`, and the `User` table keeps `@Table(name = "users")`.
4. **The dialect line changes**: `org.hibernate.dialect.PostgreSQLDialect`, and the driver is `org.postgresql.Driver`.

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/gestion_stages
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.show-sql=true
spring.jpa.hibernate.ddl-auto=create
```

pgAdmin or `psql` replaces phpMyAdmin for inspecting the schema; everything else in atelier 03 applies unchanged.

## Package structure and file ownership

Every file has exactly one owner. The letter in the right column is the only person who commits to that path.

```
backend/
  src/main/java/spring/stage/
    GestionStagesApplication.java          A
    config/SecurityConfig.java             A   two SecurityFilterChain beans
    config/WebMVCConfig.java               A
    security/JwtUtil.java                  A
    security/JwtAuthFilter.java            A
    security/AuthRestController.java       A   POST /api/auth/login
    security/UtilisateurDetailsService.java A
    model/                                 A   Personne, Etudiant, Enseignant, Administrateur,
                                               Role, Entreprise, Stage, Etape, Livrable,
                                               Reunion, Observation, StatutStage, StatutEtape
    repository/                            A   one interface per entity
    service/
      IUtilisateurService  + Impl          A
      IStageService        + Impl          B
      IEtapeService        + Impl          B
      IReunionService      + Impl          B
      IObservationService  + Impl          B
      ILivrableService     + Impl          B
      IEntrepriseService   + Impl          C
      IAffectationService  + Impl          C
      IStatistiqueService  + Impl          C
    controller/
      EnseignantController.java            B
      AdminController.java                 C
      StatistiqueController.java           C
    rest/                                  D   StageRest, EtapeRest, LivrableRest,
                                               ObservationRest, GestionErreursRest
    dto/                                   D   StageDTO, EtapeDTO, LivrableDTO,
                                               ObservationDTO, Mapper
    init/DataInitializer.java              B
  src/main/resources/
    application.properties                 A
    logBack.xml                            A
    templates/layout.html                  C
    templates/fragments/                   C   pagination.html, recherche.html, messages.html
    templates/login.html                   C
    templates/erreur/                      C   403.html, 404.html, 500.html
    templates/admin/                       C
    templates/statistiques/                C
    templates/enseignant/                  B
    static/css/                            C   bootstrap.min.css, mon_style.css
  src/test/java/spring/stage/              A repositories, B+C their own services
  pom.xml                                  A
  Dockerfile                               B

frontend/                                  D   the Angular application
  src/app/core/auth.service.ts
  src/app/core/jwt.interceptor.ts
  src/app/core/auth.guard.ts
  src/app/core/api/{stage,etape,livrable,observation}.service.ts
  src/app/pages/login/
  src/app/pages/mes-stages/
  src/app/pages/mon-stage/
  src/app/pages/mes-etapes/
  src/app/pages/mes-livrables/
  src/app/pages/observations/
  src/environments/
  proxy.conf.json                              dev proxy to localhost:8080
  nginx.conf                                   prod proxy /api -> backend:8080
  Dockerfile                               D

docker-compose.yml                         B   db + backend + frontend
docs/api-contract.md                       D
README.md                                  B
```

The rules that make this work:

- **`backend/` and `frontend/` are two separate projects in one repository.** D is the only person who opens `frontend/`; nobody else runs `npm install`. That boundary alone removes most of the conflict risk, because Angular’s generated files churn constantly.
- **Each SSR student has their own `templates/` subfolder.** Two people never open the same HTML file.
- **Only A commits to `model/`, `repository/`, `security/` and `config/`.** If B, C or D needs a field, a query method or a security rule, they open a GitHub issue titled `model: add X to Y` or `security: permit Z`; A makes the change and merges. After the week-1 freeze this is the only route.
- **Only A commits to `pom.xml` and `application.properties`.** Dependency requests go the same way, batched into one PR.
- **`layout.html` belongs to C**, who also owns `login.html` since it is a Thymeleaf page — even though A owns the security chain behind it.
- **`service/` is shared but split file by file.** Nobody edits an interface they do not own, so the package has no shared file.
- **`frontend/package-lock.json` is committed and only D touches it.** If anyone else runs `npm install`, the lock file changes and the merge is ugly.

The root package is `spring.stage` and every other package sits beneath it, so `@SpringBootApplication` scanning works with no `@ComponentScan` — the trap atelier 02 ends on.

## Two interfaces, two security chains

One Spring Boot application serves a Thymeleaf back office and an Angular SPA. They authenticate differently, so `SecurityConfig` holds **two `SecurityFilterChain` beans**, ordered. This is the only genuinely new piece of architecture compared to the ateliers, and it is worth getting right on day one because everyone’s screens sit behind it.

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfig {

    // chain 1: the REST API, stateless, JWT. Matched first.
    @Bean
    @Order(1)
    public SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/auth/login").permitAll()
                .anyRequest().hasRole("ETUDIANT"))
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // chain 2: the Thymeleaf back office, session + form login
    @Bean
    @Order(2)
    public SecurityFilterChain ssrChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(a -> a
                .requestMatchers("/css/**", "/login").permitAll()
                .requestMatchers("/admin/**", "/statistiques/**").hasRole("ADMIN")
                .requestMatchers("/enseignant/**").hasRole("ENSEIGNANT")
                .anyRequest().authenticated())
            .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/accueil", true).permitAll())
            .logout(l -> l.logoutUrl("/logout").invalidateHttpSession(true).permitAll());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
```

The `securityMatcher("/api/**")` on chain 1 is what keeps the two apart: anything under `/api` never reaches the form-login chain, and anything else never sees the JWT filter. CSRF stays **on** for chain 2 — Thymeleaf injects the hidden `_csrf` field automatically, so our forms need no change.

**How the Angular app logs in**

1. `POST /api/auth/login` with `{username, password}` → `AuthRestController` authenticates and returns `{token, username, roles}`.
2. Angular stores the token and attaches it on every request through `jwt.interceptor.ts`.
3. `JwtAuthFilter` validates it on each call and populates the `SecurityContext`.
4. `auth.guard.ts` keeps unauthenticated users on the login page.

That is four small classes on the Java side and three on the Angular side. Nothing more.

**Why there is no CORS configuration**

The Angular app never calls `http://localhost:8080` directly. A proxy sits in front of it in both environments, so the browser only ever sees one origin:

| Environment | Angular served at | `/api` goes to | Configured in |
| --- | --- | --- | --- |
| Development | `localhost:4200` (`ng serve`) | `localhost:8080` | `frontend/proxy.conf.json` |
| Docker | `localhost` port 80 (nginx) | `backend:8080` | `frontend/nginx.conf` |

If we ever drop the proxy, we need `@CrossOrigin` or a `CorsConfigurationSource` bean and the session cookie question comes back. The proxy is one file and avoids all of it.

**The three containers**

```yaml
services:
  db:
    image: postgres:18
    environment:
      POSTGRES_DB: gestion_stages
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    volumes: [ pgdata:/var/lib/postgresql/data ]

  backend:
    build: ./backend
    depends_on: [ db ]
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/gestion_stages
    ports: [ "8080:8080" ]

  frontend:
    build: ./frontend
    depends_on: [ backend ]
    ports: [ "80:80" ]

volumes:
  pgdata:
```

Both Dockerfiles are multi-stage, so `docker compose up --build` works on a machine with neither Maven nor Node installed — which is how the professor will run it. `backend/Dockerfile` builds with a Maven image and runs on `eclipse-temurin:21-jre`; `frontend/Dockerfile` builds with a Node image and serves the `dist/` output from `nginx:alpine`.

The SSR back office stays reachable at `localhost:8080/admin/...` and the Angular student app at `localhost/`. Two doors, one building — which is exactly the picture report chapter 2 needs to justify.

## Student A — Domain, persistence and security

**Main responsibility.** Own the data model and the whole security stack. A writes no screens — the job is the foundation every other role compiles against, and the authentication that both interfaces depend on.

**Features implemented**

- The complete JPA model and its schema on PostgreSQL
- Login and logout for the three roles, form-based for SSR
- Token issuing and validation for the Angular app
- Role-based access on every URL and on the sensitive service methods
- `IUtilisateurService` — create, update, deactivate a person, used by C’s admin screens and by the security layer

**Components to develop**

| Type | Classes |
| --- | --- |
| Entities | `Personne` with `@Inheritance(SINGLE_TABLE)`, `Etudiant`, `Enseignant`, `Administrateur`, `Role`, `Entreprise`, `Stage`, `Etape`, `Livrable`, `Reunion`, `Observation`, enums `StatutStage` and `StatutEtape` |
| Repositories | One per entity, ten in total, including `findByEtudiantOrderByDateDebutDesc` and `findByEncadrant` |
| Security | `SecurityConfig` with both chains, `JwtUtil`, `JwtAuthFilter`, `AuthRestController`, `UtilisateurDetailsService` |
| Services | `IUtilisateurService` + `UtilisateurServiceImpl` |
| Configuration | `WebMVCConfig`, `application.properties`, `logBack.xml`, `pom.xml` |
| Tests | JUnit on the repositories and the relations — the “tests de persistance” the subject asks for |

**Deliverables**

1. End of day 2: `model/` and `repository/` merged, schema visible in pgAdmin, a one-page note listing every entity, field and relation. **This is the whole team’s gate.**
2. End of week 2: both security chains working — C can log in as an admin on `/admin`, D can obtain a token from `/api/auth/login`.
3. End of week 3: `@Secured` on the sensitive service methods, repository tests green.
4. The class diagram of the `model` layer and the security package for report chapter 3.

**Depends on**

- Nothing in week 1. A is the only one who can start on Java immediately.
- D’s reviewed API contract before freezing the field names, so the DTOs map cleanly.

**Must not modify**

- Any `templates/` folder — B’s and C’s.
- `rest/`, `dto/`, the whole `frontend/` directory — D’s.
- `service/` files owned by B or C.
- `docker-compose.yml` — B’s.

**Risk to watch.** A is the critical path twice over: once for the model in week 1, once for security in week 2. If the two security chains take longer than expected, C and D are both blocked on login. Mitigation: get chain 2 (form login) working first so C unblocks, then chain 1 (JWT) for D, rather than building both at once.

## Student B — Business layer, teacher area and deployment

**Main responsibility.** Own the business rules of the internship and its follow-up — the services both interfaces call — then build the supervising teacher’s SSR area and the deployment stack.

**Features implemented** — the *Enseignant encadrant* actor in SSR, plus the rules behind D’s Angular screens:

- Consulter les étudiants affectés, with their internship history
- Gérer les réunions de suivi (create, edit, delete, with the compte-rendu)
- Ajouter des observations et des recommandations
- Valider les étapes de progression du stage (validate or reject a submitted step)
- The progression rules themselves: a step can only be validated once submitted, a stage’s status derives from its steps, a student may have at most one stage `EN_COURS`

**Components to develop**

| Type | Classes |
| --- | --- |
| Services | `IStageService` — create a stage, assign a company, compute progression, list a student’s history, change status |
|  | `IEtapeService` — generate the default steps for a new stage, submit, validate, reject |
|  | `IReunionService` — CRUD on meetings for a stage |
|  | `IObservationService` — add and list observations by stage and by author |
|  | `ILivrableService` — add, list and delete deliverables for a stage |
| Controllers | `EnseignantController` with `@RequestMapping("/enseignant")` |
| Seed data | `init/DataInitializer`, a `CommandLineRunner` creating two teachers, five students with histories, three companies and their stages |
| Deployment | `backend/Dockerfile`, `docker-compose.yml`, `README.md`, the installation procedure for report chapter 6 |
| Templates | `enseignant/mesEtudiants.html`, `detailStage.html`, `reunions.html`, `formReunion.html`, `formObservation.html`, `etapes.html` |

B owns five of the nine services because three of them — `IStageService`, `IEtapeService`, `ILivrableService` — are also what D’s REST layer consumes. Keeping them with one owner means D has one person to talk to, not three.

**Deliverables**

1. End of day 2: all nine service **interfaces** merged, each with an `@Service` stub returning empty lists or fixed objects. This is what unblocks C and D.
2. End of week 2: real implementations of B’s five services, the seed data, and the progression rules written up in one paragraph for the report.
3. End of week 3: the six teacher screens.
4. End of week 4: `docker compose up --build` brings up PostgreSQL, the backend and the Angular container, verified on a clean machine.
5. The class diagram of the `service` layer and the deployment diagram for report chapter 3.

**Depends on**

- A’s entities and repositories — blocking from day 3. Until then B writes interfaces only, against the field names agreed at kickoff.
- A’s security chain for `@Secured` on service methods — week 2.
- C’s `layout.html` before the teacher templates — end of week 1.
- D’s `frontend/Dockerfile` and its exposed port before assembling `docker-compose.yml` — week 4.

**Must not modify**

- `model/`, `repository/`, `security/`, `config/`, `application.properties`, `pom.xml` — A’s. Request changes by issue.
- `service/` files owned by A or C.
- `templates/admin/`, `templates/statistiques/`, `layout.html`, `static/` — C’s.
- `rest/`, `dto/`, `frontend/` — D’s.

**Note on the interface-first trick.** B’s week-1 job is to write files that look like this and merge them immediately:

```java
public interface IStageService {
    List<Stage> findByEtudiant(Long idEtudiant);   // the historique
    Stage findEnCours(Long idEtudiant);
    Stage findById(Long id);
    List<Stage> findByEncadrant(Long idEnseignant);
    int calculerProgression(Long idStage);
}
```

An `@Service` stub returning `new ArrayList<>()` makes the whole project compile. C and D then write real controllers against a real type, and the implementations arrive underneath them without a single signature change.

## Student C — SSR foundation, admin area and statistics

**Main responsibility.** Own everything the SSR side shares — layout, navigation, CSS, fragments, error pages, the login page — then build the pedagogical administrator’s area and the statistics screen.

**Features implemented** — the whole *Administrateur pédagogique* actor:

- Gérer les étudiants (list with search and pagination, create, edit, delete)
- Gérer les enseignants (same)
- Gérer les entreprises d’accueil (same)
- Affecter un enseignant à un stage
- Consulter les stages et leurs statistiques

**Components to develop**

| Type | Classes and files |
| --- | --- |
| Shared SSR | `templates/layout.html` with the role-aware menu, `fragments/pagination.html`, `fragments/recherche.html`, `fragments/messages.html`, `templates/login.html` |
| Styling | `static/css/bootstrap.min.css`, `static/css/mon_style.css` |
| Error pages | `templates/erreur/403.html`, `404.html`, `500.html` |
| Services | `IEntrepriseService` — CRUD on companies |
|  | `IAffectationService` — assign a supervisor to a stage, list unassigned stages |
|  | `IStatistiqueService` — counts by status, by company, by supervisor, average progression |
| Controllers | `AdminController` with `@RequestMapping("/admin")`, `StatistiqueController` with `@RequestMapping("/statistiques")` |
| Templates | `admin/etudiants.html`, `formEtudiant.html`, `enseignants.html`, `formEnseignant.html`, `entreprises.html`, `formEntreprise.html`, `affectation.html`, `statistiques/tableauDeBord.html` |

**Deliverables**

1. End of day 2: `layout.html`, the CSS files, the three error pages and `login.html`, merged, with one dummy page proving `layout:decorate` works. **This is the second thing the team waits on, so it comes before anything else C does.**
2. End of week 1: the pagination and search fragments, with a short usage note — B reuses them rather than copying the pattern.
3. End of week 2: `AdminController` with the student list screen working against real data.
4. End of week 3: the remaining admin screens and the statistics screen.
5. End of week 4: a navigation pass across every SSR screen — every menu entry reaches a real page, every form returns somewhere sensible, no dead link, the three error pages render.
6. The package diagram and the **SSR sequence diagram** for report chapter 3 — now mandatory. Suggested scenario: *l’administrateur affecte un encadrant à un stage*, from browser through `AdminController`, `IAffectationService`, `StageRepository` and back to the Thymeleaf view.

**Depends on**

- Nothing for the layout work — C can start the same hour as A.
- A’s entities from day 3 for the services; A’s form-login chain from week 2 before `login.html` actually authenticates.
- A’s `IUtilisateurService` for the student and teacher CRUD screens — C’s admin screens call it rather than reimplementing person management.
- The role names fixed at kickoff: `ROLE_ADMIN`, `ROLE_ENSEIGNANT`, `ROLE_ETUDIANT`.

**Must not modify**

- `model/`, `repository/`, `security/`, `config/`, `pom.xml`, `application.properties` — A’s.
- `templates/enseignant/` — B’s. `docker-compose.yml` — B’s.
- `rest/`, `dto/`, `frontend/` — D’s.
- `service/` files owned by A or B.

**One coordination rule.** C owns `layout.html`, which B also needs menu entries in. Rather than two people editing one file, B sends C the path and the label in the group chat; C adds them in a single commit at the end of week 1 and again at the end of week 3. The menu is written once with a `th:if` on the role, so each actor sees only their own entries — and the Angular app has its own navigation, so the student role never appears in this menu at all.

## Student D — REST API, DTOs and the Angular application

**Main responsibility.** Own the entire CSR half of the project: the REST contract, the DTOs that cross it, the error responses, and the Angular application that is the intern’s only interface. This is the subject’s role 2, and with Angular in its own container it is a full vertical slice rather than a thin layer.

**Features implemented** — the whole *Étudiant stagiaire* actor, rendered client-side:

- Se connecter (JWT login)
- Consulter l’historique de ses stages, puis le détail d’un stage
- Déclarer l’avancement de ses travaux — submit an étape for validation
- Déposer les informations ou liens vers ses livrables — add, edit, delete a link
- Consulter les observations de son encadrant

**Components to develop**

| Type | Classes and files |
| --- | --- |
| DTOs | `StageDTO`, `EtapeDTO`, `LivrableDTO`, `ObservationDTO`, plus a `Mapper` class with static `toDTO` / `toEntity` methods |
| REST controllers | `StageRestController` (`/api/stages`), `EtapeRestController` (`/api/etapes`), `LivrableRestController` (`/api/livrables`), `ObservationRestController` (`/api/observations`) |
| Error handling | `GestionErreursRest`, one `@RestControllerAdvice` returning `{"message": ..., "statut": ...}` for validation failures and not-found |
| Angular core | `auth.service.ts`, `jwt.interceptor.ts`, `auth.guard.ts`, four API services |
| Angular pages | `login`, `mes-stages`, `mon-stage`, `mes-etapes`, `mes-livrables`, `observations` |
| Angular config | `proxy.conf.json`, `nginx.conf`, `frontend/Dockerfile` |
| Documentation | `docs/api-contract.md`, an ARC or Postman collection committed to the repo |

**Endpoint contract** — agreed at kickoff and published in `docs/api-contract.md` before any code. Every endpoint below is scoped to the logged-in student, resolved from the JWT, never from a path parameter:

| Method | Path | Body | Returns |
| --- | --- | --- | --- |
| POST | `/api/auth/login` | `{username, password}` | `{token, username, roles}` |
| GET | `/api/stages` | — | `StageDTO[]` — the student’s history, newest first |
| GET | `/api/stages/{id}` | — | `StageDTO` |
| GET | `/api/stages/{id}/etapes` | — | `EtapeDTO[]` |
| PUT | `/api/etapes/{id}/soumettre` | — | `EtapeDTO` |
| GET | `/api/stages/{id}/livrables` | — | `LivrableDTO[]` |
| POST | `/api/livrables` | `LivrableDTO` | `LivrableDTO`, 201 |
| PUT | `/api/livrables/{id}` | `LivrableDTO` | `LivrableDTO` |
| DELETE | `/api/livrables/{id}` | — | 204 |
| GET | `/api/stages/{id}/observations` | — | `ObservationDTO[]` |

Validating or rejecting an étape is **not** in the API — it is a teacher action and lives in B’s SSR screens. That is the actor split working as intended: no endpoint exists for a feature the CSR does not own.

**Deliverables**

1. End of day 2: `docs/api-contract.md` with every endpoint and its request and response shape, plus a `mock.json` of sample responses. Reviewed by A and B so the field names match the model before it freezes.
2. End of week 1: `ng new` done, routing in place, all six pages laid out against `mock.json`. No back end involved, no Java compiled.
3. End of week 2: DTOs and the mapper merged; the login page working against A’s real `/api/auth/login`.
4. End of week 3: the four REST controllers wired to B’s services; the Angular app switched from the mock to the real API by changing one constant.
5. End of week 4: error responses, the ARC collection, `frontend/Dockerfile` and `nginx.conf` handed to B for the compose file.
6. The **CSR sequence diagram** for report chapter 3 — now mandatory. Suggested scenario: *l’étudiant soumet une étape depuis Angular*, showing the JWT on the request, `JwtAuthFilter`, `EtapeRestController`, `IEtapeService` and the JSON response.

**Depends on**

- The field names agreed at kickoff — that is all D needs for week 1.
- B’s service interfaces from day 2 to compile the REST controllers.
- A’s JWT chain from week 2 for a real login.
- B’s and C’s implementations from week 3 for real data.

**Must not modify**

- `model/`, `repository/`, `security/`, `config/`, `pom.xml`, `application.properties` — A’s. The security rules for `/api/**` are requested from A, not written by D.
- Any `service/` file — D consumes services, never changes them. A missing method is an issue against its owner.
- Any `templates/` file or `static/css/` — the SSR side is not D’s.
- `docker-compose.yml` — B assembles it; D supplies only `frontend/Dockerfile` and the port.

**Why the mock comes first.** D is the only student whose work can be fully specified before any Java exists. Writing the contract and the mock on day one turns D from the most dependent role into the least dependent one, gives A and B a concrete review of the field names before the model freezes, and means the Angular app is demonstrable in week 1 — useful insurance, because Angular is the part of this project the team has least practice with.

## The four roles side by side

|  | **A** Domain & security | **B** Business & deployment | **C** SSR foundation & admin | **D** REST & Angular |
| --- | --- | --- | --- | --- |
| Interface | Neither — foundation for both | SSR (Thymeleaf) | SSR (Thymeleaf) | CSR (Angular) |
| Actor covered | — | Enseignant encadrant | Administrateur pédagogique | Étudiant stagiaire |
| Java classes | \~21 model + repository, 5 security, 2 service, 4 config | 10 service files, 1 controller, 1 initializer | 6 service files, 2 controllers | 4 DTOs + mapper, 4 REST controllers, 1 advice |
| Templates | 0 | 6 | 12 + layout + 3 fragments | 0 |
| Other files | — | Dockerfile, docker-compose, README | 2 CSS | \~15 Angular files, nginx.conf, Dockerfile |
| Hardest part | Two security chains that do not interfere | The progression rules and the three-container network | One layout serving two different back-office menus | Learning Angular while the contract is still moving |
| Blocks others? | Yes, days 1–2 (model) and week 2 (login) | Yes, from day 2 — via interfaces only | Yes, days 1–2 — the layout | No |
| Blocked by | Nobody | A (day 3), D (week 4, for the frontend image) | A (day 3) | B (day 2), A (week 2, for JWT) |
| Report chapter | Ch. 3 class diagram of `model` + security | Ch. 4 persistence, ch. 6 Docker, ch. 3 deployment diagram | Ch. 1 cahier des charges, ch. 3 package diagram + **SSR sequence diagram** | Ch. 4 REST endpoints, ch. 3 **CSR sequence diagram** |

The volumes are deliberately uneven in *kind* rather than in *amount*: A has the most Java and no HTML, B has the most business logic, C has the most templates, D has the only TypeScript. Nobody can finish without the other three.

**One imbalance worth naming.** D is carrying a technology the team has not been taught — Angular appears nowhere in the six ateliers. If D falls behind in week 3, the fallback that costs least is to cut the Angular app to three pages (login, mes-stages, mon-stage with its étapes inline) rather than to move work to someone else, because nobody else will have an Angular environment set up. Agree that fallback now, not in week 3.

## Who starts, and in what order

**Student A starts first.** Not because the role is more important, but because it is the only one whose output every other role compiles against. Until `Stage`, `Etudiant` and `StageRepository` exist, B’s services have no return types, C’s controllers have nothing to put in the `Model`, and D has no entities to map into DTOs.

The point of the plan below is that A being first does **not** mean the other three wait.

*Diagram: Only A blocks the others: the model must be frozen in week 1 (roadmap · 4 lanes, 4 weeks, 2 gates)*

+ Four weeks, four students, two hand-off gates
+ S1 · Fondations · S2 · Métier · S3 · Écrans · S4 · Intégration
+ modèle figé · services disponibles
+ A — Données
+ sécurité, schéma
+ B — Métier
+ services, Docker
+ C — SSR
+ layout, admin
+ D — REST
+ DTO, Angular
+ Entités · Repositories (S1 · Fondations) (A — Données)
+ 2 chaînes + JWT · login, rôles (S2 · Métier) (A — Données)
+ Écrans admin · CRUD, affectation (S3 · Écrans) (A — Données)
+ Appui intégration (S4 · Intégration) (A — Données)
+ Interfaces service · (signatures) (S1 · Fondations) (B — Métier)
+ Services + règles · jeu de données (S2 · Métier) (B — Métier)
+ Écrans enseignant · réunions, étapes (S3 · Écrans) (B — Métier)
+ 3 conteneurs (S4 · Intégration) (B — Métier)
+ layout.html · CSS, fragments (S1 · Fondations) (C — SSR)
+ AdminController · écran étudiants (S2 · Métier) (C — SSR)
+ Écrans admin · statistiques (S3 · Écrans) (C — SSR)
+ Pages d'erreur · parcours complet (S4 · Intégration) (C — SSR)
+ Contrat d'API · ng new + mock (S1 · Fondations) (D — REST)
+ DTO + mapping (S2 · Métier) (D — REST)
+ Contrôleurs REST · Angular sur l'API (S3 · Écrans) (D — REST)
+ Erreurs REST · collection ARC (S4 · Intégration) (D — REST)
+ Entités → 2 chaînes + JWT
+ 2 chaînes + JWT → Écrans admin · CRUD, affectation
+ Écrans admin · CRUD, affectation → Appui intégration
+ Interfaces service → Services + règles
+ Services + règles → Écrans enseignant
+ Écrans enseignant → 3 conteneurs
+ layout.html → AdminController
+ AdminController → Écrans admin · statistiques
+ Écrans admin · statistiques → Pages d'erreur
+ Contrat d'API → DTO + mapping
+ DTO + mapping → Contrôleurs REST
+ Contrôleurs REST → Erreurs REST

The two dashed gates are the only real synchronisation points. Everything between them runs in parallel.

**Step by step**

1. **Day 1 — kickoff, all four together, two hours.** Fix the entity list field by field, the relations and their owning sides, the role names, the REST contract, the package names and the Git rules. Nobody writes code until this is written down. The professor’s answers are already in, so there is nothing left to wait on.
2. **Days 1–2 — four parallel starts, no dependencies.**
   - A: `model/` and `repository/`, `application.properties` pointed at PostgreSQL, first run with `ddl-auto=create`.
   - B: the nine service interfaces, each with an `@Service` stub returning fixed data.
   - C: `layout.html`, the CSS files, the fragments, `login.html`, the error pages, one dummy decorated page.
   - D: `docs/api-contract.md`, `mock.json`, and `ng new` with routing in place.
3. **End of day 2 — Gate 1: the model is frozen.** A, B and C merge into `develop` the same afternoon. From here, `model/` changes only by issue to A. D reviews the field names against the contract before the merge.
4. **Week 2 — security and the first real screens.** A builds both security chains, form login first so C unblocks, then JWT so D unblocks. B replaces the stubs with real implementations. C builds `AdminController` and the student list screen. D builds the DTOs and the mapper, and runs the Angular app against `mock.json`.
5. **End of week 2 — Gate 2: the services work and both logins work.** Integration afternoon. The application starts, an admin and a teacher can log in on `:8080`, and `POST /api/auth/login` returns a usable token.
6. **Week 3 — screens, in parallel, almost no contact.** C: the remaining admin screens and the statistics screen. B: the six teacher screens. D: the four REST controllers, then flip the Angular app from `mock.json` to the real API. A: `@Secured` on the sensitive methods and the repository tests. This is the week with the least coordination and the most output.
7. **End of week 3 — integration afternoon.** Everything on `develop`. Switch `ddl-auto` to `update`. C does the navigation pass.
8. **Week 4 — containers and delivery.** D hands B `frontend/Dockerfile` and the port; B assembles the three-service compose file and verifies `docker compose up --build` on a clean machine. A and C fix what the navigation pass found. Everyone drafts their report chapters and their sequence diagram. Record the video after the final merge, not before.

**One scheduling warning.** Week 4 is the first time the three containers run together, and container networking is where projects lose a day. B should write `docker-compose.yml` with just `db` and `backend` in **week 2**, as soon as the backend starts, and add the `frontend` service in week 4. A compose file that has worked for two weeks is a much smaller problem than one written on the last Tuesday.

**What each student builds while waiting**

| Student | Waiting on | Works on instead |
| --- | --- | --- |
| A | Nothing | — |
| B | A’s entities (2 days) | The nine service interfaces, written from the agreed field list, and the `db` + `backend` compose file, which needs no Java at all |
| C | A’s entities (2 days), A’s form login (week 2) | The entire SSR foundation: layout, CSS, fragments, login page, error pages — pure HTML, zero dependencies |
| D | B’s interfaces (2 days), A’s JWT chain (week 2), implementations (week 3) | The API contract, then the whole Angular app against `mock.json`. The front end is fully demonstrable before a single REST controller exists |

**Milestones**

| When | Milestone | Done means |
| --- | --- | --- |
| End of day 2 | M1 — Foundations | PostgreSQL schema created, layout renders, nine service interfaces compile, API contract reviewed, Angular skeleton routes |
| End of week 2 | M2 — Walking skeleton | Admin and teacher log in on `:8080`; `POST /api/auth/login` returns a token; one real screen per SSR actor reads real data |
| End of week 3 | M3 — Feature complete | Every SSR screen works, the Angular app runs against the real API, `ddl-auto` on `update` |
| End of week 4 | M4 — Deliverable | `docker compose up --build` brings up all three containers on a clean machine, report assembled, both sequence diagrams drawn, video recorded |

## Team working agreement

**Git workflow**

```
main        protected; receives develop only at the end of each milestone
develop     integration branch; everyone branches from it and merges back
feature/a-entites,  feature/b-services,  feature/c-layout,  feature/d-contrat-api
```

Rules, in order of how much pain they save:

1. **One file, one owner.** The ownership map above is the contract. Touching someone else’s file means opening an issue, not a commit.
2. **Merge `develop` into your branch before opening a PR.** Never the other way round. If there is a conflict, it is yours to resolve on your branch.
3. **Small PRs, often.** One screen or one service per PR. A four-day branch is a guaranteed conflict.
4. **One reviewer, chosen by what the PR touches.** A PR adding a controller is reviewed by whoever owns the service it calls.
5. **`develop` always compiles.** If your PR breaks the build, you fix it before anything else.
6. **Commit messages in the form `type: what`** — `feat: ecran liste des entreprises`, `fix: cascade sur Categorie`, `docs: contrat api v2`.
7. **Never commit `target/`, `.idea/`, `.settings/`, `.classpath`, `.project`.** A `.gitignore` goes in the very first commit, before any code.

**Naming conventions** — fixed at kickoff, never debated again

| Thing | Convention | Example |
| --- | --- | --- |
| Entity | Singular, French, no prefix | `Stage`, `Etape`, `Livrable` |
| Repository | `<Entity>Repository` | `StageRepository` |
| Service interface | `I<Domain>Service` | `IStageService` |
| Service impl | `<Domain>ServiceImpl` | `StageServiceImpl` |
| MVC controller | `<Actor>Controller` | `EnseignantController` |
| REST controller | `<Entity>RestController` | `StageRestController` |
| DTO | `<Entity>DTO` | `StageDTO` |
| SSR path | `/<actor>/<action>` | `/enseignant/reunions` |
| REST path | `/api/<plural>` | `/api/stages` |
| Template | `<folder>/<action>.html`, camelCase | `enseignant/formReunion.html` |
| Model attribute | lowercase, matches what the view reads | `pageStages`, `motCle`, `pageCourante` |
| Angular component | kebab-case folder, one page per folder | `pages/mes-livrables/` |
| Angular service | `<entity>.service.ts`, class `<Entity>Service` | `stage.service.ts` |
| TypeScript model | `<Entity>` interface mirroring the DTO exactly | `export interface Stage { ... }` |
| Enum values | UPPER\_SNAKE, French | `EN_COURS`, `SOUMISE`, `VALIDEE` |

The TypeScript interfaces must mirror the Java DTOs field for field. D owns both sides of that pair, which is why the DTOs and the Angular app have the same owner.

**Definition of Done** — the same five items for everyone

- [ ] The code compiles and `develop` still starts after the merge
- [ ] Every form field has a constraint and a `th:errors` span (SSR) or a validation response (REST)
- [ ] Every `@RequestParam` has a `defaultValue`
- [ ] The feature was clicked through end to end in the browser, logged in as the right role
- [ ] The matching paragraph of the report is drafted, even roughly

**How we avoid merge conflicts in practice**

The files everyone genuinely wants to edit are `pom.xml`, `application.properties`, `layout.html` and `docker-compose.yml`. All four have a single owner and a request channel. Beyond that:

- **`backend/` and `frontend/` never collide** because only D opens `frontend/`. Angular’s build artefacts (`node_modules/`, `dist/`, `.angular/`) go in `.gitignore` in the very first commit — if `node_modules` is ever committed, the repository is effectively unusable for the other three.
- **Templates never collide** because each SSR student has a private folder. The only shared HTML is `layout.html` and the fragments, both C’s.
- **Entities never collide** because only A writes them. This is the rule people break first and regret most: when B needs `Stage.dateSoutenance`, the temptation is to add it in two lines. Don’t — A adds it, everyone pulls.
- **Services never collide** because the package is split file by file, and no two students own the same interface.
- **The `@Autowired` field is the only coupling point.** A controller written against `IStageService` does not change when `StageServiceImpl` is rewritten underneath it.
- **The DTO is the second coupling point.** Once `docs/api-contract.md` is agreed, changing a DTO field is a breaking change for the Angular app: D announces it, nobody else edits it.
- **Integration is scheduled, not opportunistic.** We merge everything into `develop` on a fixed afternoon at the end of weeks 2, 3 and 4, together, in one session. Conflicts found there are resolved by the two owners sitting side by side rather than over three days of pull requests.

## Decisions log: what the professor answered

The twelve ambiguities are closed. Keep this table — report chapter 2 has to justify the architecture, and “the professor ruled X” is the strongest justification available.

| # | Question asked | Answer | What it changed in this plan |
| --- | --- | --- | --- |
| 1 | Can we split the three roles into four? | Yes, as proposed | Role 3 split into A (persistence + security) and B (services + deployment) |
| 2 | Must SSR and CSR cover the same features? | **No — different actors, working simultaneously** | SSR = Administrateur + Enseignant; CSR = Étudiant. The student’s Thymeleaf screens were removed entirely |
| 3 | Is the CSR a separate application? | **Angular** | A `frontend/` project, its own container, its own Dockerfile |
| 4 | Is authentication expected? | **Yes** | Two `SecurityFilterChain` beans: form login for SSR, JWT for `/api/**` |
| 5 | Scope of the étapes workflow? | Yes to the proposed default | Fixed list generated with the stage; student submits, teacher validates or rejects |
| 6 | File upload or link? | **Link only** | `Livrable` is title + description + URL. No storage, no volume, no upload endpoint |
| 7 | Which statistics? | Default accepted | Counts by status, company and supervisor, plus average progression |
| 8 | Are the sequence diagrams graded? | **Mandatory** | C owns the SSR one, D owns the CSR one. Both now appear in their deliverables |
| 9 | Docker scope? | **A separate container for the CSR too** | Three services: `db`, `backend`, `frontend` |
| 10 | Are automated tests mandatory? | Default accepted | JUnit on repositories (A) and on the main service rules (B, C) |
| 11 | One stage per student? | **Several — historique** | `Etudiant` `@OneToMany` to `Stage`; the Angular app gains a stage-list page before the detail page |
| 12 | Report length for four? | Default accepted | 15–20 pages plus appendices |

Two decisions were ours rather than the professor’s and should be stated as such in the report: **PostgreSQL 18** and **Java 21**.

**What is still open.** Nothing blocking. Two small things to settle inside the team rather than with the professor:

- Whether the administrator can see every student’s history or only current internships. Default: everything — it is one extra column in the list.
- Whether a teacher can edit an observation after writing it. Default: yes, until the stage is closed.

Both are C’s and B’s calls respectively, and neither changes the model.

## Before the first commit

Close every one of these in the kickoff meeting. The professor’s answers removed the scope questions, so what is left is internal and all of it is quick — but each one left open becomes a merge conflict later.

- [ ] The entity list, field by field, written down and agreed by all four
- [ ] The relation on each pair: which side owns the foreign key, which carries `mappedBy`, which cascades
- [ ] `@GeneratedValue(strategy = GenerationType.IDENTITY)` confirmed on every entity, and no column named `user`, `date`, `order`, `group` or `end`
- [ ] The inheritance strategy for `Personne` and the discriminator column name
- [ ] The role names, spelled exactly: `ROLE_ADMIN`, `ROLE_ENSEIGNANT`, `ROLE_ETUDIANT`
- [ ] The list of default étapes generated for a new stage
- [ ] The values of `StatutStage` and `StatutEtape`
- [ ] The root package name, the groupId and the artifactId
- [ ] The REST contract reviewed line by line by all four, with the TypeScript interfaces matching the DTOs
- [ ] The SSR path prefix for each actor, and the ports: `8080` backend, `4200` Angular dev, `80` Angular in Docker
- [ ] Who owns `pom.xml`, `application.properties`, `layout.html`, `docker-compose.yml` (A, A, C, B)
- [ ] The branch names and the PR review pairing
- [ ] `.gitignore` committed with `target/`, `.idea/`, `.settings/`, `.classpath`, `.project`, `node_modules/`, `dist/`, `.angular/`
- [ ] The Angular fallback scope, agreed now: three pages if week 3 runs short
- [ ] The three fixed integration afternoons, in the calendar

**Report and video split**

The report is one document, so split it by chapter and assemble in week 4 rather than writing together:

| Chapter | Owner | Draws on |
| --- | --- | --- |
| 1. Introduction et cahier des charges | C | The subject’s actors and features |
| 2. Architecture logicielle | A | The package structure, the layering, and the two-interface / two-chain decision |
| 3. Conception UML | All four, one diagram each | A: class diagram of `model` + security. B: class diagram of `service` + the deployment diagram. C: package diagram + **SSR sequence diagram**. D: **CSR sequence diagram**. One person assembles |
| 4. Réalisation technique | D for the REST endpoints and the Angular stack, B for persistence and the business rules | The API contract and the service implementations |
| 5. Collaboration et intégration | B | This document’s Git section plus the real PR history |
| 6. Tests et déploiement | B for Docker, A for the persistence tests, each student for their own | The compose file and the JUnit results |

Both sequence diagrams are mandatory, so they are named deliverables rather than a nice-to-have: C draws *l’administrateur affecte un encadrant à un stage* for the SSR path, D draws *l’étudiant soumet une étape depuis Angular* for the CSR path, including the JWT on the request. Between them they show both chains of the security config, which is the most interesting thing in our architecture.

For the video, each student presents their own area in the running application, in the order A → B → C → D, with one person doing the thirty-second introduction and the architecture overview. Record it after the week-4 integration, not before.
