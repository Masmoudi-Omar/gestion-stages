# Student A — working brief

Self-contained handover. A session with no prior context can execute from this file alone.

---

## 0. Read these first

Two reference documents live beside this file and are the **source of truth**:

| File | What it is |
| --- | --- |
| `docs/Spring Boot — Course Best Practices Reference.md` | Conventions extracted from the 6 ateliers (prof. Mohamed ZAYANI). Entity style, repository style, controller style, validation, security. **Follow these over generic industry advice.** |
| `docs/Gestion des stages — 4-person team plan.md` | The team plan: data model, package layout, file ownership, roadmap, the professor's rulings on 12 open questions. |

Rule of engagement: the course is the reference; where the course is silent, use best practice;
never introduce a pattern neither the course nor the subject asks for.

---

## 1. Project facts

- **Subject**: Gestion des stages et du suivi des étudiants (mini-projet, Architectures logicielles évoluées — Spring).
- **Team of 4.** I am **student A**.
- **Repo root**: `gestion-stages/` containing `backend/`, `frontend/`, `docs/`.
- **Backend**: Spring Boot **4.2.1**, Java **21**, Maven, root package `spring.stage`.
- **Database**: **PostgreSQL 18**, schema `gestion_stages`, user/password `postgres`/`postgres`.
- **Frontend**: Angular, owned by student D, lives in `frontend/`. **Never touch it.**
- **Git**: `main` + `develop` pushed to origin. Work on `feature/a-<topic>`, PR into `develop`.

### Who does what (do not cross these lines)

| Owner | Owns |
| --- | --- |
| **A (me)** | `model/`, `repository/`, `security/`, `config/`, `service/IUtilisateurService*`, `pom.xml`, `application.properties`, `logback-spring.xml`, repository tests |
| B | `service/` for Stage, Etape, Reunion, Observation, Livrable; `controller/EnseignantController`; `templates/enseignant/`; `init/DataInitializer`; `Dockerfile`; `docker-compose.yml` |
| C | `templates/layout.html`, `fragments/`, `login.html`, `erreur/`, `admin/`, `statistiques/`; `static/css/`; `controller/AdminController`, `StatistiqueController`; `service/IEntrepriseService*`, `IAffectationService*`, `IStatistiqueService*` |
| D | `rest/`, `dto/`, the whole `frontend/` |

If A needs something in another student's file, open a GitHub issue — do not edit it.

---

## 2. CRITICAL — Spring Boot 4 / Spring Security 7

**The six ateliers target Spring Boot 3.5.5. This project is on 4.2.1.** Much of the course's
code does not compile here. A cold session will default to the atelier patterns and be wrong.

| Atelier / Boot 3 code | Status on this project |
| --- | --- |
| `spring-boot-starter-web` | Renamed → `spring-boot-starter-webmvc` |
| `spring-boot-starter-test` | Split into per-technology `-test` starters |
| `.and()` chaining in security config | **Removed.** Lambda DSL is mandatory |
| `.authorizeRequests()` | **Removed** → `.authorizeHttpRequests()` |
| `.antMatchers()` | **Removed** → `.requestMatchers()` |
| `AntPathRequestMatcher`, `MvcRequestMatcher` | **Removed** → `PathPatternRequestMatcher` |
| `@EnableGlobalMethodSecurity(securedEnabled = true)` | **Removed** → `@EnableMethodSecurity(securedEnabled = true)` |
| `auth.inMemoryAuthentication()...` (atelier 06 B) | Gone — `AuthenticationManagerBuilder` is no longer wired this way. Use a `UserDetailsService` bean |
| `auth.jdbcAuthentication()` (atelier 06 C) | Same — use a custom `UserDetailsService` reading our `Personne` entity |
| `NoOpPasswordEncoder` | Replaced by `BCryptPasswordEncoder` (team decision) |

### PostgreSQL differences from the ateliers' MySQL

1. Use `@GeneratedValue(strategy = GenerationType.IDENTITY)`, **not** the bare `@GeneratedValue`
   the course uses. Bare `@GeneratedValue` makes Hibernate create sequences on Postgres.
2. There is **no** `createDatabaseIfNotExist` on a Postgres JDBC URL. The DB is created once by hand
   (`createdb -U postgres gestion_stages`) or by `POSTGRES_DB` in docker-compose.
3. Avoid keyword column names: `user`, `date`, `order`, `group`, `end`.
   Hence `Reunion.dateReunion`, `Observation.dateCreation`, and `@Table(name = "users")`.
