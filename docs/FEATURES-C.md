# Student C — implemented features

Branch: `feature/c-ssr-admin` (not pushed). Scope: shared SSR foundation, the
*Administrateur pédagogique* area and the statistics dashboard.

## Shared SSR foundation

- `templates/layout.html`: Bootstrap layout with a role-aware navbar
  (`ROLE_ADMIN` sees Étudiants / Enseignants / Entreprises / Affectation /
  Statistiques, `ROLE_ENSEIGNANT` sees Mes étudiants, no student menu), current
  username and a POST logout button.
- `templates/login.html`: login form posting to `/login` with `username` and
  `password`, error and logout messages, CSRF handled by Thymeleaf via `th:action`.
- `templates/erreur/403.html`, `404.html`, `500.html`: decorated error pages
  picked up by `WebMVCConfig`'s `ErrorViewResolver`.
- `static/css/bootstrap.min.css` (Bootstrap 5.3.3) and `static/css/mon_style.css`.
- Reusable fragments:
  - `fragments/messages.html` — displays flash attributes `message` (success) and `erreur` (danger).
  - `fragments/recherche.html` — GET search form with `motCle`.
  - `fragments/pagination.html` — page links for a Spring `Page`.

### Fragment usage note (for B)

```html
<div th:replace="~{fragments/messages :: messages}"></div>

<div th:replace="~{fragments/recherche :: recherche(
        ${motCle}, '/enseignant/mesEtudiants', 'Rechercher par nom')}"></div>

<div th:replace="~{fragments/pagination :: pagination(
        ${pageEtudiants}, ${motCle}, '/enseignant/mesEtudiants')}"></div>
```

The controller must put `page...` (a `Page`), `pageCourante`, `motCle` and, when
redirecting after a write, add flash attributes `message` or `erreur`.

## Administration area (`AdminController`, `/admin`)

- `GET /admin` → redirects to `/admin/etudiants`.
- **Étudiants** — list with search by name and pagination (`/admin/etudiants`),
  create (`/admin/etudiants/form`, `POST /save`), edit (`/edit`, `POST /update`),
  soft deactivate/activate (`POST /desactiver`, `POST /activer`). Creation/update
  delegate to A's `IUtilisateurService`; password is never sent back to the form.
- **Enseignants** — same screens under `/admin/enseignants`.
- **Entreprises** — same list/search/pagination and create/edit under
  `/admin/entreprises`, plus real delete (`POST /admin/entreprises/delete`).
  Deletion is refused with a flash error when a stage still references the company.
- **Affectation** — `/admin/affectation` lists unassigned stages with a teacher
  selector and all stages for consultation; `POST /admin/affectation/affecter`
  assigns (or reassigns) a teacher to a stage.
- All forms use `th:action`, field constraints from the entities, `th:errors` spans
  and global error display; unknown ids return 404.

## Statistics (`StatistiqueController`, `/statistiques`)

- `GET /statistiques` renders `statistiques/tableauDeBord.html` with:
  total stages, count per `StatutStage`, count per company (including companies
  with 0 stage and `Non affectée`), count per supervisor (including `Non affecté`)
  and average progression (validated steps / total steps per stage, averaged).

## Services (owned by C)

- `IEntrepriseService` / `EntrepriseServiceImpl`: paginated company search, CRUD,
  delete guard when referenced by a stage. Admin-only writes (`@Secured`).
- `IAffectationService` / `AffectationServiceImpl`: unassigned stages, all stages
  sorted by start date, assign teacher with validation of both ids. Admin-only.
- `IStatistiqueService` / `StatistiqueServiceImpl`: the statistics described above.
  Admin-only.

## Tests

- `EntrepriseServiceTest`, `AffectationServiceTest`, `StatistiqueServiceTest`:
  service rules, access control with `@WithMockUser`.
- `AdminControllerTest`: rendering of every admin/statistics page, pagination and
  search, form validation errors, CRUD redirects, delete refusal, assignment,
  role protection, login page and 404 error page.

Run with the project database configured in `application.properties`:
`cd backend && ./mvnw test`.
