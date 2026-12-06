import { ChangeDetectorRef, Component, OnDestroy, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DatePipe, UpperCasePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs';
import { ApiService } from '../../services/api.service';
import { ReportService } from '../../services/report.service';
import { Computer, ComputerImage, ComputerInput, Maintenance } from '../../models';

const EMPTY_FORM: ComputerInput = {
  patrimonio: '', marca: '', modelo: '', numeroSerie: '', localizacao: '', imagemId: null, imagemPadrao: true
};

@Component({
  selector: 'app-computers',
  standalone: true,
  imports: [FormsModule, DatePipe, UpperCasePipe],
  template: `
    <div class="page-heading">
      <div><p class="eyebrow">ATIVOS DE TECNOLOGIA</p><h1>Computadores</h1><p class="subtitle">Gerencie os equipamentos e acompanhe seu histórico.</p></div>
      <button class="button button-primary" (click)="openCreate()">＋ Cadastrar computador</button>
    </div>
    @if (error) { <div class="alert error">{{ error }}</div> }
    @if (notice) { <div class="alert success">{{ notice }}</div> }
    <section class="panel inventory-panel">
      <div class="panel-heading inventory-toolbar"><div><h2>Inventário</h2><p>{{ computers.length }} equipamentos encontrados</p></div>
        <div class="inventory-actions">
          <button class="button button-secondary" [disabled]="!computers.length" (click)="exportReport()">Exportar relatório CSV</button>
          <label class="search-box"><span>⌕</span><input type="search" placeholder="Pesquisar patrimônio, modelo..." [(ngModel)]="search" (ngModelChange)="load()"></label>
        </div>
      </div>
      @if (loading) { <div class="loading">Carregando computadores…</div> }
      @else if (computers.length) {
        <div class="table-wrap"><table><thead><tr><th>PATRIMÔNIO</th><th>EQUIPAMENTO</th><th>Nº DE SÉRIE</th><th>LOCALIZAÇÃO</th><th>AÇÕES</th></tr></thead><tbody>
          @for (computer of computers; track computer.id) {
            <tr>
              <td><span class="asset-id">{{ computer.patrimonio }}</span></td>
              <td><div class="device-cell"><img class="device-image" loading="lazy" decoding="async" [src]="computer.imagem?.thumbnailUrl || computer.imagem?.url || fallbackImageUrl" [alt]="'Imagem ilustrativa de ' + computer.marca + ' ' + computer.modelo" (error)="onImageLoadError($event, computer.imagem?.url ?? null)"><span><strong>{{ computer.marca }} {{ computer.modelo }}</strong><small class="cell-sub">{{ computer.modelo }} · imagem ilustrativa</small></span></div></td>
              <td>{{ computer.numeroSerie }}</td><td><span class="location-dot"></span>{{ computer.localizacao }}</td>
              <td><div class="row-actions"><button title="Histórico" aria-label="Ver histórico" (click)="showHistory(computer)">↻</button><button title="Editar" aria-label="Editar computador" (click)="openEdit(computer)">✎</button></div></td>
            </tr>
          }
        </tbody></table></div>
      } @else { <div class="empty-state"><span class="empty-icon">▣</span><strong>{{ search ? 'Nenhum resultado encontrado' : 'Seu inventário está vazio' }}</strong><p>{{ search ? 'Tente outra palavra ou número de patrimônio.' : 'Cadastre o primeiro computador para começar a controlar os ativos.' }}</p><button class="button button-secondary" (click)="openCreate()">＋ Cadastrar computador</button></div> }
    </section>
    @if (formOpen) {
      <div class="modal-backdrop" (click)="closeForm()">
        <section class="modal" (click)="$event.stopPropagation()" aria-labelledby="computer-form-title">
          <div class="modal-heading"><div><p class="eyebrow">INVENTÁRIO</p><h2 id="computer-form-title">{{ editing ? 'Editar computador' : 'Novo computador' }}</h2></div><button class="close-button" (click)="closeForm()" aria-label="Fechar">×</button></div>
          <p class="subtitle">Preencha as informações de identificação do equipamento.</p>
          <form (ngSubmit)="save()" #computerForm="ngForm">
            <div class="form-grid">
              <label>Patrimônio <input name="patrimonio" [(ngModel)]="form.patrimonio" required maxlength="40" placeholder="Ex.: TI-001"></label>
              <label>Marca <input name="marca" [(ngModel)]="form.marca" (ngModelChange)="onImageIdentityChange()" required maxlength="80" placeholder="Ex.: Dell"></label>
              <label>Modelo <input name="modelo" [(ngModel)]="form.modelo" (ngModelChange)="onImageIdentityChange()" required maxlength="100" placeholder="Ex.: Latitude 5440"></label>
              <label>Número de série <input name="numeroSerie" [(ngModel)]="form.numeroSerie" required maxlength="100" placeholder="Número de série"></label>
              <label class="form-wide">Localização <input name="localizacao" [(ngModel)]="form.localizacao" required maxlength="120" placeholder="Ex.: Sala administrativa"></label>
            </div>
            <section class="image-picker form-wide" aria-labelledby="image-picker-title">
              <div class="image-picker-heading"><div><h3 id="image-picker-title">Imagem do modelo</h3><p>Imagem ilustrativa: representa o modelo, não o computador físico cadastrado.</p></div>
                <div class="image-search-controls">
                  @if (imageSearchLoading) { <span class="image-search-status">Pesquisando…</span> }
                  <button type="button" class="button button-secondary image-search-again"
                    [disabled]="imageSearchLoading || !form.marca.trim() || !form.modelo.trim()"
                    (click)="searchImagesAgain()">Buscar novamente</button>
                </div>
              </div>
              <div class="image-preview-row">
                <img class="image-preview" decoding="async" [src]="previewImage?.thumbnailUrl || previewImage?.url || fallbackImageUrl" [alt]="'Pré-visualização ilustrativa de ' + (form.marca || 'computador') + ' ' + form.modelo" (error)="onImageLoadError($event, previewImage?.url ?? null)">
                <div class="image-preview-info">
                  @if (previewImage) {
                    <strong>{{ previewImage.title || (form.marca + ' ' + form.modelo) }}</strong>
                    <small>{{ previewImage.creator || 'Autor não informado' }} · {{ previewImage.license | uppercase }}{{ previewImage.licenseVersion ? ' ' + previewImage.licenseVersion : '' }}</small>
                    @if (previewImage.officialSource) { <span class="official-source">Fonte oficial do fabricante</span> }
                    <a [href]="previewImage.sourceUrl" target="_blank" rel="noopener noreferrer">Ver fonte original ↗</a>
                    @if (previewImage.licenseUrl) { <a [href]="previewImage.licenseUrl" target="_blank" rel="noopener noreferrer">Ver licença ↗</a> }
                    <small class="image-attribution">{{ previewImage.attribution }}</small>
                  } @else {
                    <strong>Imagem padrão</strong>
                    <small>{{ imageSearchMessage || 'Informe marca e modelo para pesquisar imagens licenciadas.' }}</small>
                  }
                  @if (confirmedImage?.id === previewImage?.id && confirmedImage) {
                    <span class="image-confirmed">Imagem confirmada para este cadastro.</span>
                  } @else if (previewImage) {
                    <button type="button" class="button button-secondary image-confirm-button" (click)="confirmImage()">Confirmar imagem selecionada</button>
                  }
                  @if (confirmedImage) { <button type="button" class="image-default-button" (click)="useDefaultImage()">Usar imagem padrão</button> }
                </div>
              </div>
              @if (imageSearchMessage) {
                <p class="image-search-message">{{ imageSearchMessage }}</p>
              }
              @if (imageResults.length) {
                <div class="image-results" aria-label="Outras imagens encontradas">
                  @for (image of imageResults; track image.id) {
                    <button type="button" class="image-result" [class.selected]="previewImage?.id === image.id" [attr.aria-pressed]="previewImage?.id === image.id" (click)="selectImage(image)" [title]="image.title + ' — ' + image.license">
                      <img loading="lazy" decoding="async" [src]="image.thumbnailUrl || fallbackImageUrl" [alt]="image.title" (error)="onImageLoadError($event)">
                      <span class="image-result-caption">{{ image.title }}</span>
                      @if (image.officialSource) { <span class="image-result-official">Fabricante</span> }
                    </button>
                  }
                </div>
              }
            </section>
            @if (formError) { <div class="form-error">{{ formError }}</div> }
            <div class="modal-actions"><button type="button" class="button button-quiet" (click)="closeForm()">Cancelar</button><button type="submit" class="button button-primary" [disabled]="computerForm.invalid || saving">{{ saving ? 'Salvando…' : 'Salvar computador' }}</button></div>
          </form>
        </section>
      </div>
    }
    @if (historyComputer) {
      <div class="modal-backdrop" (click)="historyComputer = null">
        <section class="modal history-modal" (click)="$event.stopPropagation()">
          <div class="modal-heading"><div><p class="eyebrow">DETALHES E HISTÓRICO</p><h2>{{ historyComputer.patrimonio }}</h2></div><button class="close-button" (click)="historyComputer = null" aria-label="Fechar">×</button></div>
          <p class="subtitle">{{ historyComputer.marca }} {{ historyComputer.modelo }} · {{ historyComputer.localizacao }}</p>
          <div class="computer-detail-image">
            <img decoding="async" [src]="historyComputer.imagem?.thumbnailUrl || historyComputer.imagem?.url || fallbackImageUrl" [alt]="'Imagem ilustrativa de ' + historyComputer.marca + ' ' + historyComputer.modelo" (error)="onImageLoadError($event, historyComputer.imagem?.url ?? null)">
            <div><strong>Imagem ilustrativa do modelo</strong>
              @if (historyComputer.imagem) {
                <small>{{ historyComputer.imagem.attribution }}</small>
                <a [href]="historyComputer.imagem.sourceUrl" target="_blank" rel="noopener noreferrer">Fonte original ↗</a>
                @if (historyComputer.imagem.licenseUrl) { <a [href]="historyComputer.imagem.licenseUrl" target="_blank" rel="noopener noreferrer">Licença {{ historyComputer.imagem.license }} {{ historyComputer.imagem.licenseVersion }} ↗</a> }
              } @else { <small>Imagem padrão; nenhuma imagem licenciada foi selecionada.</small> }
            </div>
          </div>
          @if (history.length) {
            <div class="history-list">@for (item of history; track item.id) {
              <article class="history-item"><div class="history-line"></div><div><div class="history-meta"><strong>{{ item.defeito }}</strong><span class="status" [class]="'status-' + item.status.toLowerCase()">{{ statusLabel(item.status) }}</span></div><p>{{ item.dataAbertura | date:'dd/MM/yyyy' }}{{ item.dataConclusao ? ' — ' + (item.dataConclusao | date:'dd/MM/yyyy') : '' }}</p>@if (item.solucao) { <small>Solução: {{ item.solucao }}</small> }</div></article>
            }</div>
          } @else { <div class="empty-state compact"><strong>Sem registros de manutenção</strong><p>Este equipamento ainda não possui atendimentos.</p></div> }
        </section>
      </div>
    }
  `
})
export class ComputersComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly reports = inject(ReportService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  readonly fallbackImageUrl = '/images/computer-placeholder.svg';
  computers: Computer[] = [];
  history: Maintenance[] = [];
  historyComputer: Computer | null = null;
  search = '';
  loading = true;
  saving = false;
  formOpen = false;
  editing: Computer | null = null;
  form: ComputerInput = { ...EMPTY_FORM };
  error = '';
  formError = '';
  notice = '';
  imageResults: ComputerImage[] = [];
  previewImage: ComputerImage | null = null;
  confirmedImage: ComputerImage | null = null;
  imageSearchLoading = false;
  imageSearchMessage = '';
  private imageSearchTimer: ReturnType<typeof setTimeout> | null = null;
  private imageSearchGeneration = 0;
  private imageQueryKey = '';

  ngOnInit(): void { this.load(); }
  ngOnDestroy(): void { this.cancelImageSearch(); }

  load(): void {
    this.loading = true;
    this.api.computers(this.search).subscribe({
      next: (data) => {
        this.computers = data;
        this.loading = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Não foi possível carregar o inventário.';
        this.loading = false;
        this.changeDetector.markForCheck();
      }
    });
  }

  openCreate(): void {
    this.cancelImageSearch();
    this.editing = null;
    this.form = { ...EMPTY_FORM };
    this.resetImagePicker();
    this.formError = '';
    this.formOpen = true;
  }

  openEdit(computer: Computer): void {
    this.cancelImageSearch();
    this.editing = computer;
    this.form = {
      patrimonio: computer.patrimonio, marca: computer.marca, modelo: computer.modelo,
      numeroSerie: computer.numeroSerie, localizacao: computer.localizacao,
      imagemId: computer.imagem?.id ?? null, imagemPadrao: !computer.imagem
    };
    this.resetImagePicker(computer.imagem);
    this.imageQueryKey = this.identityKey();
    this.formError = '';
    this.formOpen = true;
    if (this.form.marca.trim() && this.form.modelo.trim()) this.searchImages(this.imageQueryKey);
  }

  closeForm(): void {
    this.formOpen = false;
    this.cancelImageSearch();
  }

  exportReport(): void {
    this.reports.exportComputers(this.computers);
  }

  save(): void {
    this.saving = true;
    this.formError = '';
    this.form = {
      ...this.form,
      imagemId: this.confirmedImage?.id ?? null,
      imagemPadrao: this.confirmedImage === null
    };
    const request = this.editing
      ? this.api.updateComputer(this.editing.id, this.form)
      : this.api.createComputer(this.form);
    request.pipe(finalize(() => {
      this.saving = false;
      this.changeDetector.markForCheck();
    })).subscribe({
      next: () => {
        this.notice = this.editing ? 'Computador atualizado com sucesso.' : 'Computador cadastrado com sucesso.';
        this.formOpen = false;
        this.load();
      },
      error: (error: unknown) => {
        if (error instanceof HttpErrorResponse) {
          this.formError = error.error?.mensagem ?? 'Não foi possível salvar. Verifique os dados e tente novamente.';
        } else {
          this.formError = 'Não foi possível salvar. Verifique os dados e tente novamente.';
        }
        this.changeDetector.markForCheck();
      }
    });
  }

  showHistory(computer: Computer): void {
    this.historyComputer = computer;
    this.history = [];
    this.api.maintenance(computer.id).subscribe({
      next: (data) => {
        this.history = data;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.error = 'Não foi possível carregar o histórico.';
        this.changeDetector.markForCheck();
      }
    });
  }

  statusLabel(status: string): string {
    return status === 'EM_MANUTENCAO' ? 'Em manutenção' : status === 'CONCLUIDA' ? 'Concluída' : 'Pendente';
  }

  onImageIdentityChange(): void {
    const key = this.identityKey();
    if (key === this.imageQueryKey) return;
    this.imageQueryKey = key;
    this.cancelImageSearch();
    this.imageResults = [];
    this.previewImage = null;
    this.confirmedImage = null;
    this.form.imagemId = null;
    this.form.imagemPadrao = true;
    this.imageSearchMessage = '';
    if (!this.form.marca.trim() || !this.form.modelo.trim()) {
      this.changeDetector.markForCheck();
      return;
    }
    this.imageSearchTimer = setTimeout(() => this.searchImages(key), 450);
    this.changeDetector.markForCheck();
  }

  selectImage(image: ComputerImage): void {
    this.previewImage = image;
    this.changeDetector.markForCheck();
  }

  confirmImage(): void {
    if (!this.previewImage) return;
    this.confirmedImage = this.previewImage;
    this.form.imagemId = this.previewImage.id;
    this.form.imagemPadrao = false;
    this.changeDetector.markForCheck();
  }

  useDefaultImage(): void {
    this.confirmedImage = null;
    this.previewImage = null;
    this.form.imagemId = null;
    this.form.imagemPadrao = true;
    this.changeDetector.markForCheck();
  }

  searchImagesAgain(): void {
    if (!this.form.marca.trim() || !this.form.modelo.trim()) return;
    const key = this.identityKey();
    this.imageQueryKey = key;
    this.cancelImageSearch();
    this.searchImages(key, true);
  }

  onImageLoadError(event: Event, originalUrl: string | null = null): void {
    const image = event.target as HTMLImageElement;
    const currentSource = image.getAttribute('src');
    if (originalUrl && currentSource !== originalUrl) {
      image.src = originalUrl;
    } else if (currentSource !== this.fallbackImageUrl) {
      image.src = this.fallbackImageUrl;
    }
  }

  private searchImages(key: string, atualizar = false): void {
    if (key !== this.imageQueryKey) return;
    const generation = ++this.imageSearchGeneration;
    this.imageSearchLoading = true;
    this.imageSearchMessage = '';
    this.api.searchComputerImages(this.form.marca.trim(), this.form.modelo.trim(), atualizar)
      .pipe(finalize(() => {
        if (generation === this.imageSearchGeneration) {
          this.imageSearchLoading = false;
          this.changeDetector.markForCheck();
        }
      }))
      .subscribe({
        next: (response) => {
          if (generation !== this.imageSearchGeneration) return;
          this.imageResults = response.results;
          if (!this.confirmedImage) this.previewImage = response.results[0] ?? null;
          this.imageSearchMessage = response.message;
          this.changeDetector.markForCheck();
        },
        error: () => {
          if (generation !== this.imageSearchGeneration) return;
          this.imageResults = [];
          this.previewImage = this.confirmedImage;
          this.imageSearchMessage = 'Não foi possível pesquisar imagens. O cadastro pode continuar sem imagem.';
          this.changeDetector.markForCheck();
        }
      });
  }

  private resetImagePicker(image: ComputerImage | null = null): void {
    this.imageResults = image ? [image] : [];
    this.previewImage = image;
    this.confirmedImage = image;
    this.imageSearchLoading = false;
    this.imageSearchMessage = '';
    this.imageQueryKey = '';
  }

  private identityKey(): string {
    return `${this.form.marca.trim().toLocaleLowerCase()}|${this.form.modelo.trim().toLocaleLowerCase()}`;
  }

  private cancelImageSearch(): void {
    if (this.imageSearchTimer !== null) clearTimeout(this.imageSearchTimer);
    this.imageSearchTimer = null;
    this.imageSearchGeneration++;
    this.imageSearchLoading = false;
  }
}
