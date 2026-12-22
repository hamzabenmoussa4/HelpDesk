import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Categorie, CategorieRequest } from './models/categorie.model';
import { CategorieService } from './services/categorie.service';
import { Materiel, MaterielRequest } from './models/materiel.model';
import { MaterielService } from './services/materiel.service';

/** Page de gestion : liste, crée, modifie et supprime les catégories. */
@Component({
  selector: 'app-categories',
  imports: [ReactiveFormsModule],
  templateUrl: './categories.html',
  styleUrl: './categories.css',
})
export class Categories implements OnInit {
  private readonly formulaireBuilder = inject(FormBuilder);
  private readonly categorieService = inject(CategorieService);
  private readonly materielService = inject(MaterielService);
  protected readonly formulaireMateriel = this.formulaireBuilder.nonNullable.group({
    nom: ['', [Validators.required, Validators.maxLength(120)]],
    description: ['', Validators.maxLength(500)],
    ficheTechnique: ['', Validators.maxLength(10000)],
  });
  protected readonly materielEnEdition = signal<number | null>(null);
  protected readonly categorieMateriels = signal<Categorie | null>(null);
  protected readonly materiels = signal<Materiel[]>([]);
  protected readonly materielImageApercu = signal<string | null>(null);
  protected readonly erreurMateriel = signal('');
  protected readonly materielEnregistrement = signal(false);
  protected readonly revisionMateriels = signal(0);
  private materielImageData: string | undefined;

  /** Le formulaire réactif garde les champs et leurs règles de validation. */
  protected readonly formulaire = this.formulaireBuilder.nonNullable.group({
    nom: ['', [Validators.required, Validators.maxLength(100)]],
    description: ['', [Validators.maxLength(500)]],
    active: [true],
  });

  /** Signaux utilisés par le template pour afficher l'état courant de la page. */
  protected readonly categories = signal<Categorie[]>([]);
  protected readonly chargement = signal(true);
  protected readonly enregistrement = signal(false);
  protected readonly erreur = signal('');
  protected readonly message = signal('');
  protected readonly identifiantEnEdition = signal<number | null>(null);
  protected readonly filtre = signal<'toutes' | 'actives' | 'inactives'>('toutes');
  protected readonly apercuImage = signal<string | null>(null);
  protected readonly erreurImage = signal('');
  protected readonly lectureImage = signal(false);
  protected readonly revisionImages = signal(0);
  private imageDataUrl: string | undefined;
  private supprimerImage = false;
  private lectureId = 0;

  protected choisirImage(event: Event): void {
    const input = event.target as HTMLInputElement;
    const fichier = input.files?.[0];
    input.value = '';
    if (!fichier) return;
    this.erreurImage.set('');
    if (!['image/png', 'image/jpeg', 'image/webp'].includes(fichier.type) || fichier.size > 2 * 1024 * 1024) {
      this.erreurImage.set('Choisissez une image PNG, JPEG ou WebP de 2 Mo maximum.');
      return;
    }
    const id = ++this.lectureId;
    const lecteur = new FileReader();
    this.lectureImage.set(true);
    lecteur.onload = () => {
      if (id !== this.lectureId) return;
      if (typeof lecteur.result === 'string') {
        this.imageDataUrl = lecteur.result;
        this.supprimerImage = false;
        this.apercuImage.set(lecteur.result);
      }
      this.lectureImage.set(false);
    };
    lecteur.onerror = () => {
      if (id !== this.lectureId) return;
      this.lectureImage.set(false);
      this.erreurImage.set('Impossible de lire cette image.');
    };
    lecteur.readAsDataURL(fichier);
  }

  protected retirerImage(): void {
    ++this.lectureId;
    this.lectureImage.set(false);
    this.imageDataUrl = undefined;
    this.supprimerImage = true;
    this.apercuImage.set(null);
    this.erreurImage.set('');
  }

  protected urlImage(categorie: Categorie): string {
    const url = categorie.imageUrl || '/images/categories/generique.svg';
    return url.startsWith('/api/') ? `${url}?v=${this.revisionImages()}` : url;
  }

  protected gererMateriels(categorie: Categorie): void {
    this.categorieMateriels.set(categorie);
    this.annulerEditionMateriel();
    this.materielImageApercu.set(null);
    this.erreurMateriel.set('');
    this.chargerMateriels();
    window.setTimeout(() => document.getElementById('materiels-categorie')?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 0);
  }

  protected fermerMateriels(): void { this.categorieMateriels.set(null); }

  private chargerMateriels(): void {
    const c = this.categorieMateriels();
    if (c) this.materielService.lister(c.id).subscribe({
      next: v => this.materiels.set(v),
      error: e => this.erreurMateriel.set(this.messageErreur(e)),
    });
  }

