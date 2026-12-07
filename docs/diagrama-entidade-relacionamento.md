# Diagrama entidade-relacionamento

```mermaid
erDiagram
    COMPUTADOR ||--o{ MANUTENCAO : "possui"

    COMPUTADOR {
        bigint id PK
        varchar patrimonio UK "obrigatório, único"
        varchar marca "obrigatório"
        varchar modelo "obrigatório"
        varchar numero_serie "obrigatório"
        varchar localizacao "obrigatório"
        timestamp criado_em
    }

    MANUTENCAO {
        bigint id PK
        bigint computador_id FK
        varchar defeito "obrigatório"
        date data_abertura "obrigatório"
        date previsao_saida "opcional"
        date data_conclusao "opcional"
        varchar solucao "opcional"
        varchar status "PENDENTE | EM_MANUTENCAO | CONCLUIDA"
    }
```

Cada manutenção referencia exatamente um computador; um computador pode ter nenhuma ou várias manutenções. A aplicação também garante unicidade do patrimônio sem diferenciar caixa.
