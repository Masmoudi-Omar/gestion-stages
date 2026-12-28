// Interfaces TypeScript miroir champ pour champ des DTO Java (StageDTO, EtapeDTO, LivrableDTO, ObservationDTO).

export type StatutStage = 'EN_ATTENTE' | 'EN_COURS' | 'TERMINE' | 'ANNULE';
export type StatutEtape = 'EN_ATTENTE' | 'SOUMISE' | 'VALIDEE' | 'REJETEE';

export interface Stage {
  id: number;
  sujet: string;
  dateDebut: string;
  dateFin: string;
  statut: StatutStage;
  anneeUniversitaire: string | null;
  progression: number;
  entreprise: string | null;
  villeEntreprise: string | null;
  encadrant: string | null;
  etudiant: string | null;
}

export interface Etape {
  id: number;
  libelle: string;
  ordre: number;
  dateEcheance: string | null;
  statut: StatutEtape;
  dateValidation: string | null;
  stageId: number;
}

export interface Livrable {
  id: number;
  titre: string;
  description: string | null;
  lien: string;
  dateDepot: string | null;
  stageId: number;
}

/** Corps envoye a POST /api/livrables et PUT /api/livrables/{id}. */
export interface LivrableSaisie {
  titre: string;
  description: string | null;
  lien: string;
  stageId: number;
}

export interface Observation {
  id: number;
  contenu: string;
  type: string | null;
  dateCreation: string | null;
  auteur: string | null;
  stageId: number;
}

/** POST /api/auth/login */
export interface Identifiants {
  username: string;
  password: string;
}

/** Reponse de POST /api/auth/login */
export interface ReponseConnexion {
  token: string;
  username: string;
  roles: string[];
}

/** Format d'erreur unique de l'API : {"message": "...", "statut": 400} */
export interface ErreurApi {
  message?: string;
  statut?: number;
}
