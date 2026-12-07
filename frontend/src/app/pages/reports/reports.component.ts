import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { ReportService } from '../../services/report.service';
import { Computer, Maintenance, MaintenanceStatus } from '../../models';

type ReportTab = 'equipamentos' | 'manutencoes';
type ReportStatus = MaintenanceStatus | 'ATRASADA';

@Component({
  selector: 'app-reports',
  standalone: true,
  imports: [DatePipe, FormsModule],
  template: `
    <div class="page-heading reports-heading">
      <div><p class="eyebrow">ANÁLISE E ACOMPANHAMENTO</p><h1>Relatórios</h1><p class="subtitle">Consulte o inventário e acompanhe os prazos e resultados das manutenções.</p></div>
      <div class="report-exports">
        <button class="button button-secondary" [disabled]="loading || !currentRows.length" (click)="exportCsv()">CSV</button>
        <button class="button button-secondary" [disabled]="loading || !currentRows.length" (click)="exportExcel()">Excel</button>
        <button class="button button-secondary" title="Na janela de impressão, escolha Salvar como PDF" [disabled]="loading || !currentRows.length" (click)="printReport()">Salvar PDF</button>
        <button class="button button-primary" [disabled]="loading || !currentRows.length" (click)="printReport()">Imprimir</button>
      </div>
    </div>
    @if (error) { <div class="alert error" role="alert">{{ error }}</div> }

    <section class="stats-grid report-stats" aria-label="Indicadores dos registros filtrados">
      <article class="stat-card"><div class="stat-top"><span class="stat-icon blue">▣</span><span class="stat-note">no período selecionado</span></div><strong>{{ filteredComputers.length }}</strong><span class="stat-label">Equipamentos cadastrados</span></article>
      <article class="stat-card"><div class="stat-top"><span class="stat-icon violet">⚙</span><span class="stat-note">no período selecionado</span></div><strong>{{ matchingMaintenances.length }}</strong><span class="stat-label">Manutenções registradas</span></article>
      <article class="stat-card"><div class="stat-top"><span class="stat-icon amber">◷</span><span class="stat-note">pendentes e em andamento</span></div><strong>{{ openMaintenanceCount }}</strong><span class="stat-label">Manutenções em aberto</span></article>
      <article class="stat-card"><div class="stat-top"><span class="stat-icon green">!</span><span class="stat-note">prazo de saída ultrapassado</span></div><strong>{{ overdueMaintenanceCount }}</strong><span class="stat-label">Manutenções atrasadas</span></article>
    </section>

    <section class="panel report-filter-panel">
      <div class="report-section-heading"><div><h2>Filtros</h2><p>Os resultados são carregados da API do AtivoDesk.</p></div><button class="report-reset" type="button" (click)="clearFilters()">Limpar filtros</button></div>
      <div class="report-filters">
        <label>Período inicial<input type="date" [(ngModel)]="startDate" aria-label="Data inicial do período"></label>
        <label>Período final<input type="date" [(ngModel)]="endDate" aria-label="Data final do período"></label>
        <label>Patrimônio<input type="search" [(ngModel)]="patrimony" placeholder="Ex.: TI-001"></label>
        <label>Marca<input type="search" [(ngModel)]="brand" placeholder="Ex.: Dell"></label>
        <label>Modelo<input type="search" [(ngModel)]="model" placeholder="Ex.: Latitude"></label>
        @if (activeTab === 'manutencoes') {
          <label>Status
            <select [(ngModel)]="statusFilter">
              <option value="TODOS">Todos os status</option>
              <option value="PENDENTE">Pendente</option>
              <option value="EM_MANUTENCAO">Em andamento</option>
              <option value="CONCLUIDA">Concluída</option>
              <option value="ATRASADA">Atrasada</option>
            </select>
          </label>
        }
      </div>
      <p class="report-period-hint">O período considera a data de cadastro do equipamento ou a data de entrada da manutenção.</p>
    </section>

    <section class="panel report-results">
      <div class="report-section-heading report-results-heading">
        <div><h2>{{ activeTab === 'equipamentos' ? 'Equipamentos cadastrados' : 'Manutenções' }}</h2><p>Dados atualizados diretamente do inventário e do histórico de atendimento.</p></div>
        <div class="report-tabs" role="tablist" aria-label="Tipo de relatório">
          <button type="button" role="tab" [attr.aria-selected]="activeTab === 'equipamentos'" [class.active]="activeTab === 'equipamentos'" (click)="activeTab = 'equipamentos'">Equipamentos <span>{{ filteredComputers.length }}</span></button>
          <button type="button" role="tab" [attr.aria-selected]="activeTab === 'manutencoes'" [class.active]="activeTab === 'manutencoes'" (click)="activeTab = 'manutencoes'">Manutenções <span>{{ filteredMaintenances.length }}</span></button>
        </div>
      </div>
      @if (loading) {
        <div class="loading">Carregando dados reais da API…</div>
      } @else if (activeTab === 'equipamentos') {
        @if (filteredComputers.length) {
          <div class="table-wrap report-table-wrap"><table class="report-table"><thead><tr><th>PATRIMÔNIO</th><th>MARCA</th><th>MODELO</th><th>Nº DE SÉRIE</th><th>LOCALIZAÇÃO</th><th>CADASTRADO EM</th></tr></thead><tbody>
            @for (computer of filteredComputers; track computer.id) {
              <tr><td><strong class="asset-id">{{ computer.patrimonio }}</strong></td><td>{{ computer.marca }}</td><td>{{ computer.modelo }}</td><td>{{ computer.numeroSerie }}</td><td>{{ computer.localizacao }}</td><td>{{ computer.criadoEm | date:'dd/MM/yyyy' }}</td></tr>
            }
          </tbody></table></div>
        } @else { <div class="empty-state report-empty"><span class="empty-icon">▣</span><strong>Nenhum equipamento encontrado</strong><p>Ajuste os filtros ou cadastre equipamentos para gerar este relatório.</p></div> }
      } @else {
        @if (filteredMaintenances.length) {
          <div class="table-wrap report-table-wrap"><table class="report-table"><thead><tr><th>PATRIMÔNIO / EQUIPAMENTO</th><th>DEFEITO</th><th>ENTRADA</th><th>PREVISÃO DE SAÍDA</th><th>SAÍDA REAL</th><th>STATUS</th></tr></thead><tbody>
            @for (maintenance of filteredMaintenances; track maintenance.id) {
              <tr><td><strong class="asset-id">{{ maintenance.patrimonio }}</strong><small class="cell-sub">{{ maintenance.equipamento }}</small></td><td class="report-defect">{{ maintenance.defeito }}</td><td>{{ maintenance.dataAbertura | date:'dd/MM/yyyy':'UTC' }}</td><td>{{ maintenance.previsaoSaida ? (maintenance.previsaoSaida | date:'dd/MM/yyyy':'UTC') : 'Não informada' }}</td><td>{{ maintenance.dataConclusao ? (maintenance.dataConclusao | date:'dd/MM/yyyy':'UTC') : '—' }}</td><td><span class="status" [class]="reportStatusClass(maintenance)">{{ reportStatusLabel(maintenance) }}</span></td></tr>
            }
          </tbody></table></div>
        } @else { <div class="empty-state report-empty"><span class="empty-icon">⚙</span><strong>Nenhuma manutenção encontrada</strong><p>Ajuste os filtros ou registre uma manutenção para gerar este relatório.</p></div> }
      }
      <footer class="report-footnote">Atrasada: manutenção não concluída cuja previsão de saída já passou. Registros sem previsão informada não são classificados como atrasados.</footer>
    </section>
  `
})
export class ReportsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly reports = inject(ReportService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  computers: Computer[] = [];
  maintenances: Maintenance[] = [];
  loading = true;
  error = '';
  activeTab: ReportTab = 'equipamentos';
  startDate = '';
  endDate = '';
  patrimony = '';
  brand = '';
  model = '';
  statusFilter = 'TODOS';
  private readonly today = this.localDate();

  get filteredComputers(): Computer[] {
    return this.computers.filter((computer) =>
      this.withinPeriod(computer.criadoEm) &&
      this.matches(computer.patrimonio, this.patrimony) &&
      this.matches(computer.marca, this.brand) &&
      this.matches(computer.modelo, this.model)
    );
  }

  get matchingMaintenances(): Maintenance[] {
    return this.maintenances.filter((maintenance) => {
      const computer = this.computers.find((item) => item.id === maintenance.computadorId);
      return this.withinPeriod(maintenance.dataAbertura) &&
        this.matches(maintenance.patrimonio, this.patrimony) &&
        (!this.brand.trim() || (!!computer && this.matches(computer.marca, this.brand))) &&
        (!this.model.trim() || (!!computer && this.matches(computer.modelo, this.model)));
    });
  }

  get filteredMaintenances(): Maintenance[] {
    return this.matchingMaintenances.filter((maintenance) =>
      this.statusFilter === 'TODOS' || this.reportStatus(maintenance) === this.statusFilter
    );
  }

  get openMaintenanceCount(): number {
    return this.matchingMaintenances.filter((item) => item.status !== 'CONCLUIDA').length;
  }

  get overdueMaintenanceCount(): number {
    return this.matchingMaintenances.filter((item) => this.reportStatus(item) === 'ATRASADA').length;
  }

  get currentRows(): string[][] {
    if (this.activeTab === 'equipamentos') {
      return [
        ['Patrimônio', 'Marca', 'Modelo', 'Número de série', 'Localização', 'Cadastrado em'],
        ...this.filteredComputers.map((item) => [
          item.patrimonio, item.marca, item.modelo, item.numeroSerie, item.localizacao, item.criadoEm
        ])
      ];
    }
    return [
      ['Patrimônio', 'Equipamento', 'Defeito', 'Data de entrada', 'Previsão de saída', 'Data de saída real', 'Status'],
      ...this.filteredMaintenances.map((item) => [
        item.patrimonio, item.equipamento, item.defeito, item.dataAbertura,
        item.previsaoSaida ?? '', item.dataConclusao ?? '', this.reportStatusLabel(item)
      ])
    ];
  }

  ngOnInit(): void {
    forkJoin({
      computers: this.api.computers(),
      maintenances: this.api.maintenance()
    }).subscribe({
      next: ({ computers, maintenances }) => {
        this.computers = computers;
        this.maintenances = maintenances;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Não foi possível carregar os dados dos relatórios. Verifique a conexão com a API e tente novamente.';
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  clearFilters(): void {
    this.startDate = '';
    this.endDate = '';
    this.patrimony = '';
    this.brand = '';
    this.model = '';
    this.statusFilter = 'TODOS';
  }

  exportCsv(): void {
    this.reports.exportCsv(`relatorio-${this.activeTab}.csv`, this.currentRows);
  }

  exportExcel(): void {
    const label = this.activeTab === 'equipamentos' ? 'Equipamentos' : 'Manutencoes';
    try {
      this.reports.exportExcel(`relatorio-${this.activeTab}.xlsx`, label, this.currentRows);
    } catch {
      this.error = 'Não foi possível gerar o arquivo Excel. Tente novamente.';
      this.changeDetector.markForCheck();
    }
  }

  printReport(): void {
    window.print();
  }

  reportStatusLabel(item: Maintenance): string {
    const status = this.reportStatus(item);
    return status === 'EM_MANUTENCAO' ? 'Em andamento' :
      status === 'CONCLUIDA' ? 'Concluída' :
      status === 'ATRASADA' ? 'Atrasada' : 'Pendente';
  }

  reportStatusClass(item: Maintenance): string {
    const status = this.reportStatus(item);
    return status === 'EM_MANUTENCAO' ? 'status-em_manutencao' :
      status === 'CONCLUIDA' ? 'status-concluida' :
      status === 'ATRASADA' ? 'status-atrasada' : 'status-pendente';
  }

  private reportStatus(item: Maintenance): ReportStatus {
    if (item.status !== 'CONCLUIDA' && item.previsaoSaida && item.previsaoSaida < this.today) {
      return 'ATRASADA';
    }
    return item.status;
  }

  private withinPeriod(date: string): boolean {
    const day = date.slice(0, 10);
    return (!this.startDate || day >= this.startDate) && (!this.endDate || day <= this.endDate);
  }

  private matches(value: string, filter: string): boolean {
    return !filter.trim() || value.toLocaleLowerCase('pt-BR').includes(filter.trim().toLocaleLowerCase('pt-BR'));
  }

  private localDate(): string {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
  }
}
