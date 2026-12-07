# Diagrama de classes UML

O diagrama representa as classes centrais do domínio e as principais camadas da API.

```mermaid
classDiagram
    class Computador {
      +Long id
      +String patrimonio
      +String marca
      +String modelo
      +String numeroSerie
      +String localizacao
      +LocalDateTime criadoEm
    }

    class Manutencao {
      +Long id
      +String defeito
      +LocalDate dataAbertura
      +LocalDate previsaoSaida
      +LocalDate dataConclusao
      +String solucao
      +StatusManutencao status
    }

    class StatusManutencao {
      <<enumeration>>
      PENDENTE
      EM_MANUTENCAO
      CONCLUIDA
    }

    class ComputadorController
    class ManutencaoController
    class DashboardController
    class ComputadorService
    class ManutencaoService
    class DashboardService
    class ComputadorRepository
    class ManutencaoRepository

    Computador "1" --> "0..*" Manutencao : possui
    Manutencao --> StatusManutencao
    ComputadorController --> ComputadorService
    ComputadorController --> ManutencaoService
    ManutencaoController --> ManutencaoService
    DashboardController --> DashboardService
    ComputadorService --> ComputadorRepository
    ManutencaoService --> ManutencaoRepository
    ManutencaoService --> ComputadorService
    DashboardService --> ComputadorRepository
    DashboardService --> ManutencaoRepository
```