  protected choisirImageMateriel(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type) || file.size > 2 * 1024 * 1024) {
      this.erreurMateriel.set('Choisissez une image PNG, JPEG ou WebP de 2 Mo maximum.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        this.materielImageData = reader.result;
        this.materielImageApercu.set(reader.result);
        this.erreurMateriel.set('');
      }
    };
    reader.onerror = () => this.erreurMateriel.set('Impossible de lire cette image.');
    reader.readAsDataURL(file);
  }

  protected creerMateriel(): void {
    const c = this.categorieMateriels();
    if (!c || this.formulaireMateriel.invalid) { this.formulaireMateriel.markAllAsTouched(); return; }
    const d: MaterielRequest = { ...this.formulaireMateriel.getRawValue(), categorieId: c.id, imageDataUrl: this.materielImageData };
    const id = this.materielEnEdition();
    this.materielEnregistrement.set(true);
    (id === null ? this.materielService.creer(d) : this.materielService.modifier(id, d)).subscribe({
      next: () => {
        this.annulerEditionMateriel();
        this.materielImageData = undefined;
        this.materielImageApercu.set(null);
        this.revisionMateriels.update(v => v + 1);
        this.materielEnregistrement.set(false);
        this.chargerMateriels();
      },
      error: e => { this.erreurMateriel.set(this.messageErreur(e)); this.materielEnregistrement.set(false); },
    });
  }

  protected editerMateriel(m: Materiel): void {
    this.materielEnEdition.set(m.id);
    this.formulaireMateriel.setValue({ nom: m.nom, description: m.description ?? '', ficheTechnique: m.ficheTechnique ?? '' });
    this.materielImageData = undefined;
    this.materielImageApercu.set(this.urlImageMateriel(m));
    this.erreurMateriel.set('');
  }

  protected annulerEditionMateriel(): void {
    this.materielEnEdition.set(null);
    this.formulaireMateriel.reset({ nom: '', description: '', ficheTechnique: '' });
    this.materielImageData = undefined;
    this.materielImageApercu.set(null);
  }

  protected supprimerMateriel(m: Materiel): void {
    if (!window.confirm(`Supprimer le matériel « ${m.nom} » ?`)) return;
    this.materielService.supprimer(m.id).subscribe({
      next: () => this.chargerMateriels(),
      error: e => this.erreurMateriel.set(this.messageErreur(e)),
    });
  }

  protected urlImageMateriel(m: Materiel): string {
    const url = m.imageUrl || '/images/materiels/generique.svg';
    return url.startsWith('/api/') ? `${url}?v=${this.revisionMateriels()}` : url;
  }

  /** Charge la liste dès que le composant est affiché par le routeur. */
  ngOnInit(): void {
    this.chargerCategories();
  }

  /** Recharge les données en appliquant le filtre choisi par l'utilisateur. */
  protected chargerCategories(): void {
    this.chargement.set(true);
    this.erreur.set('');
    const filtre = this.filtre();
    const active = filtre === 'toutes' ? undefined : filtre === 'actives';

    this.categorieService.lister(active).subscribe({
      next: (resultat) => {
        this.categories.set(resultat);
        this.chargement.set(false);
      },
      error: (erreur: HttpErrorResponse) => {
        this.erreur.set(this.messageErreur(erreur));
        this.chargement.set(false);
      },
    });
  }

  /** Lit le filtre HTML puis recharge la liste correspondante. */
  protected changerFiltre(event: Event): void {
    const valeur = (event.target as HTMLSelectElement).value;
    this.filtre.set(valeur as 'toutes' | 'actives' | 'inactives');
    this.chargerCategories();
  }

  /** Envoie une création ou une modification selon le mode du formulaire. */
  protected enregistrer(): void {
    this.message.set('');
    this.erreur.set('');
    if (this.lectureImage() || this.erreurImage()) return;
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }

    const demande: CategorieRequest = {
      ...this.formulaire.getRawValue(),
      imageDataUrl: this.imageDataUrl,
      supprimerImage: this.supprimerImage,
    };
    const id = this.identifiantEnEdition();
    const operation =
      id === null
        ? this.categorieService.creer(demande)
        : this.categorieService.modifier(id, demande);

    this.enregistrement.set(true);
    operation.subscribe({
      next: () => {
        this.revisionImages.update((v) => v + 1);
        this.message.set(id === null ? 'Catégorie créée.' : 'Catégorie modifiée.');
        this.annulerEdition();
        this.chargerCategories();
        this.enregistrement.set(false);
      },
      error: (erreur: HttpErrorResponse) => {
        this.erreur.set(this.messageErreur(erreur));
        this.enregistrement.set(false);
      },
    });
  }

  /** Charge une catégorie dans le formulaire pour autoriser sa modification. */
  protected commencerEdition(categorie: Categorie): void {
    this.reinitialiserImage();
    this.apercuImage.set(this.urlImage(categorie));
    this.identifiantEnEdition.set(categorie.id);
    this.formulaire.setValue({
      nom: categorie.nom,
      description: categorie.description ?? '',
      active: categorie.active,
    });
    this.message.set('');
    this.erreur.set('');
  }

  /** Efface le mode édition et prépare le formulaire pour une nouvelle catégorie. */
  protected annulerEdition(): void {
    this.reinitialiserImage();
    this.identifiantEnEdition.set(null);
    this.formulaire.reset({ nom: '', description: '', active: true });
  }

  private reinitialiserImage(): void {
    ++this.lectureId;
    this.lectureImage.set(false);
    this.imageDataUrl = undefined;
    this.supprimerImage = false;
    this.apercuImage.set(null);
    this.erreurImage.set('');
  }

  /** Demande confirmation avant l'effacement puis actualise la liste. */
  protected supprimer(categorie: Categorie): void {
    const confirme = window.confirm(`Supprimer la catégorie « ${categorie.nom} » ?`);
    if (!confirme) return;

    this.erreur.set('');
    this.message.set('');
    this.categorieService.supprimer(categorie.id).subscribe({
      next: () => {
        this.message.set('Catégorie supprimée.');
        this.chargerCategories();
      },
      error: (erreur: HttpErrorResponse) => this.erreur.set(this.messageErreur(erreur)),
    });
  }

  /** Adapte la réponse d'erreur JSON commune à un message lisible dans l'écran. */
  private messageErreur(erreur: HttpErrorResponse): string {
    const messageServeur = erreur.error?.message as string | undefined;
    if (messageServeur) return messageServeur;
    if (erreur.status === 0)
      return 'Le backend est inaccessible. Vérifie qu’il fonctionne sur le port 8081.';
    return `La requête a échoué (HTTP ${erreur.status}).`;
  }
}
