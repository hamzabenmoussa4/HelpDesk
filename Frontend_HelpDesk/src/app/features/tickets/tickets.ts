import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { Categorie } from '../categories/models/categorie.model';
import { Materiel } from '../categories/models/materiel.model';
import { CategorieService } from '../categories/services/categorie.service';
import { MaterielService } from '../categories/services/materiel.service';
import { HistoriqueTicket, Priorite, StatutTicket, Ticket, TicketRequest } from './models/ticket.model';
import { TicketService } from './services/ticket.service';

@Component({
  selector: 'app-tickets',
  imports: [ReactiveFormsModule, DatePipe],
  templateUrl: './tickets.html',
  styleUrl: './tickets.css',
})
export class Tickets implements OnInit {
  private readonly builder = inject(FormBuilder);
  private readonly service = inject(TicketService);
  private readonly categorieService = inject(CategorieService);
  private readonly materielService = inject(MaterielService);
  private readonly auth = inject(AuthService);
  protected readonly estTechnicien = computed(() => this.auth.session()?.role === 'TECHNICIEN');
  protected readonly priorites: Priorite[] = ['BASSE', 'NORMALE', 'HAUTE', 'CRITIQUE'];
  protected readonly statuts: StatutTicket[] = ['NOUVEAU', 'EN_COURS', 'EN_ATTENTE', 'RESOLU', 'FERME'];
  protected readonly formulaire = this.builder.nonNullable.group({
    titre: ['', [Validators.required, Validators.maxLength(150)]],
    description: ['', Validators.required],
    priorite: ['NORMALE' as Priorite, Validators.required],
    categorieId: [0, Validators.min(1)],
    materielId: [0, Validators.min(1)],
  });
  protected readonly resolution = this.builder.nonNullable.group({ compteRendu: ['', Validators.maxLength(10000)] });
  protected readonly tickets = signal<Ticket[]>([]);
  protected readonly categories = signal<Categorie[]>([]);
  protected readonly materiels = signal<Materiel[]>([]);
  protected readonly techniciens = signal<{id:number;nomComplet:string}[]>([]);
  protected readonly ciblesSelectionnees = signal<number[]>([]);
  protected readonly cibleTous = signal(true);
  protected readonly historique = signal<HistoriqueTicket[]>([]);
  protected readonly ticketDetail = signal<Ticket | null>(null);
  protected readonly ticketResolution = signal<Ticket | null>(null);
  protected readonly partie = signal<'ouverts'|'resolus'>('ouverts');
  protected readonly filtreStatut = signal('TOUS');
  protected readonly ticketsAffiches = computed(() => this.tickets().filter(t =>
    this.partie() === 'resolus' ? t.statut === 'RESOLU' || t.statut === 'FERME' : t.statut !== 'RESOLU' && t.statut !== 'FERME'));
  protected readonly chargement = signal(true);
  protected readonly enregistrement = signal(false);
  protected readonly erreur = signal('');
  protected readonly message = signal('');
  protected readonly editionId = signal<number | null>(null);

  ngOnInit(): void {
    this.chargerTickets();
    if (!this.estTechnicien()) {
      this.categorieService.lister(true).subscribe({
        next: v => this.categories.set(v),
        error: (e: HttpErrorResponse) => this.erreur.set(this.messageErreur(e)),
      });
      this.service.techniciens().subscribe({
        next: v => this.techniciens.set(v),
        error: (e: HttpErrorResponse) => this.erreur.set(this.messageErreur(e)),
      });
    }
  }

  protected chargerTickets(): void {
    this.chargement.set(true);
    const filtre = this.filtreStatut();
    this.service.lister(filtre === 'TOUS' ? undefined : filtre as StatutTicket).subscribe({
      next: v => { this.tickets.set(v); this.chargement.set(false); },
      error: (e: HttpErrorResponse) => { this.erreur.set(this.messageErreur(e)); this.chargement.set(false); },
    });
  }
  protected changerFiltre(event: Event): void {
    this.filtreStatut.set((event.target as HTMLSelectElement).value);
    this.chargerTickets();
  }
  protected changerCategorie(event: Event): void {
    // Angular écrit une valeur interne dans les <option [ngValue]> ; la lire
    // via le contrôle réactif évite de convertir cette valeur interne en NaN.
    const id = this.formulaire.controls.categorieId.value;
    this.formulaire.controls.materielId.setValue(0);
    this.materiels.set([]);
    if (id > 0) this.materielService.lister(id).subscribe({
      next: v => this.materiels.set(v),
      error: (e: HttpErrorResponse) => this.erreur.set(this.messageErreur(e)),
    });
  }
  protected basculerSelection(): void {
    this.cibleTous.set(false);
    this.ciblesSelectionnees.set([]);
  }
  protected choisirTous(): void {
    this.cibleTous.set(true);
    this.ciblesSelectionnees.set([]);
  }
  protected choisirCible(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.ciblesSelectionnees.update(ids => input.checked
      ? [...new Set([...ids, Number(input.value)])]
      : ids.filter(id => id !== Number(input.value)));
  }
  protected ouvert(t: Ticket): boolean {
    return (t.statut === 'NOUVEAU' || t.statut === 'EN_ATTENTE') && t.technicienAssigneId === null;
  }
  protected peutModifier(t: Ticket): boolean { return !this.estTechnicien() && this.ouvert(t); }

