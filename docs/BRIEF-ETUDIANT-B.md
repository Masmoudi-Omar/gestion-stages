# Student B - working brief and oral-evaluation walkthrough

Self-contained handover of student B's scope in the "Gestion des stages" project.
Everything described here is committed on `develop` and on the `feature/b-*` branches.

---

## 0. Read these first

| File | What it gives you |
| --- | --- |
| `docs/BRIEF-ETUDIANT-A.md` | Model, repositories, security chains, conventions, Boot 4 pitfalls |
| `docs/SECURITE.md` | URL/role matrix, CSRF rules, the `SecurityContext` recipe for `DataInitializer` |
| `docs/MODELE.md` | Entity fields and relations |
| `docs/Spring Boot - Course Best Practices Reference.md` | Course conventions (field injection, interface + impl, no Lombok...) |
| `docs/Gestion des stages - 4-person team plan.md` | Ownership, features, deliverables for B |
| `docs/rapport/chapitre-3-services-et-deploiement.md` | Report chapter 3: service class diagram + deployment diagram |
| `docs/rapport/chapitre-4-regles-metier.md` | Report chapter 4: business rules, teacher area, seed data |
| `docs/rapport/chapitre-5-collaboration.md` | Report chapter 5: Git workflow, integration points |
| `docs/rapport/chapitre-6-deploiement.md` | Report chapter 6: Docker, installation, tests |

---

## 1. Project facts

- Spring Boot **4.2.1**, Java **21**, Spring Security **7**, Thymeleaf, PostgreSQL **18**.
- Root package `spring.stage`; Maven wrapper in `backend/` (`mvnw` / `mvnw.cmd`).
- Conventions: interface `I<Domain>Service` + `<Domain>ServiceImpl` annotated `@Service`,
  field injection with `@Autowired`, `@Transactional` on service classes, `@Secured` on
  sensitive methods, no Lombok / MapStruct / Flyway / profiles, DTOs only in D's `rest/`.
- Java identifiers, comments and flash messages are unaccented ASCII like A's code; Thymeleaf
  UI text and report docs use proper French accents in UTF-8.
- Ownership of B: five services + impls, `controller/EnseignantController`,
  `templates/enseignant/*`, `init/DataInitializer`, `backend/Dockerfile`, root
  `docker-compose.yml`, root `README.md`, B's JUnit tests, and B's docs/report parts.
  Never touched: `model/`, `repository/`, `security/`, `config/`,
  `src/main/resources/application.properties`, `pom.xml`, A's service/tests, C's
  `layout.html`/`login.html`/`static/`/admin files, D's `rest/`/`dto/`/`frontend/`.

---

## 2. Branch-by-branch map

Each feature was developed on its own branch created from `develop`, committed with
`type: what`, merged with `--no-ff`, and pushed to `origin` (feature branches + `develop`).

| Branch | Feature commit | Merge commit | Files |
| --- | --- | --- | --- |
| `feature/b-services-stage-etape` | `6e4e645` | `394c6bf` | `IStageService`, `StageServiceImpl`, `IEtapeService`, `EtapeServiceImpl`, `StageServiceTest`, `EtapeServiceTest` |
| `feature/b-services-suivi` | `6c221e1` | `cf6d114` | `IReunionService`, `ReunionServiceImpl`, `IObservationService`, `ObservationServiceImpl`, `ILivrableService`, `LivrableServiceImpl`, their three tests |
| `feature/b-enseignant-ssr` | `9c3b337` | `9d14705` | `EnseignantController`, `templates/enseignant/{fragments,mesEtudiants,detailStage,etapes,reunions,formReunion,formObservation}.html`, `EnseignantControllerTest` |
| `feature/b-seed-data` | `b9609af` | `d3a5960` | `init/DataInitializer.java`, `src/test/resources/application.properties` |
| `feature/b-docker` | `ee83191` | `0a0115a` | `backend/Dockerfile`, `backend/.dockerignore`, `docker-compose.yml`, `README.md` |
| `feature/b-docs` | see `git log develop` | – | `docs/BRIEF-ETUDIANT-B.md`, report chapters 3/4/5/6, `docs/rapport/diagrammes/{classes-services,deploiement}.mmd` |

