import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../services/api.service';
import { DashboardSummary, Maintenance } from '../../models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [DatePipe, RouterLink],
  template: `
    <div class="page-heading">
      <div><p class="eyebrow">PAINEL DE CONTROLE</p><h1>Visão geral</h1><p class="subtitle">Acompanhe o estado dos seus equipamentos e manutenções.</p></div>
      <a class="button button-primary" routerLink="/manutencoes">＋ Nova manutenção</a>
    </div>
    @if (error) { <div class="alert error">{{ error }}</div> }
    @if (loading) { <div class="loading">Carregando indicadores…</div> } @else {
      <div class="stats-grid">
        <article class="stat-card"><div class="stat-top"><span class="stat-icon blue">▣</span><span class="stat-note">Inventário</span></div><strong>{{ summary?.totalComputadores ?? 0 }}</strong><span class="stat-label">Computadores cadastrados</span></article>
        <article class="stat-card"><div class="stat-top"><span class="stat-icon amber">◷</span><span class="stat-note">Aguardando triagem</span></div><strong>{{ summary?.pendentes ?? 0 }}</strong><span class="stat-label">Manutenções pendentes</span></article>
        <article class="stat-card"><div class="stat-top"><span class="stat-icon violet">⚙</span><span class="stat-note">Em andamento</span></div><strong>{{ summary?.emManutencao ?? 0 }}</strong><span class="stat-label">Em manutenção</span></article>
        <article class="stat-card"><div class="stat-top"><span class="stat-icon green">✓</span><span class="stat-note">Finalizadas</span></div><strong>{{ summary?.concluidas ?? 0 }}</strong><span class="stat-label">Manutenções concluídas</span></article>
      </div>
      <div class="dashboard-grid">
        <article class="panel activity-panel">
          <div class="panel-heading"><div><h2>Manutenções recentes</h2><p>Últimos registros de atendimento</p></div><a routerLink="/manutencoes" class="text-link">Ver todas <span>→</span></a></div>
          @if (recent.length) {
            <div class="table-wrap"><table><thead><tr><th>EQUIPAMENTO</th><th>DEFEITO</th><th>ABERTURA</th><th>STATUS</th></tr></thead><tbody>
              @for (item of recent; track item.id) {
                <tr><td><strong>{{ item.patrimonio }}</strong><small class="cell-sub">{{ item.equipamento }}</small></td><td class="defect-cell">{{ item.defeito }}</td><td>{{ item.dataAbertura | date:'dd/MM/yyyy' }}</td><td><span class="status" [class]="statusClass(item.status)">{{ statusLabel(item.status) }}</span></td></tr>
              }
            </tbody></table></div>
          } @else { <div class="empty-state"><span class="empty-icon">⌁</span><strong>Nenhuma manutenção por aqui</strong><p>Quando um atendimento for registrado, ele aparecerá nesta lista.</p><a routerLink="/manutencoes" class="text-link">Registrar manutenção →</a></div> }
        </article>
        <article class="panel overview-panel">
          <div class="panel-heading"><div><h2>Resumo do sistema</h2><p>Visão rápida do inventário</p></div></div>
          <div class="overview-total"><span class="overview-icon">▣</span><div><strong>{{ summary?.totalComputadores ?? 0 }}</strong><small>ativos registrados</small></div></div>
          <div class="progress-label"><span>Manutenções em aberto</span><strong>{{ openCount }}</strong></div>
          <div class="progress-track"><span [style.width.%]="openPercent"></span></div>
          <div class="overview-legend"><span><i class="legend-dot pending-dot"></i>Pendentes</span><strong>{{ summary?.pendentes ?? 0 }}</strong></div>
          <div class="overview-legend"><span><i class="legend-dot working-dot"></i>Em manutenção</span><strong>{{ summary?.emManutencao ?? 0 }}</strong></div>
          <a class="button button-secondary full-button" routerLink="/computadores">Acessar inventário <span>→</span></a>
        </article>
      </div>
    }
  `
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  summary: DashboardSummary | null = null;
  recent: Maintenance[] = [];
  loading = true;
  error = '';

  get openCount(): number { return (this.summary?.pendentes ?? 0) + (this.summary?.emManutencao ?? 0); }
  get openPercent(): number {
    const total = this.summary?.totalManutencoes ?? 0;
    return total ? Math.min(100, (this.openCount / total) * 100) : 0;
  }

  ngOnInit(): void {
    this.api.dashboard().subscribe({
      next: (data) => {
        this.summary = data;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Não foi possível carregar o painel. Confirme se a API está em execução.';
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
    this.api.maintenance().subscribe({
      next: (data) => {
        this.recent = data.slice(0, 5);
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Não foi possível carregar as manutenções recentes.';
        this.changeDetector.markForCheck();
      }
    });
  }

  statusClass(status: string): string { return `status-${status.toLowerCase()}`; }
  statusLabel(status: string): string {
    return status === 'EM_MANUTENCAO' ? 'Em manutenção' : status === 'CONCLUIDA' ? 'Concluída' : 'Pendente';
  }
}
