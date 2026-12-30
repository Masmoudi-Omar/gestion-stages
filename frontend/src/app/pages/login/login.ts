import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { extraireMessage } from '../../core/api-error';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly formulaire = this.fb.nonNullable.group({
    username: ['', [Validators.required]],
    password: ['', [Validators.required]],
  });
  protected readonly envoye = signal(false);
  protected readonly enCours = signal(false);
  protected readonly erreur = signal<string | null>(null);

  constructor() {
    if (this.auth.estConnecte()) {
      void this.router.navigateByUrl('/mes-stages');
    }
  }

  protected soumettre(): void {
    this.envoye.set(true);
    this.erreur.set(null);
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.enCours.set(true);
    this.auth.connexion(this.formulaire.getRawValue()).subscribe({
      next: (reponse) => {
        this.enCours.set(false);
        if (!reponse.roles.includes('ROLE_ETUDIANT')) {
          this.auth.viderSession();
          this.erreur.set('Cet espace est réservé aux étudiants stagiaires.');
          return;
        }
        const retour = this.route.snapshot.queryParamMap.get('retour');
        const destination = retour && retour.startsWith('/') && !retour.startsWith('//')
          ? retour
          : '/mes-stages';
        void this.router.navigateByUrl(destination);
      },
      error: (err: unknown) => {
        this.enCours.set(false);
        this.erreur.set(extraireMessage(err, 'Identifiants incorrects.'));
      },
    });
  }
}
