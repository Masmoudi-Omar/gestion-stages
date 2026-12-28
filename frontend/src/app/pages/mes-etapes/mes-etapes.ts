import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { extraireMessage } from '../../core/api-error';
import { EtapeService } from '../../core/api/etape.service';
import { StageService } from '../../core/api/stage.service';
import {
  classeStatutEtape,
  libelleStatutEtape,
  texteEtatEtape,
} from '../../core/libelles';
import { Etape, Stage } from '../../core/models';

@Component({
  selector: 'app-mes-etapes',
  imports: [RouterLink, DatePipe],
  templateUrl: './mes-etapes.html',
  styleUrl: './mes-etapes.css',
})
export class MesEtapesPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly stageService = inject(StageService);
  private readonly etapeService = inject(EtapeService);

  protected readonly idStage = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly stage = signal<Stage | null>(null);
  protected readonly etapes = signal<Etape[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly erreurAction = signal<string | null>(null);
  protected readonly message = signal<string | null>(null);
  protected readonly enCoursId = signal<number | null>(null);

  protected readonly stageClos = computed(() => {
    const s = this.stage();
    return s !== null && (s.statut === 'TERMINE' || s.statut === 'ANNULE');
  });

  protected readonly libelleStatut = libelleStatutEtape;
  protected readonly classeStatut = classeStatutEtape;
  protected readonly texteEtat = texteEtatEtape;

  ngOnInit(): void {
    if (!Number.isInteger(this.idStage) || this.idStage <= 0) {
      this.erreur.set('Stage introuvable.');
      this.chargement.set(false);
      return;
    }
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    forkJoin({
      stage: this.stageService.stage(this.idStage),
      etapes: this.etapeService.etapes(this.idStage),
    }).subscribe({
      next: ({ stage, etapes }) => {
        this.stage.set(stage);
        this.etapes.set(etapes);
        this.chargement.set(false);
      },
      error: (err: unknown) => {
        this.erreur.set(extraireMessage(err, 'Impossible de charger les étapes.'));
        this.chargement.set(false);
      },
    });
  }

  protected peutSoumettre(etape: Etape): boolean {
    if (this.stageClos()) {
      return false;
    }
    return etape.statut === 'EN_ATTENTE' || etape.statut === 'REJETEE';
  }

  protected soumettre(etape: Etape): void {
    if (this.enCoursId() !== null) {
      return;
    }
    this.enCoursId.set(etape.id);
    this.message.set(null);
    this.erreurAction.set(null);

    this.etapeService.soumettre(etape.id).subscribe({
      next: (miseAJour) => {
        this.etapes.update((liste) =>
          liste.map((e) => (e.id === miseAJour.id ? miseAJour : e)),
        );
        this.enCoursId.set(null);
        this.message.set(`L'étape « ${miseAJour.libelle} » a été soumise pour validation.`);
        this.rafraichirStage();
      },
      error: (err: unknown) => {
        this.enCoursId.set(null);
        this.erreurAction.set(extraireMessage(err, "Impossible de soumettre l'étape."));
      },
    });
  }

  private rafraichirStage(): void {
    this.stageService.stage(this.idStage).subscribe({
      next: (stage) => this.stage.set(stage),
    });
  }
}
