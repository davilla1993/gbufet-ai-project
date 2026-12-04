import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

/** Paramètres de requête (query string) ; une valeur absente n'est simplement pas ajoutée. */
export type QueryParams = Record<string, string | number | boolean>;

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  private readonly API_URL = environment.apiUrl;

  constructor(private http: HttpClient) {}

  // Le JWT voyage dans un cookie HttpOnly, joint par credentialsInterceptor.
  private getHeaders(): HttpHeaders {
    return new HttpHeaders({ 'Content-Type': 'application/json' });
  }

  get<T>(path: string, params: QueryParams = {}): Observable<T> {
    return this.http.get<T>(`${this.API_URL}${path}`, { 
      headers: this.getHeaders(),
      params: new HttpParams({ fromObject: params })
    });
  }

  post<T>(path: string, body: unknown, params: QueryParams = {}): Observable<T> {
    return this.http.post<T>(`${this.API_URL}${path}`, body, { 
      headers: this.getHeaders(),
      params: new HttpParams({ fromObject: params })
    });
  }

  put<T>(path: string, body: unknown, params: QueryParams = {}): Observable<T> {
    return this.http.put<T>(`${this.API_URL}${path}`, body, { 
      headers: this.getHeaders(),
      params: new HttpParams({ fromObject: params })
    });
  }

  patch<T>(path: string, body: unknown, params: QueryParams = {}): Observable<T> {
    return this.http.patch<T>(`${this.API_URL}${path}`, body, { 
      headers: this.getHeaders(),
      params: new HttpParams({ fromObject: params })
    });
  }

  /** Envoi d'un formulaire multipart (fichier) : le navigateur pose lui-même le Content-Type et sa frontière. */
  envoyerFormulaire<T>(path: string, formulaire: FormData): Observable<T> {
    return this.http.post<T>(`${this.API_URL}${path}`, formulaire);
  }

  /** Contenu binaire (fichier à enregistrer sur le poste). */
  getFichier(path: string): Observable<Blob> {
    return this.http.get(`${this.API_URL}${path}`, { responseType: 'blob' });
  }

  delete<T>(path: string, params: QueryParams = {}): Observable<T> {
    return this.http.delete<T>(`${this.API_URL}${path}`, { 
      headers: this.getHeaders(),
      params: new HttpParams({ fromObject: params })
    });
  }
}


