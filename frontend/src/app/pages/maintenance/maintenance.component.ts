import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { ReportService } from '../../services/report.service';
import { Computer, Maintenance, MaintenanceInput, MaintenanceStatus } from '../../models';

@Component({
  selector: 'app-maintenance',
  standalone: true,
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-heading">
      <div><p class="eyebrow">ATENDIMENTO TÉCNICO</p><h1>Manutenções</h1><p class="subtitle">Registre ocorrências e acompanhe cada etapa do atendimento.</p></div>
      <button class="button button-primary" (click)="openForm()">＋ Nova manutenção</button>
    </div>
    @if (error) { <div class="alert error">{{ error }}</div> }
    @if (notice) { <div class="alert success">{{ notice }}</div> }
    <section class="panel">
      <div class="panel-heading"><div><h2>Ordens de manutenção</h2><p>{{ maintenance.length }} registros</p></div>
        <div class="maintenance-toolbar">
          <button class="button button-secondary" [disabled]="!visible.length" (click)="exportReport()">Exportar relatório CSV</button>
          <div class="filter-pills"><button [class.selected]="filter === 'TODAS'" (click)="filter = 'TODAS'">Todas</button><button [class.selected]="filter === 'PENDENTE'" (click)="filter = 'PENDENTE'">Pendentes</button><button [class.selected]="filter === 'EM_MANUTENCAO'" (click)="filter = 'EM_MANUTENCAO'">Em andamento</button></div>
        </div>
      </div>
      @if (loading) { <div class="loading">Carregando manutenções…</div> }
      @else if (visible.length) {
        <div class="table-wrap"><table><thead><tr><th>EQUIPAMENTO</th><th>DEFEITO / SOLUÇÃO</th><th>ABERTURA</th><th>PREVISÃO DE SAÍDA</th><th>CONCLUSÃO</th><th>STATUS</th><th>AÇÕES</th></tr></thead><tbody>
          @for (item of visible; track item.id) {
            <tr><td><div class="maintenance-equipment"><img class="maintenance-device-image" loading="lazy" decoding="async" [src]="item.imagem?.thumbnailUrl || item.imagem?.url || fallbackImageUrl" [alt]="'Imagem ilustrativa de ' + item.equipamento" (error)="onImageLoadError($event, item.imagem?.url ?? null)"><span><strong class="asset-id">{{ item.patrimonio }}</strong><small class="cell-sub">{{ item.equipamento }} · imagem ilustrativa</small>@if (item.imagem) { <a class="image-source-link" [href]="item.imagem.sourceUrl" target="_blank" rel="noopener noreferrer" [title]="item.imagem.attribution">{{ item.imagem.license }} · fonte</a> }</span></div></td>
              <td><strong>{{ item.defeito }}</strong>@if (item.solucao) { <small class="cell-sub">Solução: {{ item.solucao }}</small> }</td>
              <td>{{ item.dataAbertura | date:'dd/MM/yyyy':'UTC' }}</td><td>{{ item.previsaoSaida ? (item.previsaoSaida | date:'dd/MM/yyyy':'UTC') : '—' }}</td><td>{{ item.dataConclusao ? (item.dataConclusao | date:'dd/MM/yyyy':'UTC') : '—' }}</td>
              <td><select class="status-select" [value]="item.status" [class]="statusClass(item.status)" (change)="changeStatus(item, $event)" aria-label="Alterar status">
                <option value="PENDENTE">Pendente</option><option value="EM_MANUTENCAO">Em manutenção</option><option value="CONCLUIDA">Concluída</option>
              </select></td><td><button class="row-action-button" (click)="openForm(item)" aria-label="Editar manutenção" title="Editar detalhes">✎</button></td>
            </tr>
          }
        </tbody></table></div>
      } @else { <div class="empty-state"><span class="empty-icon">⚙</span><strong>Nenhuma manutenção encontrada</strong><p>Registre um defeito para iniciar o acompanhamento do atendimento.</p><button class="button button-secondary" (click)="openForm()">＋ Registrar manutenção</button></div> }
    </section>
    @if (formOpen) {
      <div class="modal-backdrop" (click)="formOpen = false">
        <section class="modal" (click)="$event.stopPropagation()">
          <div class="modal-heading"><div><p class="eyebrow">ATENDIMENTO TÉCNICO</p><h2>{{ editing ? 'Editar manutenção' : 'Nova manutenção' }}</h2></div><button class="close-button" (click)="closeForm()" aria-label="Fechar">×</button></div>
          <p class="subtitle">Informe o equipamento e descreva o problema identificado.</p>
          <form (ngSubmit)="save()" #maintenanceForm="ngForm">
            <div class="form-grid">
              <label class="form-wide">Computador <select name="computadorId" [(ngModel)]="form.computadorId" required [disabled]="!!editing"><option [ngValue]="null" disabled>Selecione um computador</option>@for (computer of computers; track computer.id) { <option [ngValue]="computer.id">{{ computer.patrimonio }} · {{ computer.marca }} {{ computer.modelo }}</option> }</select></label>
              <label class="form-wide">Descrição do defeito <textarea name="defeito" [(ngModel)]="form.defeito" required maxlength="1000" rows="3" placeholder="Descreva o problema relatado ou identificado"></textarea></label>
              <label>Data de abertura <input name="dataAbertura" type="date" [(ngModel)]="form.dataAbertura" required></label>
              <label>Previsão de saída <input name="previsaoSaida" type="date" [(ngModel)]="form.previsaoSaida" [min]="form.dataAbertura"></label>
              <label>Status <select name="status" [(ngModel)]="form.status" required><option value="PENDENTE">Pendente</option><option value="EM_MANUTENCAO">Em manutenção</option><option value="CONCLUIDA">Concluída</option></select></label>
              @if (form.status === 'CONCLUIDA') {
                <label>Data de conclusão <input name="dataConclusao" type="date" [(ngModel)]="form.dataConclusao" required></label>
                <label class="form-wide">Solução aplicada <textarea name="solucao" [(ngModel)]="form.solucao" required maxlength="1500" rows="2" placeholder="Descreva o reparo realizado"></textarea></label>
              }
            </div>
            @if (formError) { <div class="form-error">{{ formError }}</div> }
            <div class="modal-actions"><button type="button" class="button button-quiet" (click)="closeForm()">Cancelar</button><button type="submit" class="button button-primary" [disabled]="maintenanceForm.invalid || saving">{{ saving ? 'Salvando…' : editing ? 'Salvar alterações' : 'Registrar manutenção' }}</button></div>
          </form>
        </section>
      </div>
    }
  `
})
export class MaintenanceComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly reports = inject(ReportService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly fallbackImageUrl = '/images/computer-placeholder.svg';
  maintenance: Maintenance[] = [];
  computers: Computer[] = [];
  loading = true;
  saving = false;
  formOpen = false;
  editing: Maintenance | null = null;
  formError = '';
  error = '';
  notice = '';
  filter = 'TODAS';
  form: MaintenanceInput = this.emptyForm();

  get visible(): Maintenance[] {
    return this.filter === 'TODAS' ? this.maintenance : this.maintenance.filter((item) => item.status === this.filter);
  }

  ngOnInit(): void {
    this.load();
    this.api.computers().subscribe({
      next: (data) => {
        this.computers = data;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Não foi possível carregar a lista de computadores.';
        this.changeDetector.markForCheck();
      }
    });
  }

  load(): void {
    this.api.maintenance().subscribe({
      next: (data) => {
        this.maintenance = data;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Não foi possível carregar as manutenções.';
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  openForm(item?: Maintenance, initialStatus?: MaintenanceStatus): void {
    this.editing = item ?? null;
    this.form = item ? {
      computadorId: item.computadorId,
      defeito: item.defeito,
      dataAbertura: item.dataAbertura,
      previsaoSaida: item.previsaoSaida,
      dataConclusao: item.dataConclusao,
      solucao: item.solucao,
      status: initialStatus ?? item.status
    } : this.emptyForm();
    if (initialStatus === 'CONCLUIDA' && !this.form.dataConclusao) {
      this.form.dataConclusao = new Date().toISOString().slice(0, 10);
    }
    this.formError = '';
    this.formOpen = true;
  }

  closeForm(): void {
    this.formOpen = false;
    this.editing = null;
  }

  save(): void {
    this.saving = true;
    this.formError = '';
    const request: MaintenanceInput = {
      ...this.form,
      computadorId: Number(this.form.computadorId),
      dataConclusao: this.form.status === 'CONCLUIDA' ? this.form.dataConclusao : null,
      previsaoSaida: this.form.previsaoSaida,
      solucao: this.form.status === 'CONCLUIDA' ? this.form.solucao : null
    };
    const operation = this.editing
      ? this.api.updateMaintenance(this.editing.id, request)
      : this.api.createMaintenance(request);
    operation.pipe(finalize(() => {
      this.saving = false;
      this.changeDetector.markForCheck();
    })).subscribe({
      next: () => {
        this.notice = this.editing ? 'Manutenção atualizada com sucesso.' : 'Manutenção registrada com sucesso.';
        this.closeForm();
        this.load();
      },
      error: (error: unknown) => {
        this.formError = error instanceof HttpErrorResponse
          ? error.error?.mensagem ?? 'Não foi possível registrar. Verifique os dados e tente novamente.'
          : 'Não foi possível registrar. Verifique os dados e tente novamente.';
        this.changeDetector.markForCheck();
      }
    });
  }

  changeStatus(item: Maintenance, event: Event): void {
    const status = (event.target as HTMLSelectElement).value as MaintenanceStatus;
    const dataConclusao = status === 'CONCLUIDA' ? item.dataConclusao ?? new Date().toISOString().slice(0, 10) : null;
    const solucao = status === 'CONCLUIDA' ? item.solucao : null;
    if (status === 'CONCLUIDA' && !solucao) {
      this.openForm(item, status);
      this.load();
      return;
    }
    const request: MaintenanceInput = {
      computadorId: item.computadorId, defeito: item.defeito, dataAbertura: item.dataAbertura,
      previsaoSaida: item.previsaoSaida, dataConclusao, solucao, status
    };
    this.api.updateMaintenance(item.id, request).subscribe({
      next: () => {
        this.notice = 'Status atualizado com sucesso.';
        this.load();
        this.changeDetector.markForCheck();
      },
      error: (error: unknown) => {
        this.error = error instanceof HttpErrorResponse
          ? error.error?.mensagem ?? 'Não foi possível atualizar o status.'
          : 'Não foi possível atualizar o status.';
        this.load();
        this.changeDetector.markForCheck();
      }
    });
  }

  exportReport(): void {
    this.reports.exportMaintenances(this.visible);
  }

  statusClass(status: string): string { return `status-${status.toLowerCase()}`; }

  onImageLoadError(event: Event, originalUrl: string | null = null): void {
    const image = event.target as HTMLImageElement;
    const currentSource = image.getAttribute('src');
    if (originalUrl && currentSource !== originalUrl) {
      image.src = originalUrl;
    } else if (currentSource !== this.fallbackImageUrl) {
      image.src = this.fallbackImageUrl;
    }
  }

  private emptyForm(): MaintenanceInput {
    return {
      computadorId: 0, defeito: '', dataAbertura: new Date().toISOString().slice(0, 10),
      previsaoSaida: null, dataConclusao: null, solucao: null, status: 'PENDENTE'
    };
  }
}
