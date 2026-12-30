import {
  HttpErrorResponse,
  HttpInterceptorFn,
  HttpRequest,
  HttpResponse,
} from '@angular/common/http';
import { delay, of, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Etape,
  Identifiants,
  Livrable,
  LivrableSaisie,
  Observation,
  ReponseConnexion,
  Stage,
  StatutEtape,
} from '../models';

/**
 * Backend simule pour developper l'application Angular sans les controleurs REST.
 * Active uniquement quand environment.useMock vaut true (voir src/environments/).
 * Respecte le meme contrat que docs/api-contract.md : memes chemins, memes formes
 * JSON, memes codes HTTP et meme format d'erreur {"message": ..., "statut": ...}.
 */

interface CompteMock {
  password: string;
}

const COMPTES: Record<string, CompteMock> = {
  sami: { password: 'etud123' },
  lina: { password: 'etud123' },
  karim: { password: 'etud123' },
  nour: { password: 'etud123' },
  ines: { password: 'etud123' },
};

const LIBELLES_ETAPES = [
  'Cadrage du sujet et analyse des besoins',
  'Conception et modélisation',
  'Développement et implémentation',
  'Tests et validation',
  'Rédaction du rapport final et préparation de la soutenance',
];

let prochainIdEtape = 1;
let prochainIdLivrable = 1;
let prochainIdObservation = 1;

function creerEtapes(stageId: number, statuts: StatutEtape[]): Etape[] {
  return LIBELLES_ETAPES.map((libelle, index) => {
    const statut: StatutEtape = statuts[index] ?? 'EN_ATTENTE';
    return {
      id: prochainIdEtape++,
      libelle,
      ordre: index + 1,
      dateEcheance: null,
      statut,
      dateValidation: statut === 'VALIDEE' ? '2026-12-01' : null,
      stageId,
    };
  });
}

function aujourdhui(): string {
  return new Date().toISOString().slice(0, 10);
}

// ----- Etat en memoire (reinitialise au rechargement de la page) -----

const STAGES: Stage[] = [
  {
    id: 1,
    sujet: "Développement d'une application web de gestion de stock",
    dateDebut: '2025-09-15',
    dateFin: '2026-06-30',
    statut: 'TERMINE',
    anneeUniversitaire: '2025/2026',
    progression: 100,
    entreprise: 'ACME Digital',
    villeEntreprise: 'Tunis',
    encadrant: 'Mona Trabelsi',
    etudiant: 'Sami Ben Ali',
  },
  {
    id: 2,
    sujet: 'Refonte du portail intranet',
    dateDebut: '2026-09-14',
    dateFin: '2027-06-30',
    statut: 'EN_COURS',
    anneeUniversitaire: '2026/2027',
    progression: 40,
    entreprise: 'TechnoSoft',
    villeEntreprise: 'Sfax',
    encadrant: 'Mona Trabelsi',
    etudiant: 'Sami Ben Ali',
  },
  {
    id: 3,
    sujet: 'Application mobile de suivi des livraisons',
    dateDebut: '2026-09-14',
    dateFin: '2027-06-30',
    statut: 'EN_COURS',
    anneeUniversitaire: '2026/2027',
    progression: 20,
    entreprise: 'MediNet',
    villeEntreprise: 'Sousse',
    encadrant: 'Mona Trabelsi',
    etudiant: 'Lina Gharbi',
  },
  {
    id: 4,
    sujet: 'Migration de la base de données vers le cloud',
    dateDebut: '2026-09-14',
    dateFin: '2027-06-30',
    statut: 'EN_COURS',
    anneeUniversitaire: '2026/2027',
    progression: 20,
    entreprise: 'ACME Digital',
    villeEntreprise: 'Tunis',
    encadrant: 'Hedi Ayari',
    etudiant: 'Karim Bouazizi',
  },
  {
    id: 5,
    sujet: "Mise en place d'une solution de supervision réseau",
    dateDebut: '2026-09-14',
    dateFin: '2027-06-30',
    statut: 'EN_ATTENTE',
    anneeUniversitaire: '2026/2027',
    progression: 0,
    entreprise: 'MediNet',
    villeEntreprise: 'Sousse',
    encadrant: 'Hedi Ayari',
    etudiant: 'Nour Mejri',
  },
  {
    id: 6,
    sujet: "Site vitrine pour une association culturelle",
    dateDebut: '2025-09-15',
    dateFin: '2026-06-30',
    statut: 'TERMINE',
    anneeUniversitaire: '2025/2026',
    progression: 100,
    entreprise: 'TechnoSoft',
    villeEntreprise: 'Sfax',
    encadrant: 'Hedi Ayari',
    etudiant: 'Ines Khelifi',
  },
  {
    id: 7,
    sujet: "Audit de sécurité d'une application web",
    dateDebut: '2026-09-14',
    dateFin: '2027-06-30',
    statut: 'EN_ATTENTE',
    anneeUniversitaire: '2026/2027',
    progression: 0,
    entreprise: 'ACME Digital',
    villeEntreprise: 'Tunis',
    encadrant: 'Hedi Ayari',
    etudiant: 'Ines Khelifi',
  },
];

