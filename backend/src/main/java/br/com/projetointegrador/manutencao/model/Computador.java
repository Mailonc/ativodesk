package br.com.projetointegrador.manutencao.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "computadores", uniqueConstraints = @UniqueConstraint(name = "uk_computador_patrimonio", columnNames = "patrimonio"))
public class Computador {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String patrimonio;

    @Column(nullable = false, length = 80)
    private String marca;

    @Column(nullable = false, length = 100)
    private String modelo;

    @Column(name = "numero_serie", nullable = false, length = 100)
    private String numeroSerie;

    @Column(nullable = false, length = 120)
    private String localizacao;

    @Column(nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @Embedded
    private ImagemComputador imagem;

    protected Computador() {}

    public Computador(String patrimonio, String marca, String modelo, String numeroSerie, String localizacao) {
        this.patrimonio = patrimonio;
        this.marca = marca;
        this.modelo = modelo;
        this.numeroSerie = numeroSerie;
        this.localizacao = localizacao;
    }

    public Long getId() { return id; }
    public String getPatrimonio() { return patrimonio; }
    public void setPatrimonio(String patrimonio) { this.patrimonio = patrimonio; }
    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }
    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
    public String getNumeroSerie() { return numeroSerie; }
    public void setNumeroSerie(String numeroSerie) { this.numeroSerie = numeroSerie; }
    public String getLocalizacao() { return localizacao; }
    public void setLocalizacao(String localizacao) { this.localizacao = localizacao; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public ImagemComputador getImagem() { return imagem; }
    public void setImagem(ImagemComputador imagem) { this.imagem = imagem; }
}
