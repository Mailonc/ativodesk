package br.com.projetointegrador.manutencao.dto;

import br.com.projetointegrador.manutencao.model.ImagemComputador;

public record ImagemResponse(
        String id,
        String url,
        String thumbnailUrl,
        String sourceUrl,
        String title,
        String creator,
        String creatorUrl,
        String license,
        String licenseVersion,
        String licenseUrl,
        String attribution,
        String source,
        boolean officialSource
) {
    public static ImagemResponse from(ImagemComputador image) {
        if (image == null) return null;
        return new ImagemResponse(image.getId(), image.getUrl(), image.getThumbnailUrl(), image.getSourceUrl(),
                image.getTitle(), image.getCreator(), image.getCreatorUrl(), image.getLicense(),
                image.getLicenseVersion(), image.getLicenseUrl(), image.getAttribution(), image.getSource(),
                image.isOfficialSource());
    }
}
