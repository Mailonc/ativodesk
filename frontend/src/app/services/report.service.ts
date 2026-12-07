import { Injectable } from '@angular/core';
import { strToU8, zipSync } from 'fflate';
import { Computer, Maintenance } from '../models';

@Injectable({ providedIn: 'root' })
export class ReportService {
  exportComputers(computers: Computer[]): void {
    this.exportCsv('relatorio-computadores.csv', [
      ['Patrimônio', 'Marca', 'Modelo', 'Número de série', 'Localização', 'Criado em'],
      ...computers.map((computer) => [
        computer.patrimonio,
        computer.marca,
        computer.modelo,
        computer.numeroSerie,
        computer.localizacao,
        computer.criadoEm
      ])
    ]);
  }

  exportMaintenances(maintenances: Maintenance[]): void {
    this.exportCsv('relatorio-manutencoes.csv', [
      ['Patrimônio', 'Equipamento', 'Defeito', 'Abertura', 'Previsão de saída', 'Conclusão', 'Solução', 'Status'],
      ...maintenances.map((maintenance) => [
        maintenance.patrimonio,
        maintenance.equipamento,
        maintenance.defeito,
        maintenance.dataAbertura,
        maintenance.previsaoSaida ?? '',
        maintenance.dataConclusao ?? '',
        maintenance.solucao ?? '',
        maintenance.status
      ])
    ]);
  }

  exportCsv(fileName: string, rows: string[][]): void {
    const csv = rows.map((row) => row.map((value) => this.escapeCell(value)).join(';')).join('\r\n');
    const blob = new Blob(['\uFEFF', csv], { type: 'text/csv;charset=utf-8' });
    this.download(fileName, blob);
  }

  exportExcel(fileName: string, sheetName: string, rows: (string | number)[][]): void {
    const sheet = rows.map((row, rowIndex) =>
      `<row r="${rowIndex + 1}">${row.map((value, columnIndex) => {
        const address = `${this.columnName(columnIndex + 1)}${rowIndex + 1}`;
        return `<c r="${address}" t="inlineStr"><is><t xml:space="preserve">${this.escapeXml(String(value))}</t></is></c>`;
      }).join('')}</row>`
    ).join('');
    const workbookFiles = {
      '[Content_Types].xml': strToU8('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
        '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">' +
        '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>' +
        '<Default Extension="xml" ContentType="application/xml"/>' +
        '<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>' +
        '<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>'),
      '_rels/.rels': strToU8('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
        '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' +
        '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>'),
      'xl/workbook.xml': strToU8('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
        '<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" ' +
        'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">' +
        `<sheets><sheet name="${this.escapeXml(sheetName)}" sheetId="1" r:id="rId1"/></sheets></workbook>`),
      'xl/_rels/workbook.xml.rels': strToU8('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
        '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' +
        '<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>'),
      'xl/worksheets/sheet1.xml': strToU8('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
        '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>' +
        sheet + '</sheetData></worksheet>')
    };
    const content = zipSync(workbookFiles);
    const buffer = new ArrayBuffer(content.byteLength);
    new Uint8Array(buffer).set(content);
    this.download(fileName, new Blob([buffer], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    }));
  }

  private download(fileName: string, blob: Blob): void {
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

  private escapeXml(value: string): string {
    return value.replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\uFFFE\uFFFF]/g, '')
      .replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;').replaceAll("'", '&apos;');
  }

  private columnName(column: number): string {
    let result = '';
    while (column > 0) {
      const remainder = (column - 1) % 26;
      result = String.fromCharCode(65 + remainder) + result;
      column = Math.floor((column - 1) / 26);
    }
    return result;
  }
}
