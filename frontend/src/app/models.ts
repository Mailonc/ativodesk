export interface Computer {
  id: number;
  patrimonio: string;
  marca: string;
  modelo: string;
  numeroSerie: string;
  localizacao: string;
  criadoEm: string;
  imagem: ComputerImage | null;
}

export interface ComputerInput {
  patrimonio: string;
  marca: string;
  modelo: string;
  numeroSerie: string;
  localizacao: string;
  imagemId: string | null;
  imagemPadrao: boolean;
}

export interface ComputerImage {
  id: string;
  url: string;
  thumbnailUrl: string;
  sourceUrl: string;
  title: string;
  creator: string;
  creatorUrl: string | null;
  license: string;
  licenseVersion: string;
  licenseUrl: string | null;
  attribution: string;
  source: string;
  officialSource: boolean;
}

export interface ImageSearchResponse {
  results: ComputerImage[];
  available: boolean;
  message: string;
}

export type MaintenanceStatus = 'PENDENTE' | 'EM_MANUTENCAO' | 'CONCLUIDA';

export interface Maintenance {
  id: number;
  computadorId: number;
  patrimonio: string;
  equipamento: string;
  defeito: string;
  dataAbertura: string;
  previsaoSaida: string | null;
  dataConclusao: string | null;
  solucao: string | null;
  status: MaintenanceStatus;
  imagem: ComputerImage | null;
}

export interface MaintenanceInput {
  computadorId: number;
  defeito: string;
  dataAbertura: string;
  previsaoSaida: string | null;
  dataConclusao: string | null;
  solucao: string | null;
  status: MaintenanceStatus;
}

export interface DashboardSummary {
  totalComputadores: number;
  totalManutencoes: number;
  pendentes: number;
  emManutencao: number;
  concluidas: number;
}