4. Dialect: `org.hibernate.dialect.PostgreSQLDialect`. Driver: `org.postgresql.Driver`.

---

## 3. Current state

### Phase 0 — DONE

| File | State |
| --- | --- |
| `backend/pom.xml` | Cleaned. Boot 4.2.1, Java 21, jjwt 0.12.6, webmvc/thymeleaf/jpa/security/validation + per-module test starters |
| `backend/src/main/resources/application.properties` | Complete. `ddl-auto=create`, `open-in-view=true` (deliberate: keeps lazy collections usable in Thymeleaf) |
| `backend/src/main/resources/logback-spring.xml` | `spring.stage` DEBUG, rest WARN, generated SQL visible |
| `backend/src/main/java/spring/stage/config/SecurityConfig.java` | **Temporary permissive chain** + `BCryptPasswordEncoder`. Replaced in phases 4–5 |
| `.gitignore` (root) | node_modules, dist, .angular, target, IDE |
| `docs/` | The two reference docs moved here out of `backend/` |

Nothing else exists yet. No entities, no repositories.

### Watch item

`thymeleaf-extras-springsecurity6` is a Security **6** artifact on a Security **7** project.
If the build fails on it, remove it — C uses a plain `th:if` on the role in `layout.html`, so
nothing depends on it.

---

## 4. The 8 phases

Each phase ends in something committable. Phases 1–2 are the team gate — B, C and D are
blocked until they land.

### Phase 1 — The model
**Goal**: `spring.stage.model`, 11 entities + 2 enums.

Entities and their key fields:

| Entity | Fields | Relations |
| --- | --- | --- |
| `Personne` | `id`, `nom`, `prenom`, `email`, `username`, `password`, `actived` | `@ManyToMany` → `Role`; `@Inheritance(SINGLE_TABLE)` + `@DiscriminatorColumn` |
| `Etudiant extends Personne` | `matricule`, `filiere` | `@OneToMany(mappedBy="etudiant")` → `Stage` (the historique) |
| `Enseignant extends Personne` | `departement` | `@OneToMany(mappedBy="encadrant")` → `Stage` |
| `Administrateur extends Personne` | — | — |
| `Role` | `role` (id), `description` | `@ManyToMany(mappedBy="roles")` |
| `Entreprise` | `raisonSociale`, `adresse`, `ville`, `secteur`, `contact` | `@OneToMany(mappedBy="entreprise")` → `Stage` |
| `Stage` | `sujet`, `dateDebut`, `dateFin`, `statut`, `anneeUniversitaire` | `@ManyToOne` ×3 (Etudiant, Enseignant encadrant, Entreprise) — **owns all FKs**; `@OneToMany` ×4 |
| `Etape` | `libelle`, `ordre`, `dateEcheance`, `statut`, `dateValidation` | `@ManyToOne Stage` |
| `Livrable` | `titre`, `description`, `lien`, `dateDepot` | `@ManyToOne Stage` |
| `Reunion` | `dateReunion`, `modalite`, `compteRendu` | `@ManyToOne Stage` |
| `Observation` | `contenu`, `type`, `dateCreation` | `@ManyToOne Stage`, `@ManyToOne Enseignant auteur` |

Rules:
- `implements Serializable`, no-arg constructor + the parameterised ones actually used,
  getters/setters, `@Override toString()` — per the course reference.
- `@Column(length = 50)` wherever 255 is too wide.
- `@Temporal(TemporalType.DATE)` + `@DateTimeFormat(pattern = "yyyy-MM-dd")` on every date.
- `Stage` cascades `ALL` to Etape / Livrable / Reunion / Observation.
  `Entreprise`, `Enseignant`, `Etudiant` cascade **nothing**.
- `@JsonIgnore` on **every inverse collection getter** — `Stage.getEtapes()`,
  `Entreprise.getStages()`, `Etudiant.getStages()`… Without it D's REST layer recurses forever.
- Validation constraints go on the entity: `@NotNull`, `@Size`, `@DecimalMin`.

**Acceptance**: `mvn compile` green.

### Phase 2 — Repositories + GATE 1
**Goal**: `spring.stage.repository`, one interface per entity extending `JpaRepository<E, ID>`.
No implementation classes.

