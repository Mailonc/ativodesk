import { Routes } from '@angular/router';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { ComputersComponent } from './pages/computers/computers.component';
import { MaintenanceComponent } from './pages/maintenance/maintenance.component';
import { ReportsComponent } from './pages/reports/reports.component';

export const routes: Routes = [
  { path: '', component: DashboardComponent, title: 'Visão geral | AtivoDesk' },
  { path: 'computadores', component: ComputersComponent, title: 'Computadores | AtivoDesk' },
  { path: 'manutencoes', component: MaintenanceComponent, title: 'Manutenções | AtivoDesk' },
  { path: 'relatorios', component: ReportsComponent, title: 'Relatórios | AtivoDesk' },
  { path: '**', redirectTo: '' }
];