const PROPRIETAIRES = new Map<number, string>([
  [1, 'sami'],
  [2, 'sami'],
  [3, 'lina'],
  [4, 'karim'],
  [5, 'nour'],
  [6, 'ines'],
  [7, 'ines'],
]);

const ETAPES: Etape[] = [
  ...creerEtapes(1, ['VALIDEE', 'VALIDEE', 'VALIDEE', 'VALIDEE', 'VALIDEE']),
  ...creerEtapes(2, ['VALIDEE', 'VALIDEE', 'SOUMISE', 'EN_ATTENTE', 'EN_ATTENTE']),
  ...creerEtapes(3, ['VALIDEE', 'SOUMISE', 'EN_ATTENTE', 'EN_ATTENTE', 'EN_ATTENTE']),
  ...creerEtapes(4, ['VALIDEE', 'SOUMISE', 'EN_ATTENTE', 'EN_ATTENTE', 'EN_ATTENTE']),
  ...creerEtapes(5, []),
  ...creerEtapes(6, ['VALIDEE', 'VALIDEE', 'VALIDEE', 'VALIDEE', 'VALIDEE']),
  ...creerEtapes(7, []),
];

const LIVRABLES: Livrable[] = [
  {
    id: prochainIdLivrable++,
    titre: 'Cahier des charges',
    description: 'Première version du cahier des charges fonctionnel',
    lien: 'https://exemple.tn/cahier-des-charges',
    dateDepot: '2026-12-05',
    stageId: 2,
  },
];

const OBSERVATIONS: Observation[] = [
  {
    id: prochainIdObservation++,
    contenu:
      'Bon travail sur le cadrage. Poursuivre avec la maquette des écrans principaux.',
    type: 'recommandation',
    dateCreation: '2026-12-04',
    auteur: 'Mona Trabelsi',
    stageId: 2,
  },
];

// ----- Helpers -----

const DELAI_MS = 150;

function reponseMock<T>(corps: T, statut = 200) {
  return of(new HttpResponse<T>({ status: statut, body: corps })).pipe(delay(DELAI_MS));
}

function erreurMock(statut: number, message: string) {
  return throwError(
    () =>
      new HttpErrorResponse({
        status: statut,
        error: { message, statut },
      }),
  ).pipe(delay(DELAI_MS));
}

function utilisateurDuJeton(req: HttpRequest<unknown>): string | null {
  const entete = req.headers.get('Authorization');
  if (!entete || !entete.startsWith('Bearer mock-token.')) {
    return null;
  }
  const username = entete.slice('Bearer mock-token.'.length);
  return username in COMPTES ? username : null;
}

