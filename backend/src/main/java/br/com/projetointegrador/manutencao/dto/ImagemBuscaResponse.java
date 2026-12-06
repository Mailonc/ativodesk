package br.com.projetointegrador.manutencao.dto;

import java.util.List;

public record ImagemBuscaResponse(List<ImagemResponse> results, boolean available, String message) {}
