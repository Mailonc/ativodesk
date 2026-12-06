package br.com.projetointegrador.manutencao.dto;

public record DashboardResponse(long totalComputadores, long totalManutencoes, long pendentes,
                                long emManutencao, long concluidas) {}
