import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { extraireMessage } from '../../core/api-error';
import { EtapeService } from '../../core/api/etape.service';
import { LivrableService } from '../../core/api/livrable.service';
import { ObservationService } from '../../core/api/observation.service';
import { StageService } from '../../core/api/stage.service';
import {
  classeStatutEtape,
  classeStatutStage,
  libelleStatutEtape,
  libelleStatutStage,
} from '../../core/libelles';
import { Etape, Livrable, Observation, Stage } from '../../core/models';

@Component({
  selector: 'app-mon-stage',
  imports: [RouterLink, DatePipe],
  templateUrl: './mon-stage.html',
  styleUrl: './mon-stage.css',
})
export class MonStagePage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly stageService = inject(StageService);
  private readonly etapeService = inject(EtapeService);
  private readonly livrableService = inject(LivrableService);
  private readonly observationService = inject(ObservationService);

  protected readonly idStage = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly stage = signal<Stage | null>(null);
  protected readonly etapes = signal<Etape[]>([]);
  protected readonly livrables = signal<Livrable[]>([]);
  protected readonly observations = signal<Observation[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  protected readonly etapesValidees = computed(
    () => this.etapes().filter((e) => e.statut === 'VALIDEE').length,
  );

  protected readonly libelleStatutStage = libelleStatutStage;
  protected readonly classeStatutStage = classeStatutStage;
  protected readonly libelleStatutEtape = libelleStatutEtape;
  protected readonly classeStatutEtape = classeStatutEtape;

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
      livrables: this.livrableService.livrables(this.idStage),
      observations: this.observationService.observations(this.idStage),
    }).subscribe({
      next: ({ stage, etapes, livrables, observations }) => {
        this.stage.set(stage);
        this.etapes.set(etapes);
        this.livrables.set(livrables);
        this.observations.set(observations);
        this.chargement.set(false);
      },
      error: (err: unknown) => {
        this.erreur.set(extraireMessage(err, 'Impossible de charger ce stage.'));
        this.chargement.set(false);
      },
    });
  }
}
