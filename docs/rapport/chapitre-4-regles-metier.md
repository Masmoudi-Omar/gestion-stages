# Chapitre 4 – Réalisation technique : règles métier et espace enseignant (partie B)

## 4.1 Les cinq services métier

Chaque service suit le même schéma : une interface `I<Domaine>Service` dans
`spring.stage.service`, une implémentation `<Domaine>ServiceImpl` annotée `@Service` et
`@Transactional`, et l'injection par champ (`@Autowired`). Aucun service ne dépend d'un
contrôleur ; les contrôleurs ne dépendent que des interfaces.

| Service | Rôle principal | Écritures réservées à |
| --- | --- | --- |
| `IStageService` | cycle de vie du stage, affectation d'entreprise, progression | `ROLE_ADMIN`, `ROLE_ENSEIGNANT` |
| `IEtapeService` | génération des étapes, soumission, validation, rejet | `ROLE_ADMIN`/`ROLE_ENSEIGNANT` (génération), `ROLE_ETUDIANT` (soumission), `ROLE_ENSEIGNANT` (validation/rejet) |
| `IReunionService` | CRUD des réunions de suivi | `ROLE_ADMIN`, `ROLE_ENSEIGNANT` |
| `IObservationService` | observations et recommandations de l'enseignant | `ROLE_ADMIN`, `ROLE_ENSEIGNANT` |
| `ILivrableService` | livrables (titre, description, lien) | `ROLE_ETUDIANT` (ajout, modification, suppression) |

Les lectures sont ouvertes aux rôles qui en ont besoin : par exemple `findByStage` est lisible
par l'administrateur, l'enseignant et l'étudiant, car l'API REST de l'étudiant et les pages SSR
partagent les mêmes services. Les méthodes lèvent `IllegalArgumentException` pour une donnée
invalide, `IllegalStateException` pour une transition interdite et `NoSuchElementException`
pour un identifiant inconnu.

## 4.2 Règles de progression (paragraphe de synthèse)

Un stage est créé avec le statut `EN_ATTENTE` et reçoit automatiquement cinq étapes par défaut
(`Cadrage du sujet et analyse des besoins`, `Conception et modelisation`, `Developpement et
implementation`, `Tests et validation`, `Redaction du rapport final et preparation de la
soutenance`), toutes au statut `EN_ATTENTE`. Un étudiant ne peut avoir qu'un seul stage
`EN_COURS` à la fois ; un stage créé avec un statut `EN_COURS` est donc refusé si l'étudiant en
possède déjà un, et le recalcul du statut vérifie la même règle. Le cycle d'une étape est
strict : l'étudiant soumet une étape `EN_ATTENTE` ou `REJETEE` (elle devient `SOUMISE`),
puis l'enseignant la valide (`VALIDEE`, avec date de validation) ou la rejette (`REJETEE`,
sans date de validation) ; une étape rejetée peut être soumise à nouveau, une étape validée
n'est plus modifiable. Le statut d'un stage est dérivé de ses étapes à chaque soumission,
validation ou rejet : si toutes les étapes sont `VALIDEE`, le stage est `TERMINE` ; sinon, si
au moins une étape n'est plus `EN_ATTENTE`, le stage passe `EN_COURS` ; sinon il reste
`EN_ATTENTE`. Un stage `ANNULE` conserve son statut et un stage `TERMINE` ou `ANNULE` est clos :
ses étapes ne peuvent plus changer et ses observations ne peuvent plus être modifiées ni supprimées. La progression est le pourcentage
d'étapes `VALIDEE` arrondi à l'entier (`0 %` s'il n'y a aucune étape) ; seules les étapes
validées comptent, pas les étapes simplement soumises ou rejetées.

### 4.2.1 Création et changement de statut d'un stage

