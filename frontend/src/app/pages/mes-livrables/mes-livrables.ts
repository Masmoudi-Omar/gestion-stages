import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { extraireMessage } from '../../core/api-error';
import { LivrableService } from '../../core/api/livrable.service';
import { StageService } from '../../core/api/stage.service';
import { Livrable, LivrableSaisie, Stage } from '../../core/models';

@Component({
  selector: 'app-mes-livrables',
  imports: [RouterLink, DatePipe, ReactiveFormsModule],
  templateUrl: './mes-livrables.html',
  styleUrl: './mes-livrables.css',
})
export class MesLivrablesPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);
  private readonly stageService = inject(StageService);
  private readonly livrableService = inject(LivrableService);

  protected readonly idStage = Number(this.route.snapshot.paramMap.get('id'));

  protected readonly stage = signal<Stage | null>(null);
  protected readonly livrables = signal<Livrable[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly erreurAction = signal<string | null>(null);
  protected readonly message = signal<string | null>(null);
  protected readonly enregistrement = signal(false);
  protected readonly suppressionId = signal<number | null>(null);
  protected readonly livrableEnEdition = signal<Livrable | null>(null);

  protected readonly formulaire = this.fb.nonNullable.group({
    titre: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    lien: [
      '',
      [Validators.required, Validators.pattern(/^https?:\/\/.+/), Validators.maxLength(500)],
    ],
    description: ['', [Validators.maxLength(500)]],
  });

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
      livrables: this.livrableService.livrables(this.idStage),
    }).subscribe({
      next: ({ stage, livrables }) => {
        this.stage.set(stage);
        this.livrables.set(livrables);
        this.chargement.set(false);
      },
      error: (err: unknown) => {
        this.erreur.set(extraireMessage(err, 'Impossible de charger les livrables.'));
        this.chargement.set(false);
      },
    });
  }

  protected commencerEdition(livrable: Livrable): void {
    this.livrableEnEdition.set(livrable);
    this.message.set(null);
    this.erreurAction.set(null);
    this.formulaire.patchValue({
      titre: livrable.titre,
      lien: livrable.lien,
      description: livrable.description ?? '',
    });
    this.formulaire.markAsUntouched();
  }

  protected annulerEdition(): void {
    this.livrableEnEdition.set(null);
    this.formulaire.reset({ titre: '', lien: '', description: '' });
    this.formulaire.markAsUntouched();
  }

  protected soumettre(): void {
    if (this.enregistrement()) {
      return;
    }
    this.message.set(null);
    this.erreurAction.set(null);
    this.formulaire.markAllAsTouched();
    if (this.formulaire.invalid) {
      return;
    }

    const valeurs = this.formulaire.getRawValue();
    const saisie: LivrableSaisie = {
      titre: valeurs.titre.trim(),
      lien: valeurs.lien.trim(),
      description: valeurs.description.trim() === '' ? null : valeurs.description.trim(),
      stageId: this.idStage,
    };

    this.enregistrement.set(true);
    const enEdition = this.livrableEnEdition();

    if (enEdition) {
      this.livrableService.modifier(enEdition.id, saisie).subscribe({
        next: (maj) => {
          this.livrables.update((liste) => liste.map((l) => (l.id === maj.id ? maj : l)));
          this.enregistrement.set(false);
          this.annulerEdition();
          this.message.set('Le livrable a été modifié.');
        },
        error: (err: unknown) => {
          this.enregistrement.set(false);
          this.erreurAction.set(extraireMessage(err, 'Impossible de modifier le livrable.'));
        },
      });
    } else {
      this.livrableService.ajouter(saisie).subscribe({
        next: (cree) => {
          this.livrables.update((liste) => [cree, ...liste]);
          this.enregistrement.set(false);
          this.formulaire.reset({ titre: '', lien: '', description: '' });
          this.formulaire.markAsUntouched();
          this.message.set('Le livrable a été ajouté.');
        },
        error: (err: unknown) => {
          this.enregistrement.set(false);
          this.erreurAction.set(extraireMessage(err, "Impossible d'ajouter le livrable."));
        },
      });
    }
  }

  protected supprimer(livrable: Livrable): void {
    if (this.suppressionId() !== null) {
      return;
    }
    if (!window.confirm(`Supprimer le livrable « ${livrable.titre} » ?`)) {
      return;
    }
    this.message.set(null);
    this.erreurAction.set(null);
    this.suppressionId.set(livrable.id);
    this.livrableService.supprimer(livrable.id).subscribe({
      next: () => {
        this.livrables.update((liste) => liste.filter((l) => l.id !== livrable.id));
        if (this.livrableEnEdition()?.id === livrable.id) {
          this.annulerEdition();
        }
        this.suppressionId.set(null);
        this.message.set('Le livrable a été supprimé.');
      },
      error: (err: unknown) => {
        this.suppressionId.set(null);
        this.erreurAction.set(extraireMessage(err, 'Impossible de supprimer le livrable.'));
      },
    });
  }
}
