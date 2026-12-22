export interface Materiel {
  id: number;
  nom: string;
  description: string | null;
  ficheTechnique: string | null;
  categorieId: number;
  imageUrl: string;
}
export interface MaterielRequest {
  nom: string;
  description: string;
  ficheTechnique: string;
  categorieId: number;
  imageDataUrl?: string;
  supprimerImage?: boolean;
}
