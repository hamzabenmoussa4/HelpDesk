import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE_URL } from '../../../core/config/api.config';
import { Materiel, MaterielRequest } from '../models/materiel.model';

@Injectable({ providedIn: 'root' })
export class MaterielService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_BASE_URL}/materiels`;
  lister(categorieId: number): Observable<Materiel[]> {
    return this.http.get<Materiel[]>(this.url, { params: new HttpParams().set('categorieId', categorieId) });
  }
  creer(demande: MaterielRequest): Observable<Materiel> { return this.http.post<Materiel>(this.url, demande); }
  modifier(id: number, demande: MaterielRequest): Observable<Materiel> { return this.http.put<Materiel>(`${this.url}/${id}`, demande); }
  supprimer(id: number): Observable<void> { return this.http.delete<void>(`${this.url}/${id}`); }
}
