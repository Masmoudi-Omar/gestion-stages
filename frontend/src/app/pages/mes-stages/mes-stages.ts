import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { extraireMessage } from '../../core/api-error';
import { StageService } from '../../core/api/stage.service';
import { classeStatutStage, libelleStatutStage } from '../../core/libelles';
import { Stage, StatutStage } from '../../core/models';

@Component({
  selector: 'app-mes-stages',
  imports: [RouterLink, DatePipe],
  templateUrl: './mes-stages.html',
  styleUrl: './mes-stages.css',
})
export class MesStagesPage implements OnInit {
  private readonly stageService = inject(StageService);

  protected readonly stages = signal<Stage[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  protected readonly stageCourant = computed(
    () => this.stages().find((s) => s.statut === 'EN_COURS') ?? null,
  );
  protected readonly historique = computed(() =>
    this.stages().filter((s) => s.id !== this.stageCourant()?.id),
  );

  protected readonly libelleStatut = libelleStatutStage;
  protected readonly classeStatut = classeStatutStage;

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.stageService.mesStages().subscribe({
      next: (stages) => {
        this.stages.set(stages);
        this.chargement.set(false);
      },
      error: (err: unknown) => {
        this.erreur.set(extraireMessage(err, 'Impossible de charger vos stages.'));
        this.chargement.set(false);
      },
    });
  }

  protected classeRemplissage(statut: StatutStage): string {
    return statut === 'TERMINE' ? 'barre-remplissage termine' : 'barre-remplissage';
  }
}