Git commands used:

```bash
git checkout develop && git checkout -b feature/b-<topic>
git add <files> && git commit -m "type: what"
git checkout develop && git merge --no-ff feature/b-<topic> -m "Merge pull request from feature/b-<topic>"
git push -u origin feature/b-<topic>   # once per feature branch
git push origin develop
```

---

## 3. Business services (59 tests with the controller)

All five are `@Service` + `@Transactional` (from `jakarta.transaction`) with `@Autowired`
private fields. Reads are open to the roles that need them; writes are locked down with
`@Secured`. Exceptions are typed: `IllegalArgumentException` (bad input),
`IllegalStateException` (forbidden transition/rule), `NoSuchElementException` (unknown id).

### 3.1 `IStageService` / `StageServiceImpl`

Methods and rules:

- `findByEtudiant(Long)` - resolves the student then calls
  `StageRepository.findByEtudiantOrderByDateDebutDesc`; this is the historique, newest first.
- `findEnCours(Long)` - delegates to `findByEtudiantAndStatut(etudiant, EN_COURS)`; `null` if
  none, as documented in the interface.
- `findById(Long)` - `NoSuchElementException` if missing (`trouverStage`).
- `findByEncadrant(Long)` - resolves the teacher, loads `findByEncadrant`, then sorts a
  mutable `ArrayList` by `dateDebut` reversed (repository method has no `OrderBy`).
- `creer(Stage)` - refuses `null` or an entity that already has an id; requires a student with
  an id; refuses `dateFin.before(dateDebut)`; re-attaches student/company/supervisor by id
  (`resoudreEntreprise`, `resoudreEncadrant`); defaults `statut` to `EN_ATTENTE`; refuses
  creation directly in `TERMINE` or `ANNULE`; if created `EN_COURS`, checks no other
  `EN_COURS` stage exists for that student (`verifierAucunAutreEnCours`); saves, then calls
  `etapeService.genererEtapes(enregistre)` to create the five default steps.
- `affecterEntreprise(idStage, idEntreprise)` - validates a non-null company id, resolves it,
  attaches and `saveAndFlush`.
- `changerStatut(idStage, statut)` - null refused; `EN_COURS` checks uniqueness excluding the
  stage itself; `TERMINE` requires a non-empty list of steps all `VALIDEE`, otherwise
  `IllegalStateException`; `ANNULE` is always allowed.
- `calculerProgression(idStage)` - 0 if no step; otherwise
  `Math.round(validees * 100.0 / total)` where `validees` counts only `VALIDEE` steps.

Why `StageServiceImpl` injects `IEtapeService` but `EtapeServiceImpl` does not inject
`IStageService`: `creer` must generate steps, while `EtapeServiceImpl` recalculates a stage's
status directly through `StageRepository`; this avoids a circular Spring bean dependency.

### 3.2 `IEtapeService` / `EtapeServiceImpl`

- `ETAPES_PAR_DEFAUT` = immutable `List.of(...)` of the five French step labels (cadrage,
  conception, développement, tests, rapport/soutenance). Steps are always created with
  `EN_ATTENTE` and order 1..5.
- `genererEtapes(Stage)` - `@Secured({ADMIN, ENSEIGNANT})`; refuses an unsaved stage
  (`id == null`) and a stage that already has steps; builds and `saveAll`.
- `findByStage`, `findById` - readable by ADMIN, ENSEIGNANT, ETUDIANT.
- `soumettre(idEtape)` - `@Secured("ROLE_ETUDIANT")`; stage must not be `TERMINE`/`ANNULE`;
  only `EN_ATTENTE` or `REJETEE` can be submitted; sets `SOUMISE`, clears validation date,
  saves and recalculates the stage status.
- `valider(idEtape)` - `@Secured("ROLE_ENSEIGNANT")`; only `SOUMISE`; sets `VALIDEE` and
  `dateValidation = new Date()`; recalculates.
- `rejeter(idEtape)` - `@Secured("ROLE_ENSEIGNANT")`; only `SOUMISE`; sets `REJETEE`, clears
  validation date; recalculates.
