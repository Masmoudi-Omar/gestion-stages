# Chapitre 2 — Architecture logicielle et justification des choix

## 2.1 Vue d'ensemble

L'application comporte un seul backend Spring Boot, une seule base de données et deux
interfaces, destinées à des acteurs différents :

- **SSR (Thymeleaf)** : l'administrateur pédagogique et l'enseignant encadrant ;
- **CSR (Angular)** : l'étudiant stagiaire, dans une application séparée qui consomme l'API REST.

Conformément à la réponse du professeur, aucune fonctionnalité n'est développée deux fois.
Les deux interfaces partagent les mêmes services : une règle métier est écrite une seule fois.

![Architecture générale](diagrammes/architecture.png)

*Figure 2.1 — Architecture générale de l'application*

## 2.2 Organisation en couches

| Couche | Package | Responsabilité |
| --- | --- | --- |
| Présentation SSR | `controller`, `templates/` | Recevoir la requête, remplir le `Model`, choisir la vue |
| Présentation REST | `rest`, `dto` | Exposer les données en JSON |
| Métier | `service` | Appliquer les règles de gestion |
| Accès aux données | `repository` | Interroger la base, sans classe d'implémentation |
| Domaine | `model` | Décrire les entités, leurs relations et leurs contraintes |
| Transversal | `security`, `config` | Authentification, autorisations, configuration |

Chaque couche ne dépend que de celle du dessous. Un contrôleur dépend d'une **interface** de
service (`IUtilisateurService`), jamais de son implémentation : c'est le couplage faible de
l'atelier 02. L'équipe a ainsi pu travailler en parallèle à partir des interfaces.

Tous les packages sont placés sous `spring.stage`, le package de la classe principale. Spring
trouve donc les composants sans configuration supplémentaire.

Les DTO sont limités à l'API REST. Les formulaires Thymeleaf utilisent directement les
entités, comme dans les ateliers.

## 2.3 Choix du modèle de données

**`Stage` est l'entité centrale.** Étapes, livrables, réunions et observations s'y rattachent.
L'encadrant est lié au stage et non à l'étudiant : un étudiant conserve l'historique de
plusieurs stages, chacun pouvant avoir un encadrant différent.

**Héritage `SINGLE_TABLE` pour `Personne`.** Étudiants, enseignants et administrateurs ont en
commun une identité et un compte de connexion. Une seule table permet de retrouver n'importe
quel utilisateur par son `username`, sans jointure. En contrepartie, les colonnes propres à un
type (`matricule`, `departement`…) acceptent la valeur nulle en base : leur présence est
contrôlée par les contraintes de validation des entités.

**Cascades.** Supprimer un stage supprime son suivi, qui n'a pas de sens sans lui. À l'inverse,
la base refuse de supprimer une entreprise, un étudiant ou un enseignant encore lié à un stage.

**Statuts en énumérations.** Ils sont enregistrés sous forme de texte (`EnumType.STRING`) :
la base reste lisible, et ajouter une valeur ne décale pas les données existantes.

## 2.4 Deux interfaces, deux chaînes de sécurité

Les deux interfaces ne s'authentifient pas de la même façon. La configuration contient donc
deux chaînes de filtres (`SecurityFilterChain`) :

| | Chaîne 1 : API | Chaîne 2 : pages |
| --- | --- | --- |
| URL | `/api/**` | toutes les autres |
| Client | Angular | Navigateur |
| Authentification | Jeton JWT à chaque requête | Formulaire, puis session |
| État côté serveur | Aucun | Session HTTP |
| Protection CSRF | Désactivée | Active |
| Accès refusé | Réponse JSON 401 ou 403 | Page de login ou page 403 |
| Rôles | `ROLE_ETUDIANT` | `ROLE_ADMIN`, `ROLE_ENSEIGNANT` |

**Pourquoi ne pas utiliser une seule chaîne ?** Une page HTML doit rediriger un visiteur vers le
formulaire de login, alors qu'une application Angular attend un code 401 qu'elle peut traiter.
Une chaîne unique devrait gérer ces deux comportements à la fois.

**Pourquoi le CSRF diffère-t-il ?** Une attaque CSRF exploite le cookie de session, que le
navigateur envoie automatiquement. Les pages en ont un et sont donc protégées. Le jeton JWT est
ajouté explicitement par Angular à chaque requête : l'attaque ne s'applique pas.

**Trois niveaux de protection** se complètent :

1. l'**URL** : `/admin/**` est réservé à `ROLE_ADMIN` ;
2. la **méthode** : `@Secured` protège les services sensibles, quel que soit l'appelant ;
3. les **données** : le compte est relu en base à chaque appel de l'API. Un compte désactivé
   perd donc l'accès immédiatement, même si son jeton n'a pas expiré.

Les mots de passe sont hachés avec BCrypt. Aucune clé de signature JWT n'est enregistrée dans
Git : elle est fournie par une variable d'environnement ou, à défaut, générée au démarrage.

## 2.5 Choix techniques

| Choix | Justification |
| --- | --- |
| **Spring Boot 4.2.1** | Voir ci-dessous |
| **Java 21** | Version LTS |
| **PostgreSQL 18** | Choix de l'équipe : le sujet n'impose pas de base de données |
| **Angular** | Réponse du professeur : l'interface CSR est une application séparée |
| **BCrypt** | Les ateliers utilisent `NoOpPasswordEncoder` pour la démonstration ; des mots de passe en clair ne sont pas acceptables dans une application |
| **Proxy devant `/api`** | Le navigateur ne voit qu'une seule origine : aucune configuration CORS n'est nécessaire |

**Pourquoi Spring Boot 4 alors que les ateliers utilisent la version 3.5.5 ?** Le projet démarre
de zéro : il n'y a aucun code existant à migrer, et partir de la génération actuelle évite de
construire sur des fonctions déjà retirées. Les concepts des ateliers restent identiques ;
seule l'écriture change à certains endroits :

| Ateliers (Boot 3) | Projet (Boot 4) |
| --- | --- |
| `spring-boot-starter-web` | `spring-boot-starter-webmvc` |
| `spring-boot-starter-test` | un starter de test par technologie |
| `.authorizeRequests()`, `.and()` | `.authorizeHttpRequests()` et expressions lambda |
| `@EnableGlobalMethodSecurity` | `@EnableMethodSecurity` |
| `auth.jdbcAuthentication()` | un `UserDetailsService` qui lit l'entité `Personne` |

**Conséquences de PostgreSQL.** Les identifiants utilisent `GenerationType.IDENTITY`, équivalent
de l'auto-incrément de MySQL. La recherche par nom utilise `IgnoreCase`, car `LIKE` distingue les
majuscules des minuscules sous PostgreSQL.

## 2.6 Ce que nous avons choisi de ne pas ajouter

Lombok, MapStruct, Flyway et les profils Spring ne sont ni demandés par le sujet ni présentés
dans les ateliers. À l'échelle de ce projet, ils ajouteraient des outils à expliquer sans
répondre à un besoin réel.