function recalculerStage(stage: Stage): void {
  const etapes = ETAPES.filter((e) => e.stageId === stage.id);
  const validees = etapes.filter((e) => e.statut === 'VALIDEE').length;
  stage.progression =
    etapes.length === 0 ? 0 : Math.round((validees * 100) / etapes.length);
  if (stage.statut === 'ANNULE') {
    return;
  }
  if (etapes.length > 0 && etapes.every((e) => e.statut === 'VALIDEE')) {
    stage.statut = 'TERMINE';
  } else if (etapes.some((e) => e.statut !== 'EN_ATTENTE')) {
    stage.statut = 'EN_COURS';
  } else {
    stage.statut = 'EN_ATTENTE';
  }
}

function validerLivrable(corps: LivrableSaisie | null): string | null {
  if (!corps) {
    return 'Le livrable est obligatoire';
  }
  const titre = corps.titre?.trim() ?? '';
  if (titre.length < 2 || titre.length > 100) {
    return 'Le titre doit contenir entre 2 et 100 caractères';
  }
  const lien = corps.lien?.trim() ?? '';
  if (!/^https?:\/\/.+/.test(lien)) {
    return 'Le lien doit commencer par http:// ou https://';
  }
  if (lien.length > 500) {
    return 'Le lien ne doit pas dépasser 500 caractères';
  }
  if ((corps.description ?? '').length > 500) {
    return 'La description ne doit pas dépasser 500 caractères';
  }
  return null;
}

function stageAccessible(
  idStage: number,
  username: string,
): { stage?: Stage; erreur?: ReturnType<typeof erreurMock> } {
  const stage = STAGES.find((s) => s.id === idStage);
  if (!stage) {
    return { erreur: erreurMock(404, 'Stage introuvable') };
  }
  if (PROPRIETAIRES.get(stage.id) !== username) {
    return { erreur: erreurMock(403, 'Accès refusé') };
  }
  return { stage };
}

// ----- Intercepteur -----

