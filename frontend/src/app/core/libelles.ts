import { StatutEtape, StatutStage } from './models';

export function libelleStatutStage(statut: StatutStage): string {
  switch (statut) {
    case 'EN_ATTENTE':
      return 'En attente';
    case 'EN_COURS':
      return 'En cours';
    case 'TERMINE':
      return 'Terminé';
    case 'ANNULE':
      return 'Annulé';
  }
}

export function classeStatutStage(statut: StatutStage): string {
  return `badge-${statut.toLowerCase().replace('_', '-')}`;
}

export function libelleStatutEtape(statut: StatutEtape): string {
  switch (statut) {
    case 'EN_ATTENTE':
      return 'En attente';
    case 'SOUMISE':
      return 'Soumise';
    case 'VALIDEE':
      return 'Validée';
    case 'REJETEE':
      return 'Rejetée';
  }
}

export function classeStatutEtape(statut: StatutEtape): string {
  return `badge-${statut.toLowerCase().replace('_', '-')}`;
}

export function texteEtatEtape(statut: StatutEtape): string {
  switch (statut) {
    case 'EN_ATTENTE':
      return 'Étape à réaliser, puis à soumettre pour validation.';
    case 'SOUMISE':
      return 'Soumise — en attente de la validation de votre encadrant.';
    case 'VALIDEE':
      return 'Étape validée par votre encadrant.';
    case 'REJETEE':
      return 'Étape rejetée — corrigez-la puis soumettez-la à nouveau.';
  }
}
