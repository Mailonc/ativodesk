# API REST

Base local: `http://localhost:8080/api`. Os corpos usam JSON e datas no formato ISO `YYYY-MM-DD`. Campos inválidos geram `400`; recurso ausente gera `404`; conflito de regra (por exemplo, patrimônio duplicado) gera `409`. Respostas de erro têm o formato `timestamp`, `status`, `erro` e `mensagem`.

## Computadores

| Método | Caminho | Descrição |
|---|---|---|
| `GET` | `/computadores` | Lista computadores. Pesquisa opcional: `?busca=termo` (patrimônio, marca, modelo, série ou localização). |
| `GET` | `/computadores/{id}` | Consulta um computador. |
| `POST` | `/computadores` | Cadastra (retorna `201 Created`). |
| `PUT` | `/computadores/{id}` | Atualiza os dados de identificação. |
| `GET` | `/computadores/{id}/manutencoes` | Histórico por computador. |

Exemplo de criação:

```json
{
  "patrimonio": "TI-001",
  "marca": "Dell",
  "modelo": "Latitude 5440",
  "numeroSerie": "ABC123",
  "localizacao": "Sala administrativa"
}
```

Todos os campos são obrigatórios. Patrimônio tem no máximo 40 caracteres, marca 80, modelo e série 100 cada e localização 120.

As respostas de computador incluem `imagem` (objeto de referência ou `null`). Para selecionar uma imagem apresentada pela pesquisa, envie `imagemId` com os demais dados e `imagemPadrao: false`. Para salvar sem imagem ou remover uma imagem existente, envie `imagemPadrao: true`. Se esses campos forem omitidos numa atualização antiga, a imagem atual é preservada.

## Pesquisa de imagens

| Método | Caminho | Descrição |
|---|---|---|
| `GET` | `/imagens/pesquisa?marca=HP&modelo=EliteBook%20840%20G8` | Pesquisa Openverse e Wikimedia Commons; retorna candidatos com licença aberta, `id`, `url`, `thumbnailUrl`, `sourceUrl`, autoria, atribuição, licença, provedor e `officialSource`. |

Parâmetros obrigatórios: `marca` e `modelo`. `atualizar=true` ignora o cache e força nova consulta; é usado pelo botão **Buscar novamente**. O backend consulta variações de marca/modelo e aliases explícitos, limita as consultas a quatro termos e combina os provedores em paralelo. A relevância exige correspondência do modelo no título e da marca (com exceção de códigos longos exatos); resultados de variantes diferentes são descartados.

O campo `available` informa se pelo menos uma fonte respondeu; `results` pode estar vazio e `message` explica ausência/falha. São aceitas licenças `CC BY`, `CC BY-SA`, `CC0` e `PDM`. Resultados positivos ficam em cache por 24 horas, vazios por 10 minutos e falhas por 1 minuto, até 256 combinações em memória. Falhas externas retornam lista vazia e não afetam `POST`/`PUT /computadores`. A seleção só aceita um ID retornado para a mesma marca/modelo; um ID inválido não bloqueia a gravação, que pode seguir com a imagem padrão.

Exemplo de campos opcionais na criação/atualização:

```json
{
  "patrimonio": "TI-001",
  "marca": "HP",
  "modelo": "EliteBook 840 G8",
  "numeroSerie": "ABC123",
  "localizacao": "Sala administrativa",
  "imagemId": "id-retornado-pela-pesquisa",
  "imagemPadrao": false
}
```

Uma imagem sempre representa o modelo, não o item físico. Fontes oficiais só recebem prioridade quando a licença informada também é permitida. Confira a licença e a fonte antes de redistribuir imagens; os resultados comunitários não afirmam que o fabricante publicou a imagem.

## Manutenções

| Método | Caminho | Descrição |
|---|---|---|
| `GET` | `/manutencoes` | Lista manutenções, mais recentes primeiro. |
| `GET` | `/manutencoes/{id}` | Consulta uma manutenção. |
| `POST` | `/manutencoes` | Registra manutenção (retorna `201 Created`). |
| `PUT` | `/manutencoes/{id}` | Atualiza defeito, datas, solução e status; o vínculo não pode ser transferido. |

Exemplo em andamento:

```json
{
  "computadorId": 1,
  "defeito": "Equipamento não inicia",
  "dataAbertura": "2026-12-06",
  "previsaoSaida": "2026-12-12",
  "dataConclusao": null,
  "solucao": null,
  "status": "EM_MANUTENCAO"
}
```

Status aceitos: `PENDENTE`, `EM_MANUTENCAO`, `CONCLUIDA`. `previsaoSaida` é opcional e deve ser igual ou posterior à `dataAbertura`; não informá-la mantém compatibilidade com clientes existentes. Para concluir, envie `dataConclusao` e `solucao`; a data de conclusão deve ser igual ou posterior à abertura. Manutenções não concluídas não devem ter data de conclusão. A API retorna `previsaoSaida` (ou `null`).

## Relatórios

A área **Relatórios** usa `GET /api/computadores` e `GET /api/manutencoes`, portanto exibe os registros persistidos no banco configurado para a API. Filtros de período usam a data de cadastro do computador ou a data de abertura da manutenção; patrimônio, marca e modelo são aplicados em ambos os relatórios, e o status é aplicado às manutenções. Uma manutenção não concluída cuja previsão de saída já passou é apresentada como `ATRASADA`; sem previsão, não é classificada como atrasada. A interface exporta o relatório ativo em CSV e XLSX; PDF e impressão usam o diálogo de impressão do navegador.

## Dashboard

`GET /dashboard` retorna:

```json
{
  "totalComputadores": 0,
  "totalManutencoes": 0,
  "pendentes": 0,
  "emManutencao": 0,
  "concluidas": 0
}
```

## Erro de validação

```json
{
  "timestamp": "2026-12-06T15:00:00Z",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "patrimonio: não deve estar em branco"
}
```