- `recalculerStatutStage(Stage)` - leaves `ANNULE` untouched; if steps are non-empty and all
  `VALIDEE` -> `TERMINE`; else if any step is not `EN_ATTENTE` -> `EN_COURS` (and checks no
  other `EN_COURS` stage for the same student); else -> `EN_ATTENTE`.
- `verifierStageOuvert(Stage)` - refuses changes on `TERMINE`/`ANNULE`.

This is the rule paragraph for the report (§4.2 of `docs/rapport/chapitre-4-regles-metier.md`).

### 3.3 `IReunionService` / `ReunionServiceImpl`

- `findByStage` -> repository `findByStageOrderByDateReunionDesc`; readable by all three roles.
- `ajouter(idStage, reunion)` - `@Secured({ADMIN, ENSEIGNANT})`; reunion non-null, no id yet,
  date required; sets the stage server-side and `saveAndFlush`.
- `modifier(id, reunion)` - date required; copies only dateReunion, modalite, compteRendu onto
  the existing row (stage and id never change).
- `supprimer(id)` - delete + flush.

### 3.4 `IObservationService` / `ObservationServiceImpl`

- `findByStage` (dateCreation desc), `findByAuteur(idEnseignant)` (all observations by a
  teacher), `findById`.
- `ajouter(idStage, idAuteur, observation)` - `@Secured({ADMIN, ENSEIGNANT})`; contenu
  required (Bean Validation enforces 2..2000); resolves stage and teacher; sets both
  server-side; blank type becomes `"observation"`; resets `dateCreation` to now.
- `modifier(id, observation)` - contenu required; copies only contenu/type (blank type becomes
  `"observation"`); refuses `TERMINE`/`ANNULE` stages with `IllegalStateException`.
- `supprimer(id)` - same closed-stage refusal, then delete + flush.
- Read methods are also open to ETUDIANT for D's REST layer.

### 3.5 `ILivrableService` / `LivrableServiceImpl`

- `findByStage` (dateDepot desc), `findById`; reads include ADMIN, ENSEIGNANT, ETUDIANT.
- `ajouter`, `modifier`, `supprimer` - `@Secured("ROLE_ETUDIANT")` only.
- Validation in `verifierChamps`: titre required, lien required and matching `https?://.+`
  (also mirrored by `@Pattern` on the entity); description optional. `ajouter` attaches the
  stage and sets `dateDepot` to today; `modifier` copies only titre, description, lien.

---

## 4. Teacher SSR area (`feature/b-enseignant-ssr`)

### 4.1 `controller/EnseignantController.java`

`@Controller` + `@RequestMapping("/enseignant")`. Dependencies injected: `IStageService`,
`IEtapeService`, `IReunionService`, `IObservationService`, `ILivrableService`,
`PersonneRepository`.

Routes:

| HTTP | Path | View / redirect |
| --- | --- | --- |
| GET | `/enseignant` | `enseignant/mesEtudiants` |
| GET | `/enseignant/stage/{idStage}` | `enseignant/detailStage` |
| GET | `/enseignant/stage/{idStage}/etapes` | `enseignant/etapes` |
| POST | `/enseignant/etapes/{idEtape}/valider` | redirect to stage etapes |
| POST | `/enseignant/etapes/{idEtape}/rejeter` | redirect to stage etapes |
| GET | `/enseignant/stage/{idStage}/reunions` | `enseignant/reunions` |
| GET/POST | `/enseignant/stage/{idStage}/reunions/nouvelle` | `enseignant/formReunion` / redirect list |
| GET/POST | `/enseignant/reunions/{idReunion}/modifier` | `enseignant/formReunion` / redirect list |
| POST | `/enseignant/reunions/{idReunion}/supprimer` | redirect list |
| GET/POST | `/enseignant/stage/{idStage}/observations/nouvelle` | `enseignant/formObservation` / redirect detail |
| GET/POST | `/enseignant/observations/{idObservation}/modifier` | `enseignant/formObservation` / redirect detail |
| POST | `/enseignant/observations/{idObservation}/supprimer` | redirect detail |

Key implementation points:

- **Listing students** (`mesEtudiants`): loads `stageService.findByEncadrant(enseignant.id)`,
  keeps a `LinkedHashMap<Long, Etudiant>` so each student appears once in stage order, stores
  `historiques` (`Map<Long, List<Stage>>` per student id) and `progressions` (map keyed by
  stage id via `calculerProgression`). Model gets `enseignant`, `etudiants`, `historiques`,
  `progressions`.
