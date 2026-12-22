import { Component, computed, ElementRef, HostListener, inject, signal, ViewChild } from '@angular/core';
import { DatePipe, registerLocaleData } from '@angular/common';
import localeFr from '@angular/common/locales/fr';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { catchError, filter, interval, map, of, startWith, switchMap, timer } from 'rxjs';
import { AuthService } from './core/services/auth.service';
import { TicketService } from './features/tickets/services/ticket.service';

registerLocaleData(localeFr);

/** Composant racine : cadre commun et emplacement de la page active. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, DatePipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  @ViewChild('profileArea') private profileArea?: ElementRef<HTMLElement>;
  /** Le routeur donne accès à l'URL courante sans stocker une seconde copie. */
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly ticketService = inject(TicketService);
  protected readonly session = this.auth.session;
  protected readonly estAdministrateur = computed(() => this.session()?.role === 'ADMINISTRATEUR');
  protected readonly peutCreerTicket = computed(() => !!this.session() && this.session()?.role !== 'TECHNICIEN');
  protected readonly now = toSignal(interval(30_000).pipe(startWith(0), map(() => new Date())), { initialValue: new Date() });
  protected readonly weather = signal('Météo locale');
  protected readonly weatherBusy = signal(false);
  protected readonly profileOpen = signal(false);
  protected readonly notifications = signal(0);
  protected readonly roleAffiche = computed(() => {
    const role = this.session()?.role;
    if (role === 'UTILISATEUR') return 'Utilisateur';
    if (role === 'TECHNICIEN') return 'Technicien';
    if (role === 'ADMINISTRATEUR') return 'Administrateur';
    return 'Membre de l’équipe';
  });
  protected readonly searchTerm = signal('');
  constructor() {
    toObservable(this.session).pipe(
      switchMap(session => session
        ? timer(0, 20000).pipe(switchMap(() => this.ticketService.notificationCount().pipe(catchError(() => of(0)))))
        : of(0)),
    ).subscribe(count => this.notifications.set(count));
  }
  private readonly searchItems = [
    { label: 'Vue générale', path: '/dashboard', terms: 'accueil tableau bord synthèse vue générale' },
    { label: 'Tickets & alertes', path: '/tickets', terms: 'ticket demande incident alerte support' },
    { label: 'Catégories', path: '/categories', terms: 'catégorie domaine type' },
    { label: 'Utilisateurs', path: '/utilisateurs', terms: 'utilisateur équipe compte technicien' },
  ];
  protected readonly searchResults = computed(() => {
    const term = this.searchTerm().trim().toLocaleLowerCase('fr');
    if (!term) return [];
    return this.searchItems.filter((item) =>
      (item.path !== '/utilisateurs' || this.estAdministrateur()) &&
      `${item.label} ${item.terms}`.toLocaleLowerCase('fr').includes(term));
  });

  protected basculerProfil(): void {
    this.profileOpen.update((ouvert) => !ouvert);
  }

  @HostListener('document:click', ['$event'])
  protected fermerProfilEnDehors(event: Event): void {
    if (!this.profileArea?.nativeElement.contains(event.target as Node)) this.profileOpen.set(false);
  }

  protected updateSearch(event: Event): void {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }

  protected rechercheRapide(): void {
    const resultat = this.searchResults()[0];
    if (resultat) {
      this.searchTerm.set('');
      void this.router.navigateByUrl(resultat.path);
    }
  }

  /** Demande la position seulement après activation explicite, puis consulte Open-Meteo. */
  protected chargerMeteo(): void {
    if (!navigator.geolocation || this.weatherBusy()) return;
    this.weatherBusy.set(true);
    this.weather.set('Localisation…');
    navigator.geolocation.getCurrentPosition(async ({ coords }) => {
      try {
        const query = new URLSearchParams({ latitude: String(coords.latitude), longitude: String(coords.longitude), current: 'temperature_2m,weather_code', timezone: 'auto' });
        const response = await fetch(`https://api.open-meteo.com/v1/forecast?${query}`);
        if (!response.ok) throw new Error('Météo indisponible');
        const data = await response.json();
        const descriptions: Record<number, string> = { 0: 'Ciel dégagé', 1: 'Peu nuageux', 2: 'Partiellement nuageux', 3: 'Nuageux', 45: 'Brouillard', 48: 'Brouillard', 51: 'Bruine', 53: 'Bruine', 55: 'Bruine', 61: 'Pluie', 63: 'Pluie', 65: 'Pluie', 71: 'Neige', 73: 'Neige', 75: 'Neige', 80: 'Averses', 81: 'Averses', 82: 'Averses', 95: 'Orage' };
        this.weather.set(`${Math.round(data.current.temperature_2m)}° · ${descriptions[data.current.weather_code] ?? 'Conditions actuelles'}`);
      } catch { this.weather.set('Météo indisponible'); }
      finally { this.weatherBusy.set(false); }
    }, () => { this.weather.set('Position non autorisée'); this.weatherBusy.set(false); }, { timeout: 10000, maximumAge: 300000 });
  }

  /** Ferme la session avant de renvoyer l'utilisateur à l'écran login. */
  protected deconnecter(): void {
    this.auth.deconnecter();
    void this.router.navigateByUrl('/login');
  }

  /** Signal de l'URL active, mis à jour après chaque navigation Angular. */
  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd),
      map((event) => event.urlAfterRedirects),
    ),
    { initialValue: this.router.url },
  );

  /** Autorise l'écran de connexion à masquer la navigation principale. */
  protected readonly estPageLogin = computed(() => this.currentUrl().split('?')[0] === '/login');
  protected readonly estPageDashboard = computed(() => this.currentUrl().split('?')[0] === '/dashboard');

  /** Calcule le titre à afficher à partir du chemin courant. */
  protected readonly pageTitle = computed(() => this.titrePour(this.currentUrl()));

  /** Convertit le chemin courant en titre affichable dans la barre supérieure. */
  private titrePour(url: string): string {
    const chemin = url.split('?')[0];
    if (chemin.startsWith('/tickets')) return 'Tickets';
    if (chemin.startsWith('/categories')) return 'Catégories';
    if (chemin.startsWith('/utilisateurs')) return 'Utilisateurs';
    if (chemin.startsWith('/login')) return 'Connexion';
    return 'Tableau de bord';
  }
}
