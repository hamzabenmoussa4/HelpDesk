import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { HealthResponse } from '../../core/models/health-response.model';
import { HealthService } from '../../core/services/health.service';
import { AuthService } from '../../core/services/auth.service';
import { RouterLink } from '@angular/router';
import { Ticket } from '../tickets/models/ticket.model';
import { TicketService } from '../tickets/services/ticket.service';
import { CategorieService } from '../categories/services/categorie.service';

/** Première page : vérifie la communication entre Angular et Spring Boot. */
@Component({
  selector: 'app-dashboard',
  imports: [RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard implements OnInit {
  private readonly healthService = inject(HealthService);
  private readonly authService = inject(AuthService);
  private readonly ticketService = inject(TicketService);
  private readonly categorieService = inject(CategorieService);

  /** Session sélectionnée sur la page de connexion de démonstration. */
  protected readonly utilisateur = this.authService.session;
  protected readonly estAdministrateur = () => this.utilisateur()?.role === 'ADMINISTRATEUR';

  /** Signals : Angular rafraîchit la vue quand ces valeurs changent. */
  protected readonly enChargement = signal(true);
  protected readonly resultat = signal<HealthResponse | null>(null);
  protected readonly erreur = signal('');
  protected readonly categoriesActives = signal(0);
  protected readonly totalDemandes = signal(0);
  protected readonly ticketsOuverts = signal(0);
  protected readonly ticketsEnCours = signal(0);
  protected readonly ticketsResolus = signal(0);

  /** Le contrôle s'exécute quand Angular crée la page. */
  ngOnInit(): void {
    this.chargerIndicateurs();
    this.healthService.verifierApi().subscribe({
      next: (reponse) => {
        this.resultat.set(reponse);
        this.enChargement.set(false);
      },
      error: (erreur: HttpErrorResponse) => {
        this.erreur.set(
          erreur.status === 0
            ? 'Le backend est inaccessible. Vérifie qu’il fonctionne sur le port 8081.'
            : `L’API n’est pas joignable (HTTP ${erreur.status}). Vérifie que le backend écoute sur le port 8081 et que PostgreSQL est disponible.`,
        );
        this.enChargement.set(false);
      },
    });
  }

  private chargerIndicateurs(): void {
    this.ticketService.lister().subscribe({
      next: (tickets) => {
        this.totalDemandes.set(tickets.length);
        this.ticketsOuverts.set(tickets.filter((ticket) => ticket.statut === 'NOUVEAU' || ticket.statut === 'EN_ATTENTE').length);
        this.ticketsEnCours.set(tickets.filter((ticket) => ticket.statut === 'EN_COURS').length);
        this.ticketsResolus.set(tickets.filter((ticket) => ticket.statut === 'RESOLU' || ticket.statut === 'FERME').length);
      },
      error: () => undefined,
    });
    this.categorieService.lister(true).subscribe({
      next: (categories) => this.categoriesActives.set(categories.length),
      error: () => undefined,
    });
  }
}
