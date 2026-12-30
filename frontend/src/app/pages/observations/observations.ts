import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { extraireMessage } from '../../core/api-error';
import { ObservationService } from '../../core/api/observation.service';
import { StageService } from '../../core/api/stage.service';
import { Observation, Stage } from '../../core/models';

@Component({
  selector: 'app-observations',
  imports: [RouterLink, DatePipe],
  templateUrl: './observations.html',
  styleUrl: './observations.css',
})
export class ObservationsPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly stageService = inject(StageService);
  private readonly observationService = inject(ObservationService);

  protected readonly idStage = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly stage = signal<Stage | null>(null);
  protected readonly observations = signal<Observation[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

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
      observations: this.observationService.observations(this.idStage),
    }).subscribe({
      next: ({ stage, observations }) => {
        this.stage.set(stage);
        this.observations.set(observations);
        this.chargement.set(false);
      },
      error: (err: unknown) => {
        this.erreur.set(extraireMessage(err, 'Impossible de charger les observations.'));
        this.chargement.set(false);
      },
    });
  }
}
