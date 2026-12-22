import { inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { CompteDemo, SessionConnectee } from '../models/session-utilisateur.model';

/** Comptes fictifs uniquement destinés à tester les trois rôles de l'interface. */
export const COMPTES_DEMO: readonly CompteDemo[] = [
  {
    nomComplet: 'Salma Benali',
    role: 'UTILISATEUR',
    email: 'demandeur@helpdesk.local',
    motDePasse: 'Demandeur123!',
  },
  {
    nomComplet: 'Yassine El Mansouri',
    role: 'TECHNICIEN',
    email: 'technicien@helpdesk.local',
    motDePasse: 'Technicien123!',
  },
  {
    nomComplet: 'Imane Berrada',
    role: 'ADMINISTRATEUR',
    email: 'admin@helpdesk.local',
    motDePasse: 'Admin123!',
  },
];

/** Gère les sessions de démonstration délivrées par le serveur. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly cleSession = 'helpdesk-demo-session';
  private readonly http = inject(HttpClient);

  /** Signal observé par le menu et le tableau de bord. */
  readonly session = signal<SessionConnectee | null>(this.lireSession());

  async connecter(email: string, motDePasse: string, resterConnecte = false): Promise<boolean> {
    let session: SessionConnectee;
    try {
      session = await firstValueFrom(this.http.post<SessionConnectee>('/api/session', { email, motDePasse, resterConnecte }));
    } catch {
      return false;
    }
    sessionStorage.removeItem(this.cleSession);
    localStorage.removeItem(this.cleSession);
    const stockage = resterConnecte ? localStorage : sessionStorage;
    stockage.setItem(this.cleSession, JSON.stringify(session));
    this.session.set(session);
    return true;
  }

  /** Ferme la session temporaire du navigateur. */
  deconnecter(): void {
    if (this.session()?.token) this.http.delete('/api/session').subscribe({ error: () => undefined });
    this.effacerSession();
  }

  effacerSession(): void {
    sessionStorage.removeItem(this.cleSession);
    localStorage.removeItem(this.cleSession);
    this.session.set(null);
  }

  /** Recharge une session de démonstration après un rafraîchissement de page. */
  private lireSession(): SessionConnectee | null {
    try {
      const donnee =
        sessionStorage.getItem(this.cleSession) ?? localStorage.getItem(this.cleSession);
      const session = donnee ? JSON.parse(donnee) as SessionConnectee : null;
      return session?.token ? session : null;
    } catch {
      return null;
    }
  }
}