Query methods needed by other students:
```java
List<Stage> findByEtudiantOrderByDateDebutDesc(Etudiant etudiant);
Stage        findByEtudiantAndStatut(Etudiant etudiant, StatutStage statut);
List<Stage>  findByEncadrant(Enseignant encadrant);
Optional<Personne> findByUsername(String username);   // needed by security
```

**Acceptance**: app starts, all tables visible in pgAdmin, FKs correct.
Then write a one-page note listing every entity, field and relation, and tell the team the
model is frozen. **This is the gate — B, C and D start here.**

### Phase 3 — `IUtilisateurService`
`spring.stage.service.IUtilisateurService` + `UtilisateurServiceImpl` (`@Service`).
Create / update / deactivate a Personne; find by role. Used by C's admin screens and by security.
Interface + impl, atelier-02 pattern.

### Phase 4 — SSR security chain (unblocks C)
Replace the permissive config with chain 2: form login + session for `/admin/**`,
`/enseignant/**`, `/statistiques/**`. CSRF **on**. `@Order(2)`.
Needs a `UtilisateurDetailsService implements UserDetailsService` reading `Personne` via
`findByUsername`. Login page is `/login`, owned by C — A only supplies the contract:
POST to `/login`, fields named `username` and `password`.

**Acceptance**: logging in as an admin reaches `/admin`, as a teacher reaches `/enseignant`,
wrong role gets 403.

### Phase 5 — JWT API chain (unblocks D)
Chain 1, `@Order(1)`, `securityMatcher("/api/**")`, stateless, CSRF off.
Classes: `security/JwtUtil`, `security/JwtAuthFilter`, `security/AuthRestController`.
`POST /api/auth/login` → `{token, username, roles}`. Everything else under `/api` requires
`ROLE_ETUDIANT`.

**Acceptance**: a token from `/api/auth/login` authorises `GET /api/stages`; no token gives 401.

### Phase 6 — `@Secured` + hardening
`@EnableMethodSecurity(securedEnabled = true)` and `@Secured` on the sensitive service methods.
Wire the 403/404/500 pages C provides.

### Phase 7 — Repository tests
JUnit in `src/test/java/spring/stage/repository/`. Cover: save + find on each entity, the
cascade behaviour, the three `Stage` query methods. This is the subject's "tests de persistance".

### Phase 8 — Diagrams and report
Class diagram of `model`, class diagram of the security package, and report chapter 2
(architecture logicielle, justification des choix — including why Boot 4 and why two chains).

---

## 5. Conventions (from the course reference)

| Thing | Convention |
| --- | --- |
| Entity | Singular, French, no prefix — `Stage`, `Etape` |
| Repository | `<Entity>Repository` |
| Service | interface `I<Domain>Service` + `<Domain>ServiceImpl` annotated `@Service` |
| Injection | **Field injection** with `@Autowired` on a private field — the professor's style throughout |
| Enum values | UPPER_SNAKE, French — `EN_COURS`, `SOUMISE`, `VALIDEE` |
| Packages | everything under `spring.stage` so `@SpringBootApplication` scanning works with no `@ComponentScan` |

Do **not** introduce: DTOs outside `rest/` (D's), Lombok, MapStruct, Flyway, `@ControllerAdvice`
hierarchies, an interface per repository, profiles.

---

## 6. Open decisions

- [ ] `StatutStage` values — proposed: `EN_ATTENTE`, `EN_COURS`, `TERMINE`, `ANNULE`
- [ ] `StatutEtape` values — proposed: `EN_ATTENTE`, `SOUMISE`, `VALIDEE`, `REJETEE`
- [ ] The default list of `Etape` generated with a new stage (B needs it, A models it)
- [ ] `Observation.type` — enum or free String?

Settle these before Phase 1 ends; B's progression rules and D's DTOs both key off them.

---

## 7. Commands

```bash
# once
createdb -U postgres gestion_stages

# build / run (Windows)
cd backend
.\mvnw.cmd clean compile
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test

# git
git checkout -b feature/a-<topic>
git push -u origin feature/a-<topic>
```

---

## 8. Opening prompt for a fresh session

> I am student A on a 4-person Spring Boot university mini-project.
> Read `docs/BRIEF-ETUDIANT-A.md` first, then the two reference documents it points to.
> Phase 0 is done. Start Phase 1 (the model). Follow the course reference over generic
> advice, respect the file-ownership boundaries, and remember this project is on
> Spring Boot 4.2.1 / Spring Security 7, not the 3.5.5 the ateliers use.
