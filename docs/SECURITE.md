# Security — reference note

Owner: student A. Need another rule? Open an issue titled `security: permit Z`.

## Who can reach what

| URL | Access | Without access |
| --- | --- | --- |
| `/`, `/login`, `/css/**` | everyone | — |
| `/admin/**`, `/statistiques/**` | `ROLE_ADMIN` | login page, or 403 with the wrong role |
| `/enseignant/**` | `ROLE_ENSEIGNANT` | same |
| any other page | logged in | login page |
| `/api/auth/login` | everyone | — |
| `/api/**` | `ROLE_ETUDIANT`, JWT token | JSON 401, or 403 with the wrong role |

A deactivated account cannot log in, and its existing token stops working at once.
An SSR session that is already open stays valid until logout.

## For C (and B) — Thymeleaf pages

- `templates/login.html`: `<form th:action="@{/login}" method="post">`, fields `username` and `password`.
  After a failure the URL is `/login?error`, after a logout `/login?logout`.
- After login the admin lands on **`/admin`** and the teacher on **`/enseignant`**:
  each controller needs a GET on that exact URL.
- **Always write `th:action`, never `action`**, on POST forms: it adds the CSRF field. Without it: 403.
- Logout is a POST form too: `<form th:action="@{/logout}" method="post">`, not a link.
- Error pages `templates/erreur/403.html`, `404.html` and `500.html` are picked up as soon as they exist.
- Only `/css/**` is public. Images or scripts used by the login page need a rule from A.

## For B — `DataInitializer`

`IUtilisateurService.creer` requires `ROLE_ADMIN`, and nobody is logged in at startup.
Log in for the duration of the initialisation:

```java
SecurityContextHolder.getContext().setAuthentication(
        UsernamePasswordAuthenticationToken.authenticated("init", null,
                AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
try {
    utilisateurService.creer(new Enseignant(...));
} finally {
    SecurityContextHolder.clearContext();
}
```

## For B and C — your services

`@Secured` is active. Put it on the sensitive methods of your `...ServiceImpl`, with the prefix:
`@Secured("ROLE_ADMIN")` or `@Secured({ "ROLE_ADMIN", "ROLE_ENSEIGNANT" })`.

## For D — the API

`POST /api/auth/login` with `{"username": "...", "password": "..."}` returns:

```json
{ "token": "eyJ...", "username": "sami", "roles": ["ROLE_ETUDIANT"] }
```

- Then send `Authorization: Bearer <token>` on every request.
- Errors: `{"message": "...", "statut": 401}`. A 401 means log in again: the token lasts 2 hours.
- By default the signing key changes at every backend restart, which also means logging in again.
  Set the `JWT_SECRET` environment variable (32 characters minimum) to keep it.
- In a controller, a `Principal` parameter gives the student: `principal.getName()` is the username.
  Always check that the requested stage belongs to that student; the security chain only checks the role.