| Règle | Implémentation | Erreur |
| --- | --- | --- |
| Nouveau stage sans identifiant | `creer` vérifie `stage.getId() == null` | `IllegalArgumentException` |
| Étudiant obligatoire et existant | `stage.getEtudiant().getId()` puis `EtudiantRepository` | `IllegalArgumentException` / `NoSuchElementException` |
| `dateFin` postérieure ou égale à `dateDebut` | comparaison `dateFin.before(dateDebut)` | `IllegalArgumentException` |
| Statut initial `EN_ATTENTE` par défaut | `if (statut == null) setStatut(EN_ATTENTE)` | – |
| Pas de création directe en `TERMINE` ou `ANNULE` | `if (statut == TERMINE || statut == ANNULE)` | `IllegalArgumentException` |
| Un seul stage `EN_COURS` par étudiant | `verifierAucunAutreEnCours` avant enregistrement | `IllegalStateException` |
| Étapes générées après enregistrement | `etapeService.genererEtapes(enregistre)` | – |
| `TERMINE` exige toutes les étapes `VALIDEE` | `changerStatut` relit les étapes | `IllegalStateException` |

`affecterEntreprise` exige un identifiant d'entreprise non nul et existant. `findByEncadrant`
trie les stages de l'enseignant du plus récent au plus ancien (`dateDebut` décroissante), et
`findByEtudiant` s'appuie sur `findByEtudiantOrderByDateDebutDesc` pour l'historique.

### 4.2.2 Automate d'une étape

| État de départ | Action | Rôle | État d'arrivée | Date de validation |
| --- | --- | --- | --- | --- |
| `EN_ATTENTE`, `REJETEE` | `soumettre` | `ROLE_ETUDIANT` | `SOUMISE` | effacée (`null`) |
| `SOUMISE` | `valider` | `ROLE_ENSEIGNANT` | `VALIDEE` | date du jour |
| `SOUMISE` | `rejeter` | `ROLE_ENSEIGNANT` | `REJETEE` | effacée (`null`) |
| toute autre combinaison | – | – | refus | – |