- **Access control in the controller** (`enseignantConnecte`, `stageDeLEnseignant`,
  `verifierAuteur`):
  - URL security already requires `ROLE_ENSEIGNANT` (A's chain), but role alone does not stop
    Mona from opening Hedi's stage by editing the URL.
  - `enseignantConnecte(Principal)` resolves `Personne` via
    `personneRepos.findByUsername(principal.getName())` and checks `instanceof Enseignant`;
    otherwise `AccessDeniedException`.
  - `stageDeLEnseignant(idStage, enseignant)` throws `AccessDeniedException` unless
    `stage.getEncadrant().id == enseignant.id`; every step/reunion/observation route calls it
    using the owning stage of the target entity.
  - `verifierAuteur(observation, enseignant)` refuses editing/deleting another teacher's
    observation.
  - These exceptions result in HTTP 403 (verified in tests). On etapes/observations,
    `IllegalStateException` from the service is caught and put in a flash attribute `erreur`;
    valid operations get flash `message`.
- **Why path variables are named `idStage`, `idEtape`, `idReunion`, `idObservation`**:
  Spring adds URI template variables to `@ModelAttribute` binding; a `{id}` segment would bind
  the entity's `id` field, so `ajouter`/`modifier` saw a non-null id and services rejected
  the request ("Une nouvelle reunion ne doit pas avoir d'id"). Explicit names avoid the
  collision.
- **Forms**: GET handlers add `edition` (boolean), `formAction` (computed URL), `stage`,
  `enseignant` and the entity; POST handlers use `@Valid @ModelAttribute("reunion"|"observation")`
  with `BindingResult`; on errors they re-populate the same model and return the form view;
  otherwise redirect (Post-Redirect-Get) with flash.
- **New observation form** pre-sets `type = "observation"`.
- **No `@InitBinder` / no session attributes**: the teacher identity comes from `Principal`
  each request; the security chain provides the authentication.

### 4.2 Templates

`fragments.html` defines `head(titre)` (inline CSS), `entete(enseignant, actif)` (nav + POST
`/logout` form) and `messages` (flash). Because C's `layout.html` is not delivered, pages are
self-contained using this fragment (documented deviation; swap `th:replace` links when
`layout.html` lands).

- `mesEtudiants.html`: per-student card, table of all stages in the student's history,
  status badge via `#strings.toLowerCase(stage.statut.name())`, progress bar with
  `th:style="|width:${progressions[stage.id]}%|"`, "Ouvrir la fiche" link only when
  `stage.encadrant.id == enseignant.id`.
- `detailStage.html`: summary grid (statut, progression, entreprise, étudiant), steps table
  (read-only summary), reunions table, observations list with Modifier/Supprimer only when
  author is current teacher and stage open, livrables table (read-only) with `target="_blank"`
  and `rel="noopener noreferrer"`.
- `etapes.html`: Valider/Rejeter POST forms only when `etape.statut.name() == 'SOUMISE'` and
  stage not `TERMINE`/`ANNULE`; closed stage shows "Stage clos".
- `reunions.html`: table + "Nouvelle réunion", Modifier link, Supprimer POST with JS confirm.
- `formReunion.html` / `formObservation.html`: `th:object`, `th:field`, `#fields.hasErrors`,
  `th:errors`, `th:action="@{${formAction}}"` (automatically inserts the `_csrf` hidden input),
  dynamic title/button via `${edition ? ... : ...}`.
- Dates: `#dates.format(..., 'dd/MM/yyyy')` (entities use `java.util.Date`).

### 4.3 `EnseignantControllerTest.java` (18 tests, MockMvc + Thymeleaf)

Fixtures in `@BeforeEach`: teachers mona, hedi, salma; students sami, lina, karim; company acme;
stages `stageMonaSami` (Refonte du portail, 5 steps), `stageMonaLina`, `stageHediKarim`, plus
`historiqueSami` owned by salma (TERMINE) to prove history visibility and isolation.

Tests cover: student listing with history/progression, no cross-teacher students, detail page
sections, step action visibility, validate (status update + stage recalculation), reject (no
validation date), invalid transition error flash with no change, reunions page/form rendering,
reunion CRUD, invalid reunion form messages, CSRF-required POST (403), new observation form
prefill + CSRF, observation CRUD, invalid observation form, closed-stage observation refusal,
author-only observation edit/delete, cross-teacher stage and follow-up 403, student role 403.

Testing notes:

- `@WithMockUser(username = "mona", roles = "ENSEIGNANT")` on the class covers the service calls
  in `@BeforeEach`; each MockMvc request adds `SecurityMockMvcRequestPostProcessors.user("mona").roles("ENSEIGNANT")`
  (`MONA` constant) because the security filter chain clears the thread's context after each
  request. Requests asserting DB state after a response use repositories (not `@Secured`
  services) and `em.flush(); em.clear()` (`viderCache`).
- POST tests use `.with(csrf())` except the dedicated CSRF test.

---

## 5. Seed data (`feature/b-seed-data`)

`init/DataInitializer.java` implements `CommandLineRunner`, annotated
`@Component` + `@ConditionalOnProperty(name = "app.init-data", havingValue = "true", matchIfMissing = true)`.

Flow:

1. If `personneRepos.count() > 0`, log and return (idempotent for a persistent DB with
   `ddl-auto=update`).
2. Create accounts via `IUtilisateurService.creer` (hashes passwords with BCrypt, assigns role
   from the subclass), wrapping each call in `avecRole("ROLE_ADMIN", ...)`.
3. Save 3 companies via `EntrepriseRepository` (`IEntrepriseService` is C's, not yet present).
4. Create 7 stages via `IStageService.creer` under `ROLE_ADMIN` (generates 5 steps each),
   setting `entreprise` and `encadrant` before the call. Histories are completed
   (`validerEtapes(stage, 5, false)`: submit under `ROLE_ETUDIANT`, validate under
   `ROLE_ENSEIGNANT`) **before** creating the student's current stage, respecting the
   one-`EN_COURS`-per-student rule.
5. Add 2 meetings and 1 observation as `ROLE_ENSEIGNANT`, 1 livrable as `ROLE_ETUDIANT`.
6. Log summary.

`avecRole` installs `UsernamePasswordAuthenticationToken.authenticated("init", null,
AuthorityUtils.createAuthorityList(role))` in `SecurityContextHolder` and always clears the
context in `finally` (per `docs/SECURITE.md`). `executerAvecRole` wraps the `Runnable` overload
for void calls.

Seeded data:

| Username | Password | Role/name |
| --- | --- | --- |
| `admin` | `admin123` | Administrateur (Gestionnaire Amine) |
| `mona` | `prof123` | Enseignant (Trabelsi Mona, Informatique) |
| `hedi` | `prof123` | Enseignant (Ayari Hedi, Réseaux et télécoms) |
| `sami`, `lina`, `karim`, `nour`, `ines` | `etud123` | Students M001..M005 |

Companies: ACME Digital (Tunis), TechnoSoft (Sfax), MediNet (Sousse).
Stages: Sami history TERMINE 100% (ACME/Mona) + current EN_COURS 40% (TechnoSoft/Mona, 2
validated + 1 SOUMISE); Lina EN_COURS 20% (MediNet/Mona, 1 validated + 1 SOUMISE); Karim
EN_COURS 20% (ACME/Hedi, 1 validated + 1 SOUMISE); Nour EN_ATTENTE 0% (MediNet/Hedi); Ines
history TERMINE 100% (TechnoSoft/Hedi) + current EN_ATTENTE 0% (ACME/Hedi). Sami's current
stage has the 2 meetings, observation and livrable.

Tests: `src/test/resources/application.properties` mirrors the main properties and sets
`app.init-data=false`. Reason: a test-classpath `application.properties` shadows the main one,
and A's/B's tests create their own `mona`/`hedi`/`sami` usernames which would otherwise clash
with seeded rows. Verified by starting the packaged jar on a virgin database: 1 admin, 2
teachers, 5 students, 3 companies, 7 stages, expected statuses/progressions, 2 reunions,
1 observation, 1 livrable, all 8 passwords BCrypt (`$2a$`/`$2b$`).

---

## 6. Docker and README (`feature/b-docker`)

- `backend/Dockerfile` (multi-stage):
  - `FROM maven:3.9-eclipse-temurin-21 AS build`, `WORKDIR /build`, `COPY pom.xml ./`,
    `COPY src ./src`, `RUN mvn -B -q -DskipTests package`.
  - `FROM eclipse-temurin:21-jre`, `WORKDIR /app`,
    `COPY --from=build /build/target/gestion-stages-*.jar app.jar`, `EXPOSE 8080`,
    `ENTRYPOINT ["java", "-jar", "/app/app.jar"]`.
- `backend/.dockerignore`: excludes `target/`, `.mvn/`, wrappers, IDE files from build context.
- `docker-compose.yml`: `db` (postgres:18, `POSTGRES_DB/USER/PASSWORD`, volume
  `pgdata:/var/lib/postgresql`, healthcheck `pg_isready -U postgres -d gestion_stages`
  interval 5s timeout 5s retries 10); `backend` (build ./backend, depends_on db with
  `condition: service_healthy`, env `SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/gestion_stages`,
  credentials, `SPRING_JPA_HIBERNATE_DDL_AUTO=update`, `JWT_SECRET: ${JWT_SECRET:-}`,
  ports `8080:8080`); `frontend` (build ./frontend, depends_on backend, ports `80:80`);
  named volume `pgdata`.
  - PostgreSQL 18 image stores data in `/var/lib/postgresql/18/docker`; the recommended mount
    is `/var/lib/postgresql` (deviation from the plan's older `/var/lib/postgresql/data`).
- `README.md`: architecture table, Docker quick start, dependency note for D's
  `frontend/Dockerfile` (`docker compose up --build db backend` meanwhile), stop/reset
  commands, env variable table, demo accounts, local development (`mvnw spring-boot:run`,
  `ddl-auto=create` reseeds each start), test commands, project structure, quick
  troubleshooting (ports, absent frontend Dockerfile, missing seed, JWT re-login).
- Validation done: `docker compose config --quiet` passes and lists `db`, `backend`,
  `frontend`. Docker daemon was not running on this machine, so `docker compose up --build`
  and the image build could not be executed here.

---

## 7. Verification results

- B test classes: `StageServiceTest` 9, `EtapeServiceTest` 9, `ReunionServiceTest` 6,
  `ObservationServiceTest` 9, `LivrableServiceTest` 8, `EnseignantControllerTest` 18 = **59**.
- Full suite on test PostgreSQL: **101 tests, 0 failures, 0 errors** (A's 42 + B's 59).
- Command (PowerShell):
  `$env:SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/gestion_stages'; cd backend; .\mvnw.cmd test`.
- Startup check: packaged jar started against empty database, seed log line printed, DB queries
  confirmed counts/statuses/BCrypt hashes.
- `docker compose config` valid.
- Not verifiable here: browser login (C's `login.html` missing), frontend container (D's
  `frontend/Dockerfile` missing), `docker compose up --build` (daemon not running).

---

## 8. Questions the professor may ask (oral evaluation)

**Why an interface and an implementation for every service?**
Course pattern (atelier 02): controllers and D's REST layer depend on the interface only, so
the implementation can change without touching callers; it also let the team compile against
service types early.

**Why `@Secured` on services when URLs are already protected?**
URL security only protects HTTP routes. Services are also called by D's REST controllers (and
could be called from anywhere in the app). `@Secured` enforces the role at the business
boundary. `@EnableMethodSecurity(securedEnabled = true)` (A) activates it.

**Why check `stage.encadrant.id == enseignant.id` in `EnseignantController`?**
The URL role check only proves "the caller is a teacher", not "this is their stage". Without
`stageDeLEnseignant`, changing the id in `/enseignant/stage/42` would expose another teacher's
students, meetings and observations. This is an object-level (data) authorization check.

**Why are some observations not editable by another teacher?**
`verifierAuteur` enforces authorship, in addition to service-level `@Secured`; the template
also hides the buttons for others. The service blocks editing once the stage is
`TERMINE`/`ANNULE`.

**Why did you rename `{id}` to `{idStage}` / `{idEtape}`?**
Spring's `@ModelAttribute` binding receives URI template variables; `{id}` bound the entity's
`id` field before validation, making services reject new objects ("ne doit pas avoir d'id").
Explicit names avoid any collision.

**Explain the progression calculation and stage status.**
Progression = validated steps / total steps, rounded, 0 when no steps. Stage status is derived:
all validated -> `TERMINE`; else any step != `EN_ATTENTE` -> `EN_COURS`; else `EN_ATTENTE`;
`ANNULE` stays `ANNULE`. `changerStatut` manually enforces uniqueness for `EN_COURS` and
"all validated" for `TERMINE`.

**Why only one stage `EN_COURS` per student?**
Business rule in the subject (one current internship). Checked when creating a stage with
`EN_COURS`, when explicitly changing status, and in `recalculerStatutStage` when an étape
transition would move another stage to `EN_COURS`. Histories are completed first in the seed.

**Why does `StageServiceImpl` depend on `IEtapeService` and not the reverse?**
Creating a stage must generate its five default steps; only `StageServiceImpl -> IEtapeService`.
`EtapeServiceImpl` uses `StageRepository` directly to recalculate the stage status, so no
circular bean dependency.

**Why catch only `IllegalStateException` in the controller?**
It represents a user-level rule refusal (e.g. validating a non-submitted step) that can be
shown as a flash error. `IllegalArgumentException` indicates a bad request/validation (handled
by `@Valid`/binding normally), and `NoSuchElementException` is a missing resource, which
should surface as an error rather than silently redirect.

**Why do POST handlers always redirect?**
Post-Redirect-Get avoids resubmission on refresh and lets flash attributes display the
result on the next GET. `RedirectAttributes.addFlashAttribute("message"/"erreur", ...)` stores
them in the session for one request.

**Why does the template use `th:action` instead of `action`?**
Spring Security CSRF is enabled for the SSR chain; Thymeleaf's `th:action` automatically adds
the `_csrf` hidden input. Plain `action` would produce 403 on every POST. The test without
`.with(csrf())` confirms a POST is rejected without the token.

**Why `@Valid` + `BindingResult` on the POST form?**
`@Valid` triggers Bean Validation constraints (`@NotNull` on Reunion.dateReunion, `@Size` on
Observation.contenu...). `BindingResult` captures errors without throwing, and the handler
returns the form view with `th:errors` / `#fields.hasErrors` messages.

**Why `java.security.Principal` rather than `@AuthenticationPrincipal` or session?**
It is standard MVC, independent of the Spring Security dialect; the username is enough and
the controller reloads the teacher from `PersonneRepository` (so no trust in stale session
data). Works with both form login and, in theory, any authenticated principal.

**Why self-contained `fragments.html` instead of `layout.html`?**
C's layout was not yet delivered; B cannot edit C's files. A local fragment keeps the six
teacher templates working and testable. When `layout.html` arrives, only the `th:replace`
references change. This is documented as a deviation from the plan.

**Why does `DataInitializer` set the `SecurityContext`?**
`IUtilisateurService.creer`, `IStageService.creer`, and `IEtapeService` methods are `@Secured`
and there is no logged-in user at startup. A temporary `ROLE_ADMIN`/`ROLE_ETUDIANT`/
`ROLE_ENSEIGNANT` authentication is installed per call and cleared in `finally` (recipe in
`docs/SECURITE.md`).

**Why copy `application.properties` into `src/test/resources`?**
To set `app.init-data=false`: a test-classpath `application.properties` shadows the main one,
and seeded accounts would clash with test fixtures (duplicate usernames/matricules). Copying
keeps the rest of the configuration identical. `@ConditionalOnProperty` removes the initializer
bean in tests.

**Why `math` round and not integer division?**
Percentage should be rounded to the nearest integer (e.g. 1/3 -> 33%, 2/3 -> 67%); integer
division would truncate. `Math.round` returns long, cast to int.

**Why is the livrable link validated with `https?://.+`?**
Links are rendered as clickable `href` for teachers; refusing anything except http/https
prevents `javascript:` or other schemes (XSS). It is checked in the service and mirrored by
`@Pattern` on the entity. There is no file upload (professor's ruling).

**Why are observations blocked on closed stages but not meetings?**
The rule (and professor's specification) says an observation is a follow-up note that should
not change after the internship is closed; meetings have no such restriction in the service.
Both are tested.

**Why Postgres volume at `/var/lib/postgresql` in compose?**
The compose file uses `postgres:18`; since PostgreSQL 18 the image's default `PGDATA` is
`/var/lib/postgresql/18/docker`, and the official volume mount point is
`/var/lib/postgresql`. Mounting the old `/var/lib/postgresql/data` would not persist the
actual data directory.

**Why `ddl-auto=update` in Docker but `create` locally?**
Docker has a named volume: data must survive container restarts, so `update` is used and
`DataInitializer` is idempotent. Local dev config from A uses `create` to reset the schema
each start, and the seed reinserts demo data.

**How does the backend wait for the database?**
`db` has a `pg_isready` healthcheck, and `backend` uses
`depends_on: db: condition: service_healthy`, so Hibernate connects only after PostgreSQL is
ready. Without this, the backend could fail on startup.

**How does the Angular frontend reach the backend without CORS?**
nginx serves Angular on port 80 and proxies `/api` to `backend:8080` (D's `nginx.conf`); in
development `proxy.conf.json` proxies `/api` to `localhost:8080`. The browser sees one origin,
so no CORS configuration is needed.

**Why are `EnseignantControllerTest` POSTs using `with(user(...))` even with `@WithMockUser`?**
`@WithMockUser` populates the security context for the test thread (used by `@BeforeEach`
service calls), but each MockMvc request runs through the security filter chain, which sets up
and clears the context per request. Explicit request post-processors make each request's
authentication and CSRF deterministic; tests that assert DB state use repositories after
`em.flush()/em.clear()` because the context is cleared after the request.

**Why do tests run against PostgreSQL and not H2?**
The project target is PostgreSQL 18; PostgreSQL-specific behavior (`IgnoreCase` with `LIKE`,
IDENTITY, constraints) would not be tested on H2. `@Transactional` rolls back each test, and
test config uses the same datasource properties overridden by `SPRING_DATASOURCE_URL`.

**Any limitations you could not verify?**
Docker daemon wasn't available, so the image build and `docker compose up --build` were not
run (compose config validated and jar startup + seed verified locally). Browser login awaits
C's `login.html`; frontend service awaits D's `frontend/Dockerfile`. Teacher pages were
verified with MockMvc including real Thymeleaf rendering.

---

## 9. Demo script (teacher area)

1. Start PostgreSQL and the backend (`.\mvnw.cmd spring-boot:run` locally, or Docker).
2. Log in as `mona` / `prof123` -> `/enseignant`: see Sami (history TERMINE 100% + current
   EN_COURS 40%) and Lina (EN_COURS 20%).
3. Open Sami's current stage: see 5 steps (2 validated, step 3 `SOUMISE`), 2 meetings,
   Mona's observation, Sami's livrable.
4. "Gérer les étapes" -> Valider step 3: progression becomes 60%, flash message; Rejeter on
   an unsubmitted step is not offered; direct POST on a non-`SOUMISE` step gives flash error
   and no change.
5. Meetings: create/edit/delete; submit an empty date to see `@NotNull` validation messages.
6. Observations: add a new one (form pre-filled `observation`), modify/delete own observation;
   stage closed or another author -> not offered / 403.
7. Log in as `hedi` / `prof123`: only Hedi's students (Karim, Nour, Ines); trying Mona's stage
   URL returns 403.
8. Try `/enseignant` as a student/admin: 403; PUT-like CSRF-less POST: 403.

---

## 10. Known gaps / follow-ups

- C: `login.html`, `layout.html`, error pages (`templates/erreur/403.html`...) and
  `IEntrepriseService`; when delivered, optionally swap `fragments.html` for `layout.html`.
- D: `frontend/Dockerfile`, `nginx.conf` (proxy `/api`), and DTO/REST layer using B's services.
- Run `docker compose up --build` on a machine with Docker running to validate the backend
  image build and the full 3-container stack once D's Dockerfile exists.
- Keep `src/test/resources/application.properties` in sync with
  `src/main/resources/application.properties` if A changes datasource/JPA settings.