  protected enregistrer(): void {
    if (this.estTechnicien()) return;
    if (this.formulaire.invalid) { this.formulaire.markAllAsTouched(); return; }
    const request: TicketRequest = {
      ...this.formulaire.getRawValue(),
      techniciensCiblesIds: this.cibleTous() ? [] : this.ciblesSelectionnees(),
    };
    const id = this.editionId();
    this.executer(id === null ? this.service.creer(request) : this.service.modifier(id, request),
      id === null ? 'Ticket créé.' : 'Ticket modifié.', () => this.annulerEdition());
  }
  protected editer(t: Ticket): void {
    this.editionId.set(t.id);
    this.formulaire.setValue({titre:t.titre,description:t.description,priorite:t.priorite,categorieId:t.categorieId,materielId:t.materielId ?? 0});
    this.cibleTous.set(t.techniciensCiblesIds.length === 0);
    this.ciblesSelectionnees.set(t.techniciensCiblesIds);
    this.materielService.lister(t.categorieId).subscribe({
      next: v => { this.materiels.set(v); this.formulaire.controls.materielId.setValue(t.materielId ?? 0); },
      error: e => this.erreur.set(this.messageErreur(e)),
    });
    this.message.set('');
    window.scrollTo({top:0,behavior:'smooth'});
  }
  protected annulerEdition(): void {
    this.editionId.set(null);
    this.formulaire.reset({titre:'',description:'',priorite:'NORMALE',categorieId:0,materielId:0});
    this.materiels.set([]);
    this.choisirTous();
  }
  protected accepter(t: Ticket): void { this.executer(this.service.accepter(t.id),'Ticket accepté et mis en cours.'); }
  protected refuser(t: Ticket): void {
    if (window.confirm('Refuser ce ticket ? Il restera disponible pour les techniciens ciblés.'))
      this.executer(this.service.refuser(t.id),'Ticket refusé.');
  }
  protected ouvrirResolution(t: Ticket): void {
    this.resolution.reset({compteRendu:''});
    this.erreur.set('');
    this.ticketResolution.set(t);
  }
  protected resoudre(): void {
    const t=this.ticketResolution();
    if (!t || this.resolution.invalid) return;
    this.executer(this.service.resoudre(t.id,this.resolution.controls.compteRendu.value),'Ticket résolu.',()=>this.ticketResolution.set(null));
  }
  protected ouvrirDetails(t: Ticket): void {
    this.ticketDetail.set(t);
    this.historique.set([]);
    this.service.historique(t.id).subscribe({
      next:v=>this.historique.set(v),
      error:e=>this.erreur.set(this.messageErreur(e)),
    });
  }
  protected supprimer(t: Ticket): void {
    if (window.confirm('Supprimer ce ticket ?')) this.executer(this.service.supprimer(t.id),'Ticket supprimé.');
  }
  private executer(op: Observable<unknown>, success: string, after?: () => void): void {
    this.erreur.set(''); this.message.set(''); this.enregistrement.set(true);
    op.subscribe({
      next:()=>{this.message.set(success);this.enregistrement.set(false);after?.();this.chargerTickets();},
      error:(e:HttpErrorResponse)=>{this.erreur.set(this.messageErreur(e));this.enregistrement.set(false);},
    });
  }
  protected libelleStatut(s: StatutTicket): string {
    return ({NOUVEAU:'Ouvert',EN_COURS:'En cours',EN_ATTENTE:'En attente',RESOLU:'Résolu',FERME:'Fermé'})[s];
  }
  private messageErreur(e: HttpErrorResponse): string {
    return e.error?.message || (e.status === 0 ? 'Backend inaccessible.' : `La requête a échoué (HTTP ${e.status}).`);
  }
}