`genererEtapes` refuse un stage non enregistré (pas d'identifiant) ou qui possède déjà des
étapes. `EtapeServiceImpl` ne dépend que de `EtapeRepository` et `StageRepository` : le
recalcul du statut du stage (`recalculerStatutStage`) évite ainsi un cycle Spring avec
`StageServiceImpl`, qui dépend de `IEtapeService`. Les cinq libellés par défaut sont exposés
dans la constante publique `ETAPES_PAR_DEFAUT` (liste immuable `List.of`), ce qui permet de
les tester sans dupliquer les chaînes.

### 4.2.3 Réunions, observations et livrables

- **Réunions** : la date est obligatoire (`@NotNull` sur l'entité et contrôle dans le service).
  `ajouter` refuse une réunion qui porte déjà un identifiant et rattache le stage côté serveur ;
  `modifier` ne change que date, modalité et compte rendu ; `supprimer` retire la réunion.
  La liste `findByStage` est triée par date décroissante.
- **Observations** : le contenu est obligatoire (2 à 2000 caractères selon `@Size`, contrôle
  de non-vacuité dans le service), le type vaut `observation` par défaut s'il est vide, l'auteur
  et le stage sont imposés par `ajouter(idStage, idAuteur, observation)` et la date de création
  est fixée à l'instant de l'ajout. `modifier` ne change que contenu et type ; une modification
  ou une suppression sur un stage `TERMINE` ou `ANNULE` est refusée (`IllegalStateException`).
- **Livrables** : titre, lien et description sont contrôlés ; le lien doit satisfaire
  `https?://.+` (exprimé aussi par `@Pattern` sur l'entité) pour empêcher les liens
  `javascript:`. L'ajout, la modification et la suppression sont réservés à `ROLE_ETUDIANT` par
  `@Secured` ; l'enseignant et l'administrateur ne peuvent que lister. `ajouter` fixe la date
  de dépôt au jour courant, `modifier` ne change que titre, description et lien.

## 4.3 L'espace enseignant en SSR (Thymeleaf)

### 4.3.1 Routes du contrôleur

`EnseignantController` est annoté `@Controller` et `@RequestMapping("/enseignant")`. Chaque
méthode GET ajoute l'attribut `enseignant` au modèle, ce qui permet au fragment d'en-tête
d'afficher le nom connecté. Les POST redirigent systématiquement (patron Post-Redirect-Get)
et transmettent le résultat par attribut flash (`message` ou `erreur`).

| Méthode | URL | Vue / action |
| --- | --- | --- |
| GET | `/enseignant` | `enseignant/mesEtudiants` : étudiants encadrés, historique complet, progression |
| GET | `/enseignant/stage/{idStage}` | `enseignant/detailStage` : fiche complète du stage |
| GET | `/enseignant/stage/{idStage}/etapes` | `enseignant/etapes` : liste des étapes |
| POST | `/enseignant/etapes/{idEtape}/valider` | valide une étape `SOUMISE`, redirige vers les étapes |
| POST | `/enseignant/etapes/{idEtape}/rejeter` | rejette une étape `SOUMISE`, redirige vers les étapes |
| GET | `/enseignant/stage/{idStage}/reunions` | `enseignant/reunions` |
| GET | `/enseignant/stage/{idStage}/reunions/nouvelle` | `enseignant/formReunion` (création) |
| POST | `/enseignant/stage/{idStage}/reunions/nouvelle` | ajoute la réunion, redirige vers la liste |
| GET | `/enseignant/reunions/{idReunion}/modifier` | `enseignant/formReunion` (édition) |
| POST | `/enseignant/reunions/{idReunion}/modifier` | modifie la réunion, redirige vers la liste |
| POST | `/enseignant/reunions/{idReunion}/supprimer` | supprime la réunion, redirige vers la liste |
| GET | `/enseignant/stage/{idStage}/observations/nouvelle` | `enseignant/formObservation` (création) |
| POST | `/enseignant/stage/{idStage}/observations/nouvelle` | ajoute l'observation, redirige vers la fiche |
| GET | `/enseignant/observations/{idObservation}/modifier` | `enseignant/formObservation` (édition) |
| POST | `/enseignant/observations/{idObservation}/modifier` | modifie l'observation, redirige vers la fiche |
| POST | `/enseignant/observations/{idObservation}/supprimer` | supprime l'observation, redirige vers la fiche |

### 4.3.2 Défense en profondeur

La chaîne de sécurité de l'étudiant A exige déjà `ROLE_ENSEIGNANT` sur `/enseignant/**`. Le
contrôleur ajoute deux contrôles que le rôle seul ne peut pas assurer :

1. **Identité réelle** : `enseignantConnecte(Principal)` relit la `Personne` par
   `personneRepos.findByUsername(principal.getName())` et vérifie que c'est un `Enseignant`
   (`instanceof`). Le `Principal` est fourni par Spring Security ; aucun attribut de session
   n'est utilisé.
2. **Propriété des données** : `stageDeLEnseignant(idStage, enseignant)` compare
   `stage.getEncadrant().getId()` à l'identifiant de l'enseignant connecté et lève
   `AccessDeniedException` sinon. Chaque route portant sur une étape, une réunion ou une
   observation repasse par ce contrôle à partir du stage de l'objet visé, ce qui empêche un
   encadrant d'agir sur le stage d'un collègue en changeant un identifiant dans l'URL.
3. **Auteur des observations** : `verifierAuteur(observation, enseignant)` refuse la
   modification ou la suppression d'une observation rédigée par un autre enseignant
   (`AccessDeniedException`).

Les `AccessDeniedException` aboutissent à une réponse 403. Les règles métier
(`IllegalStateException`, par exemple valider une étape qui n'est pas `SOUMISE`) sont
interceptées dans le contrôleur et affichées en message flash d'erreur, sans modifier les
données. Les erreurs de validation des formulaires (`@Valid`, `BindingResult`) renvoient le
formulaire avec les messages, sans redirection.

**Pourquoi les variables de chemin s'appellent `idStage`, `idEtape`, `idReunion`,
`idObservation` et non `id` ?** Avec `@ModelAttribute`, Spring ajoute les variables d'URI aux
données liées à l'objet du formulaire. Un chemin `.../{id}/modifier` aurait donc rempli
l'attribut `id` de l'entité `Reunion` ou `Observation`, et le service aurait refusé
l'opération avec « une nouvelle entité ne doit pas avoir d'id » (ou aurait visé le mauvais
enregistrement). Des noms explicites différents de `id` suppriment l'ambiguïté.

### 4.3.3 Templates et fragments

| Fichier | Contenu |
| --- | --- |
| `enseignant/fragments.html` | `head(titre)` (CSS embarqué), `entete(enseignant, actif)` (navigation et formulaire de déconnexion POST), `messages` (flash `message` / `erreur`) |
| `enseignant/mesEtudiants.html` | cartes par étudiant, tableau de l'historique des stages, barre de progression, lien « Ouvrir la fiche » seulement pour les stages encadrés par l'enseignant connecté |
| `enseignant/detailStage.html` | résumé (statut, progression, entreprise, étudiant) et sections étapes, réunions, observations, livrables (lecture seule) |
| `enseignant/etapes.html` | tableau des étapes ; boutons Valider/Rejeter uniquement pour une étape `SOUMISE` d'un stage ouvert |
| `enseignant/reunions.html` | tableau des réunions, liens Modifier, formulaire POST de suppression avec confirmation |
| `enseignant/formReunion.html` | formulaire création/édition (`edition` booléen), `th:object="${reunion}"`, `th:field`, `th:errors` |
| `enseignant/formObservation.html` | formulaire observation/recommandation, même mécanique de liaison et de validation |

Points Thymeleaf utilisés :

- `th:object` + `th:field` génèrent les attributs `name`, `id` et `value` (ou l'option
  sélectionnée) à partir de l'entité du modèle ; `th:errors` et `#fields.hasErrors` affichent
  les erreurs de `@Valid`.
- `th:action="@{${formAction}}"` construit l'URL d'action à partir de l'attribut `formAction`
  calculé par le contrôleur, et ajoute automatiquement le champ caché `_csrf` : c'est ce qui
  permet aux POST d'être acceptés par la protection CSRF. Le formulaire de déconnexion de
  l'en-tête utilise de la même façon `th:action="@{/logout}" method="post"`.
- Les dates sont formatées avec `#dates.format(..., 'dd/MM/yyyy')` (les champs `Date` sont des
  `java.util.Date`, pas des `LocalDate`).
- Les classes CSS de badge sont calculées par
  `|statut-${#strings.toLowerCase(stage.statut.name())}|` (ou `etape.statut.name()`), ce qui
  associe `EN_COURS`, `SOUMISE`, etc. aux couleurs définies dans `fragments.html`.
- Les actions sensibles sont masquées côté vue (`th:if`) en plus d'être refusées côté service :
  double protection et interface plus claire.
- Les actions sur les observations ne sont proposées que si
  `observation.auteur.id == enseignant.id` et que le stage n'est ni `TERMINE` ni `ANNULE`.

**Écart assumé par rapport au plan d'équipe.** Le plan prévoyait d'utiliser le
`templates/layout.html` de l'étudiant C. Ce fichier n'étant pas encore livré au moment du
développement de l'espace enseignant, les pages utilisent un fragment local
`enseignant/fragments.html` (CSS et en-tête inclus) pour rester autonomes. Quand
`layout.html` sera disponible, seules les références `th:replace` vers les fragments
partagés seront à remplacer ; le contrôleur et les règles métier ne changent pas.

## 4.4 Initialisation des données de démonstration

`spring.stage.init.DataInitializer` implémente `CommandLineRunner` et s'exécute après le
démarrage du contexte Spring et la création du schéma. L'annotation
`@ConditionalOnProperty(name = "app.init-data", havingValue = "true", matchIfMissing = true)`
l'active par défaut et permet de le désactiver avec `app.init-data=false`.

Les services portant `@Secured`, l'initialiseur installe une authentification technique
`ROLE_ADMIN` (ou `ROLE_ETUDIANT` / `ROLE_ENSEIGNANT` selon l'opération) dans le
`SecurityContextHolder` avant chaque appel, puis appelle `SecurityContextHolder.clearContext()`
dans un `finally` (méthode `avecRole`), conformément à `docs/SECURITE.md`. Les comptes sont
créés par `IUtilisateurService.creer`, qui hache les mots de passe en BCrypt et attribue le
rôle déduit du type (`Administrateur`, `Enseignant`, `Etudiant`). Les entreprises sont
enregistrées via `EntrepriseRepository`, car `IEntrepriseService` appartient à l'étudiant C et
n'est pas encore disponible.

| Identifiant | Mot de passe | Rôle |
| --- | --- | --- |
| `admin` | `admin123` | Administrateur pédagogique (`Gestionnaire Amine`) |
| `mona` | `prof123` | Enseignante, Informatique |
| `hedi` | `prof123` | Enseignant, Réseaux et télécoms |
| `sami`, `lina`, `karim`, `nour`, `ines` | `etud123` | Étudiants (matricules `M001` à `M005`) |

| Stage | Étudiant | Encadrant | Entreprise | Année | Statut | Progression |
| --- | --- | --- | --- | --- | --- | --- |
| Développement d'une application web de gestion de stock | Sami | Mona | ACME Digital | 2025/2026 | `TERMINE` | 5/5 validées (100 %) |
| Refonte du portail intranet | Sami | Mona | TechnoSoft | 2026/2027 | `EN_COURS` | 2 validées + 1 soumise (40 %) |
| Application mobile de suivi des livraisons | Lina | Mona | MediNet | 2026/2027 | `EN_COURS` | 1 validée + 1 soumise (20 %) |
| Migration de la base de données vers le cloud | Karim | Hedi | ACME Digital | 2026/2027 | `EN_COURS` | 1 validée + 1 soumise (20 %) |
| Mise en place d'une solution de supervision réseau | Nour | Hedi | MediNet | 2026/2027 | `EN_ATTENTE` | 0/5 (0 %) |
| Site vitrine pour une association culturelle | Ines | Hedi | TechnoSoft | 2025/2026 | `TERMINE` | 5/5 validées (100 %) |
| Audit de sécurité d'une application web | Ines | Hedi | ACME Digital | 2026/2027 | `EN_ATTENTE` | 0/5 (0 %) |

Les étapes sont avancées en respectant les rôles : `soumettre` sous `ROLE_ETUDIANT`, puis
`valider` sous `ROLE_ENSEIGNANT`. Pour un étudiant qui a un historique, le stage ancien est
terminé **avant** de créer le stage courant, afin de respecter la règle « un seul stage
`EN_COURS` par étudiant ». Le stage courant de Sami reçoit en plus deux réunions, une
observation de Mona et un livrable déposé par Sami, pour que toutes les sections de la fiche
soient démontrables.

L'initialiseur est idempotent : si la table `personne` contient déjà des lignes (cas d'une
base conservée avec `ddl-auto=update`), il s'arrête immédiatement. Dans les tests,
`backend/src/test/resources/application.properties` fixe `app.init-data=false`. Ce fichier
reprend les propriétés du fichier principal, car un fichier `application.properties` placé
dans `src/test/resources` masque celui de `src/main/resources` sur le classpath de test ; il
faut donc les garder synchronisés. Les tests créent leurs propres comptes (`mona`, `hedi`,
`sami`...), qui entreraient sinon en conflit avec ceux du jeu de démonstration.
