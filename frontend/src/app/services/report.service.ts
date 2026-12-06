import { Injectable } from '@angular/core';
import { Computer, Maintenance } from '../models';

@Injectable({ providedIn: 'root' })
export class ReportService {
  exportComputers(computers: Computer[]): void {
    const rows = [
      ['Patrimônio', 'Marca', 'Modelo', 'Número de série', 'Localização', 'Criado em'],
      ...computers.map((computer) => [
        computer.patrimonio,
        computer.marca,
        computer.modelo,
        computer.numeroSerie,
        computer.localizacao,
        computer.criadoEm
      ])
    ];
    this.downloadCsv('relatorio-computadores.csv', rows);
  }

  exportMaintenances(maintenances: Maintenance[]): void {
    const rows = [
      ['Patrimônio', 'Equipamento', 'Defeito', 'Abertura', 'Conclusão', 'Solução', 'Status'],
      ...maintenances.map((maintenance) => [
        maintenance.patrimonio,
        maintenance.equipamento,
        maintenance.defeito,
        maintenance.dataAbertura,
        maintenance.dataConclusao ?? '',
        maintenance.solucao ?? '',
        maintenance.status
      ])
    ];
    this.downloadCsv('relatorio-manutencoes.csv', rows);
  }

  private downloadCsv(fileName: string, rows: string[][]): void {
    const csv = rows.map((row) => row.map((value) => this.escapeCell(value)).join(';')).join('\r\n');
    const blob = new Blob(['\uFEFF', csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  private escapeCell(value: string): string {
    const safeValue = /^[\t\r\n ]*[=+\-@]/.test(value) ? `'${value}` : value;
    return `"${safeValue.replaceAll('"', '""')}"`;
  }
}
