package br.com.projetointegrador.manutencao.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "manutencoes")
public class Manutencao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "computador_id", nullable = false)
    private Computador computador;

    @Column(nullable = false, length = 1000)
    private String defeito;

    @Column(name = "data_abertura", nullable = false)
    private LocalDate dataAbertura;

    @Column(name = "previsao_saida")
    private LocalDate previsaoSaida;

    @Column(name = "data_conclusao")
    private LocalDate dataConclusao;

    @Column(length = 1500)
    private String solucao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusManutencao status = StatusManutencao.PENDENTE;

    protected Manutencao() {}

    public Manutencao(Computador computador, String defeito, LocalDate dataAbertura) {
        this.computador = computador;
        this.defeito = defeito;
        this.dataAbertura = dataAbertura;
    }

    public Long getId() { return id; }
    public Computador getComputador() { return computador; }
    public String getDefeito() { return defeito; }
    public void setDefeito(String defeito) { this.defeito = defeito; }
    public LocalDate getDataAbertura() { return dataAbertura; }
    public LocalDate getPrevisaoSaida() { return previsaoSaida; }
    public LocalDate getDataConclusao() { return dataConclusao; }
    public String getSolucao() { return solucao; }
    public StatusManutencao getStatus() { return status; }
    public void atualizar(String defeito, LocalDate dataAbertura, LocalDate previsaoSaida,
                          LocalDate dataConclusao, String solucao, StatusManutencao status) {
        this.defeito = defeito;
        this.dataAbertura = dataAbertura;
        this.previsaoSaida = previsaoSaida;
        this.dataConclusao = dataConclusao;
        this.solucao = solucao;
        this.status = status;
    }
}
