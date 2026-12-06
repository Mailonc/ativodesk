import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Computer, ComputerInput, DashboardSummary, ImageSearchResponse, Maintenance, MaintenanceInput } from '../models';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  dashboard(): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(`${this.baseUrl}/dashboard`);
  }

  computers(search = ''): Observable<Computer[]> {
    let params = new HttpParams();
    if (search.trim()) params = params.set('busca', search.trim());
    return this.http.get<Computer[]>(`${this.baseUrl}/computadores`, { params });
  }

  searchComputerImages(marca: string, modelo: string, atualizar = false): Observable<ImageSearchResponse> {
    let params = new HttpParams().set('marca', marca).set('modelo', modelo);
    if (atualizar) params = params.set('atualizar', 'true');
    return this.http.get<ImageSearchResponse>(`${this.baseUrl}/imagens/pesquisa`, { params });
  }

  createComputer(input: ComputerInput): Observable<Computer> {
    return this.http.post<Computer>(`${this.baseUrl}/computadores`, input);
  }

  updateComputer(id: number, input: ComputerInput): Observable<Computer> {
    return this.http.put<Computer>(`${this.baseUrl}/computadores/${id}`, input);
  }

  maintenance(computerId?: number): Observable<Maintenance[]> {
    const url = computerId === undefined
      ? `${this.baseUrl}/manutencoes`
      : `${this.baseUrl}/computadores/${computerId}/manutencoes`;
    return this.http.get<Maintenance[]>(url);
  }

  createMaintenance(input: MaintenanceInput): Observable<Maintenance> {
    return this.http.post<Maintenance>(`${this.baseUrl}/manutencoes`, input);
  }

  updateMaintenance(id: number, input: MaintenanceInput): Observable<Maintenance> {
    return this.http.put<Maintenance>(`${this.baseUrl}/manutencoes/${id}`, input);
  }
}
