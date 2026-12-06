package br.com.projetointegrador.manutencao.model;

import br.com.projetointegrador.manutencao.dto.ImagemResponse;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class ImagemComputador {
    @Column(name = "imagem_id", length = 120)
    private String id;

    @Column(name = "imagem_url", length = 1000)
    private String url;

    @Column(name = "imagem_thumbnail_url", length = 1000)
    private String thumbnailUrl;

    @Column(name = "imagem_source_url", length = 1000)
    private String sourceUrl;

    @Column(name = "imagem_title", length = 500)
    private String title;

    @Column(name = "imagem_creator", length = 300)
    private String creator;

    @Column(name = "imagem_creator_url", length = 1000)
    private String creatorUrl;

    @Column(name = "imagem_license", length = 40)
    private String license;

    @Column(name = "imagem_license_version", length = 30)
    private String licenseVersion;

    @Column(name = "imagem_license_url", length = 1000)
    private String licenseUrl;

    @Column(name = "imagem_attribution", length = 2000)
    private String attribution;

    @Column(name = "imagem_source", length = 100)
    private String source;

    @Column(name = "imagem_official_source")
    private boolean officialSource;

    protected ImagemComputador() {}

    public ImagemComputador(ImagemResponse image) {
        this.id = image.id();
        this.url = image.url();
        this.thumbnailUrl = image.thumbnailUrl();
        this.sourceUrl = image.sourceUrl();
        this.title = image.title();
        this.creator = image.creator();
        this.creatorUrl = image.creatorUrl();
        this.license = image.license();
        this.licenseVersion = image.licenseVersion();
        this.licenseUrl = image.licenseUrl();
        this.attribution = image.attribution();
        this.source = image.source();
        this.officialSource = image.officialSource();
    }

    public String getId() { return id; }
    public String getUrl() { return url; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public String getSourceUrl() { return sourceUrl; }
    public String getTitle() { return title; }
    public String getCreator() { return creator; }
    public String getCreatorUrl() { return creatorUrl; }
    public String getLicense() { return license; }
    public String getLicenseVersion() { return licenseVersion; }
    public String getLicenseUrl() { return licenseUrl; }
    public String getAttribution() { return attribution; }
    public String getSource() { return source; }
    public boolean isOfficialSource() { return officialSource; }
}