export const mockBackendInterceptor: HttpInterceptorFn = (req, next) => {
  if (!environment.useMock) {
    return next(req);
  }
  const chemin = req.url.split('?')[0];
  if (!chemin.startsWith(environment.apiUrl)) {
    return next(req);
  }
  const route = chemin.slice(environment.apiUrl.length);
  const methode = req.method.toUpperCase();

  // POST /api/auth/login
  if (route === '/auth/login' && methode === 'POST') {
    const corps = req.body as Identifiants | null;
    const username = corps?.username ?? '';
    const compte = COMPTES[username];
    if (!compte || compte.password !== corps?.password) {
      return erreurMock(401, 'Identifiants incorrects');
    }
    const reponse: ReponseConnexion = {
      token: `mock-token.${username}`,
      username,
      roles: ['ROLE_ETUDIANT'],
    };
    return reponseMock(reponse);
  }

  const username = utilisateurDuJeton(req);
  if (!username) {
    return erreurMock(401, 'Authentification requise');
  }

  // GET /api/stages
  if (route === '/stages' && methode === 'GET') {
    const stages = STAGES.filter((s) => PROPRIETAIRES.get(s.id) === username);
    return reponseMock(stages);
  }

  let match = route.match(/^\/stages\/(\d+)$/);
  if (match && methode === 'GET') {
    const acces = stageAccessible(Number(match[1]), username);
    return acces.erreur ?? reponseMock(acces.stage);
  }

  // GET /api/stages/{id}/etapes
  match = route.match(/^\/stages\/(\d+)\/etapes$/);
  if (match && methode === 'GET') {
    const acces = stageAccessible(Number(match[1]), username);
    if (acces.erreur) {
      return acces.erreur;
    }
    const etapes = ETAPES.filter((e) => e.stageId === acces.stage!.id).sort(
      (a, b) => a.ordre - b.ordre,
    );
    return reponseMock(etapes);
  }

  // PUT /api/etapes/{id}/soumettre
  match = route.match(/^\/etapes\/(\d+)\/soumettre$/);
  if (match && methode === 'PUT') {
    const idEtape = Number(match[1]);
    const etape = ETAPES.find((e) => e.id === idEtape);
    if (!etape) {
      return erreurMock(404, 'Étape introuvable');
    }
    const acces = stageAccessible(etape.stageId, username);
    if (acces.erreur) {
      return acces.erreur;
    }
    const stage = acces.stage!;
    if (stage.statut === 'TERMINE' || stage.statut === 'ANNULE') {
      return erreurMock(409, 'Ce stage est clos : aucune étape ne peut être modifiée');
    }
    if (etape.statut !== 'EN_ATTENTE' && etape.statut !== 'REJETEE') {
      return erreurMock(
        409,
        'Une étape ne peut être soumise que si elle est EN_ATTENTE ou REJETEE',
      );
    }
    etape.statut = 'SOUMISE';
    etape.dateValidation = null;
    recalculerStage(stage);
    return reponseMock({ ...etape });
  }

  // GET /api/stages/{id}/livrables
  match = route.match(/^\/stages\/(\d+)\/livrables$/);
  if (match && methode === 'GET') {
    const acces = stageAccessible(Number(match[1]), username);
    if (acces.erreur) {
      return acces.erreur;
    }
    const livrables = LIVRABLES.filter((l) => l.stageId === acces.stage!.id).sort(
      (a, b) => (b.dateDepot ?? '').localeCompare(a.dateDepot ?? ''),
    );
    return reponseMock(livrables);
  }

  // POST /api/livrables
  if (route === '/livrables' && methode === 'POST') {
    const corps = req.body as LivrableSaisie | null;
    const message = validerLivrable(corps);
    if (message) {
      return erreurMock(400, message);
    }
    const acces = stageAccessible(corps!.stageId, username);
    if (acces.erreur) {
      return acces.erreur;
    }
    const livrable: Livrable = {
      id: prochainIdLivrable++,
      titre: corps!.titre.trim(),
      description: corps!.description?.trim() || null,
      lien: corps!.lien.trim(),
      dateDepot: aujourdhui(),
      stageId: corps!.stageId,
    };
    LIVRABLES.unshift(livrable);
    return reponseMock({ ...livrable }, 201);
  }

  // PUT /api/livrables/{id}
  match = route.match(/^\/livrables\/(\d+)$/);
  if (match && methode === 'PUT') {
    const idLivrable = Number(match[1]);
    const livrable = LIVRABLES.find((l) => l.id === idLivrable);
    if (!livrable) {
      return erreurMock(404, 'Livrable introuvable');
    }
    const acces = stageAccessible(livrable.stageId, username);
    if (acces.erreur) {
      return acces.erreur;
    }
    const corps = req.body as LivrableSaisie | null;
    const message = validerLivrable(corps);
    if (message) {
      return erreurMock(400, message);
    }
    livrable.titre = corps!.titre.trim();
    livrable.description = corps!.description?.trim() || null;
    livrable.lien = corps!.lien.trim();
    return reponseMock({ ...livrable });
  }

  // DELETE /api/livrables/{id}
  if (match && methode === 'DELETE') {
    const idLivrable = Number(match[1]);
    const index = LIVRABLES.findIndex((l) => l.id === idLivrable);
    if (index === -1) {
      return erreurMock(404, 'Livrable introuvable');
    }
    const acces = stageAccessible(LIVRABLES[index].stageId, username);
    if (acces.erreur) {
      return acces.erreur;
    }
    LIVRABLES.splice(index, 1);
    return reponseMock(null, 204);
  }

  // GET /api/stages/{id}/observations
  match = route.match(/^\/stages\/(\d+)\/observations$/);
  if (match && methode === 'GET') {
    const acces = stageAccessible(Number(match[1]), username);
    if (acces.erreur) {
      return acces.erreur;
    }
    const observations = OBSERVATIONS.filter(
      (o) => o.stageId === acces.stage!.id,
    ).sort((a, b) => (b.dateCreation ?? '').localeCompare(a.dateCreation ?? ''));
    return reponseMock(observations);
  }

  return next(req);
};
