# Laudo técnico de qualidade — AtivoDesk

**Data da execução:** 06/12/2026

**Escopo:** aplicação local Angular + Spring Boot + H2, testes REST e navegador, incluindo a origem do navegador integrado do VS Code.

## Ambiente e processos

| Componente | Versão/estado observado |
|---|---|
| Java | OpenJDK 25.0.5.1; o Maven compila para o target Java 21 definido no POM |
| Maven | 3.8.7 |
| Node.js / npm | 26.13.1 / 11.20.0 |
| Angular CLI / framework | 22.3.0 / 22.3.2 |
| Spring Boot | 3.5.7 |
| H2 | 2.3.232 |

Na inspeção inicial, a porta `4200` pertencia a um `ng serve` deste projeto, a `8080` não tinha listener e `11434` respondia HTTP 200 para o endpoint local do Ollama. O processo Angular antigo foi identificado pelo PID e diretório de trabalho do frontend e substituído; nenhum processo de outro projeto foi encerrado. O Ollama permaneceu ativo e não há referência ou dependência dele no código, Maven ou Angular.

Os registros do browser mostravam `ERR_CONNECTION_REFUSED` para a API quando não havia serviço em `8080`. Após a inicialização gerenciada, os logs do Spring confirmaram Tomcat em `8080`, conexão Hikari ao `jdbc:h2:file:./data/manutencao-db` e inicialização concluída sem exceções. A origem `http://localhost:4200` recebeu `Access-Control-Allow-Origin` e chamadas do browser foram concluídas sem proxy.

## Causas identificadas e correções

1. **Atualização de tela no Angular zoneless:** Angular 22 usa modo zoneless por padrão. Os componentes alteravam propriedades em callbacks manuais de `subscribe()` sem notificar a detecção de mudanças. Foi possível observar `loading=false`/`saving=false` no componente enquanto a tela ainda mostrava o estado anterior. O inventário, dashboard e manutenção agora chamam `ChangeDetectorRef.markForCheck()` nas respostas assíncronas. Os formulários de computador e manutenção encerram `saving` com `finalize()` em sucesso, erro ou cancelamento da subscription.
2. **Relatórios ausentes:** adicionada exportação CSV UTF-8 de computadores e de manutenções (respeitando pesquisa/filtro), com escape de campos e proteção contra fórmulas de planilha.
3. **Isolamento de testes:** os testes Spring usavam a configuração persistente padrão. Agora usam H2 em memória e transações revertidas, para não ler, disputar ou modificar o banco de trabalho.
4. **Execução sem gerenciamento:** adicionados `start.sh`, `stop.sh` e `status.sh`. Os scripts controlam somente PIDs cujo comando e diretório correspondem ao projeto, escrevem logs em `.runtime/logs/`, recusam portas ocupadas por processos não gerenciados e não encerram o Ollama.
5. **Busca automática de imagens:** a primeira versão consultava apenas Openverse em uma consulta e mantinha resultados vazios em cache por 24 horas. O índice não retornou o Samsung XE310XBA; não era falha do H2 ou do cadastro, mas limitação de cobertura, agravada pela falta de variações e de renovação manual. A busca agora combina Openverse e Wikimedia Commons, tenta variações/aliases, exige correspondência do modelo no título, filtra licenças permitidas e oferece **Buscar novamente**. Resultados vazios expiram em 10 minutos e podem ser renovados imediatamente. A operação de salvar permanece independente da busca.

O contrato REST e os serviços de domínio estavam alinhados: `POST /api/computadores` retorna `201`, os campos correspondem aos DTOs, patrimônio duplicado retorna `409`, e as regras de conclusão de manutenção são validadas no backend. Não foi necessário configurar proxy ou alterar endpoints.

## Testes executados

### Automatizados

- `cd backend && mvn test`: **10 testes, 0 falhas, 0 erros** na validação final. Inclui cadastro sem imagem, cache/seleção e falha dos provedores, CRUD, CORS, manutenção e dashboard. Os testes usam H2 em memória (`jdbc:h2:mem:manutencao-tests`) e respostas controladas somente no teste automatizado; a comprovação real está separada abaixo.
- `cd frontend && npm run build`: **concluído com sucesso**, sem erros de template ou TypeScript.
- O `frontend/package.json` não define script de testes automatizados; os fluxos Angular foram verificados na interface real com o backend ativo.
- `bash -n start.sh stop.sh status.sh`: **aprovado**. `shellcheck` não está instalado neste ambiente.

### Ponta a ponta real do ciclo inicial, sem mocks de API

O cadastro e as operações abaixo foram feitos pela interface em `http://localhost:4200`, usando a API Spring Boot real e o arquivo H2 persistente:

| Registro | Dados de teste confirmados |
|---|---|
| Computador ID `10` | Patrimônio `QA-E2E-20261206-1613`; série `QA-SN-20261206-1613`; modelo atualizado para `AtivoDesk Teste FullStack Editado`; localização `Laboratório QA - Atualizado` |
| Manutenção ID `4` | Computador ID `10`; defeito `Teste funcional QA - falha de inicialização`; aberta e concluída em `2026-12-06`; solução `Substituição do cabo de alimentação no teste QA`; status final `CONCLUIDA` |

Resultados observados:

- Cadastro real retornou sucesso na interface; o computador apareceu na listagem e foi encontrado pela pesquisa.
- Uma segunda tentativa com o mesmo patrimônio em minúsculas recebeu `409 Conflict`, mostrou a mensagem de duplicidade e reabilitou o botão Salvar.
- A edição persistiu modelo e localização atualizados.
- A manutenção foi cadastrada como pendente, alterada para `EM_MANUTENCAO` e concluída pela interface com data e solução.
- Histórico do computador exibiu a manutenção e a solução.
- No momento desse ciclo inicial, o dashboard mostrou **1 computador, 1 manutenção concluída e 0 pendentes/em andamento**; os mesmos valores vieram de `GET /api/dashboard`. Os testes de imagem posteriores adicionaram registros QA, descritos abaixo.
- Os controles de relatório produziram CSV com os dados reais consultados pela tela: `relatorio-computadores.csv` e `relatorio-manutencoes.csv`. O conteúdo/colunas e os nomes dos arquivos foram inspecionados no browser. A ponte do browser usada nesta sessão não reportou um evento de download separado; a validação de abertura do arquivo em LibreOffice continua indicada abaixo.
- Após `./stop.sh` seguido de `./start.sh`, os IDs `10` e `4` continuaram retornando pela API, os contadores permaneceram iguais e a interface voltou a exibir os registros. O arquivo `backend/data/manutencao-db.mv.db` permaneceu presente (45.056 bytes na verificação).

Esses registros são dados de QA inseridos de verdade, não respostas simuladas. Foram mantidos no H2 para permitir confirmar persistência e estão claramente identificados pelos prefixos `QA-`.

## Adendo — busca multifuente e verificação final (06/12/2026)

### Diagnóstico, fontes e permissões

- Consultas reais no Openverse não encontraram `XE310XBA`, inclusive sem filtro de licença. A causa foi cobertura insuficiente do índice; a versão anterior fazia uma única consulta e mantinha resposta vazia em cache por 24 horas, sem botão de renovação.
- A implementação atual pesquisa [Openverse](https://api.openverse.org/v1/images/) e [Wikimedia Commons](https://commons.wikimedia.org/w/api.php) no backend, com termos alternativos. O alias `Samsung XE310XBA` → `Samsung Chromebook 4`/`Chromebook 4 XE310XBA` baseia-se na [página oficial de suporte Samsung](https://www.samsung.com/us/support/model/XE310XBA-K01US/), que identifica o aparelho como Chromebook 4. A página exibe imagem oficial, mas não foi localizada licença pública permissiva; a imagem não foi copiada nem integrada.
- Open Icecat foi avaliado. As páginas oficiais de [registro](https://icecat.biz/en/registration), [parceiros](https://icecat.biz/en/menu/channelpartners) e [termos](https://icecat.biz/en/menu/disclaimer) indicam necessidade de registro/condições de acesso e responsabilidade do usuário sobre o uso. Sem credenciais e sem confirmação de participação/licença dos fabricantes para cada modelo, não foi integrado nem usado para afirmar cobertura.
- O filtro aceita `CC BY`, `CC BY-SA`, `CC0` e `PDM`. A relevância exige a marca e a frase completa do modelo no título (ou código longo exato); a descrição não transforma outra variante em correspondência. Candidatos são ordenados por fonte oficial permitida, relevância e miniatura. Openverse e Commons são fontes de mídia licenciada, não catálogos universais de produtos.
- Cache: candidatos positivos 24 h, ausência de resultados 10 min, falhas 1 min, até 256 combinações em memória. **Buscar novamente** envia `atualizar=true` para contornar o cache. Timeouts configurados: conexão 3 s e leitura 5 s. Falhas e ausência de imagem nunca bloqueiam o cadastro.

### Resultados reais por modelo

Os oito casos abaixo foram preenchidos no formulário Angular em `http://localhost:4200`; cada busca atingiu o backend em `http://localhost:8080` e retornou HTTP 200. Não foram usadas respostas simuladas para estas buscas.

| Marca e modelo | Resultado elegível observado | Fonte/licença e ressalva |
|---|---|---|
| Samsung Chromebook XE310XBA | Nenhum | Imagem padrão. O alias Chromebook 4 também não encontrou candidato licenciado correspondente. |
| Positivo Master N1011 | Nenhum | Imagem padrão. |
| Dell OptiPlex 7010 | `Dell Optiplex 7010 DT (Front)` | Wikimedia Commons, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). O título especifica variante DT; não deve ser apresentada como imagem de outros formatos físicos. |
| Lenovo ThinkPad T480 | Nenhum | Imagem padrão. |
| Acer Aspire 5 | Nenhum | Imagem padrão; variantes Acer não correspondentes foram rejeitadas pelo filtro estrito. |
| HP EliteBook 840 G8 | `HP EliteBook 840 G8` | Wikimedia Commons, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), autor Infinatious; [página do arquivo](https://commons.wikimedia.org/wiki/File:HP_EliteBook_840_G8.png). |
| Samsung Galaxy Book 2 | Nenhum | Imagem padrão. |
| ASUS VivoBook X1500 | Nenhum | Imagem padrão. |

Nenhum resultado significa que as fontes consultadas não ofereceram candidato com licença permitida e correspondência suficiente; não prova inexistência de imagens em outros locais. A imagem Dell é uma variante DT explícita. Não foi encontrado resultado oficial de fabricante com licença adequada entre os oito candidatos.

### Fluxo Angular, persistência e estado final

- O botão **Buscar novamente** foi testado no navegador para `ASUS VivoBook X1500`: a chamada com `atualizar=true` retornou HTTP 200 e a interface continuou mostrando a imagem padrão com a mensagem de ausência, sem travar.
- Para `HP EliteBook 840 G8`, o formulário mostrou o resultado Commons, permitiu selecioná-lo e confirmá-lo e então criou, pela interface, o computador **ID 13**, patrimônio `QA-IMG-E2E-20260629-01`, série `QA-IMG-E2E-SN-20260629-01`. O `POST /api/computadores` retornou **201**. A resposta e o `GET` posterior continham a imagem `wikimedia-115073042`, URLs original/miniatura/fonte, título, autoria, licença `CC BY-SA 4.0` e atribuição.
- Foi criada pela interface a manutenção **ID 7**, vinculada ao computador 13, defeito `QA visual: imagem HP EliteBook 840 G8 na manutencao`, status `PENDENTE`. O `POST /api/manutencoes` retornou **201** e trouxe a mesma referência de imagem. A listagem mostrou miniatura, identificação ilustrativa, licença e link da fonte.
- No modal de detalhes/histórico do computador, a imagem carregou com `naturalWidth=960`, `naturalHeight=887`; fonte, licença e manutenção associada apareceram. A listagem de manutenção carregou a mesma miniatura com `naturalWidth=960`.
- Após reiniciar com `./stop.sh` e `./start.sh`, `./status.sh` confirmou HTTP 200 em `4200` e `8080`. Depois de criar a manutenção, um segundo reinício confirmou pelo `GET /api/manutencoes` que o ID 7, computador 13 e a imagem `wikimedia-115073042` (Wikimedia Commons, CC BY-SA 4.0) persistiram no H2. Após o restart, o browser recarregou inventário e manutenções e exibiu a miniatura Commons em ambos.
- Os registros novos são dados reais de QA e foram mantidos no H2: computador `QA-IMG-E2E-20260629-01` e manutenção `QA visual: imagem HP EliteBook 840 G8 na manutencao`. Ao final desta validação, a interface mostrou 4 computadores e 4 manutenções. Nenhum registro existente foi removido.
- Uma miniatura Openverse de um registro de QA anterior ainda gera `ERR_BLOCKED_BY_ORB` no navegador. Isso confirma a limitação de URLs remotas legadas; o frontend tenta a URL original e, em última instância, exibe o SVG local. O novo resultado Commons usado nesta validação carregou em miniatura redimensionada de 960 px.

Os resultados abertos exigem atribuição e cumprimento da licença indicada na página de origem. Resultados comunitários não afirmam que o fabricante publicou a imagem nem que ela representa a configuração exata do computador físico.

## Adendo — CORS da janela integrada e revalidação (06/12/2026)

- **Causa do bloqueio no navegador:** a página aberta pelo navegador integrado do VS Code usava a origem `http://localhost:43607`, diferente da origem `http://localhost:4200` do Angular. A API respondia normalmente, mas o preflight CORS para `43607` retornava `403 Invalid CORS request`, impedindo o navegador de carregar dados e salvar alterações.
- **Correção:** o backend agora lê `CORS_ALLOWED_ORIGIN_PATTERNS`; a configuração local permite portas loopback dinâmicas em `localhost` e `127.0.0.1`. Essa abrangência é apenas para desenvolvimento local; em produção, deve ser substituída por origens HTTPS explícitas.
- **Preflight real após a correção:** `OPTIONS /api/computadores` retornou HTTP `200` e `Access-Control-Allow-Origin` correspondente para `http://localhost:4200`, `http://localhost:43607` e `http://127.0.0.1:43607`.
- **Integração real:** a janela em `http://localhost:43607/computadores` carregou os cinco computadores do H2. Pela interface foram exercitados cadastro, pesquisa, edição e manutenção; os dados foram confirmados pela API e permaneceram no banco persistente após os reinícios documentados. O dashboard consultado diretamente retornou 5 computadores, 5 manutenções, 3 pendentes, 1 em manutenção e 1 concluída.
- **Busca de imagem:** o modal de edição de um computador HP mostrou candidato real do Wikimedia Commons para `HP EliteBook 840 G8`, com fonte e licença CC BY-SA 4.0. A ausência de candidato elegível continua usando a imagem padrão e não impede salvar. A API retornou metadados de imagem persistidos para os registros QA que a selecionaram.
- **Verificação dos serviços:** `./status.sh` confirmou HTTP 200 na API `8080` e no Angular `4200`; a porta `43607` continuou pertencendo ao processo Angular associado à janela existente e foi preservada.
- **Memória:** na verificação final, o backend Java usava aproximadamente 347 MB de RSS, o Angular em `4200` cerca de 668 MB e o processo Angular existente em `43607` cerca de 622 MB. O sistema reportava 8,6 GB disponíveis e nenhum uso de swap; essa amostra não substitui um perfil de longo prazo.
- A suíte automatizada de frontend **não está configurada** no projeto. O Angular foi validado por build e por operações reais na interface; não se apresenta o build como teste automatizado nem as respostas de mocks do backend como evidência de integração.

## Estado final dos serviços

`./status.sh` confirmou HTTP 200 nos dois serviços, gerenciados por esta cópia do projeto:

- Frontend: `http://localhost:4200` (loopback).
- API: `http://localhost:8080/api` (loopback).
- Ollama: `11434`, ativo e independente.

Os logs locais de execução estão em `.runtime/logs/backend.log` e `.runtime/logs/frontend.log`; `.runtime/` está ignorado pelo Git.

## Testes com usuários ainda recomendados

- Abrir os CSVs baixados no LibreOffice Calc e confirmar separador/acentos nas configurações locais do Zorin OS.
- Validar teclado, leitores de tela, mensagens de validação e usabilidade em viewport móvel com usuários.
- Confirmar os cenários de indisponibilidade/latência da API em diferentes navegadores.
- Antes de deploy, definir a URL real da API em `frontend/src/environments/environment.production.ts`; o valor atual é apenas `https://api.example.com/api`.
- O sistema não possui autenticação/autorização. Manter apenas local/demonstração até implementar esses controles; nenhum teste de publicação em produção foi realizado.

## Adendo — Relatórios e previsão de saída (07/12/2026)

### Implementação validada

- `mvn -f backend/pom.xml test`: **11 testes, 0 falhas, 0 erros**. Inclui persistência/retorno de `previsaoSaida`, rejeição de previsão anterior à entrada e compatibilidade de requisições sem o novo campo; os testes usam H2 em memória.
- `npm --prefix frontend run build`: **concluído**, sem erros nem avisos de orçamento; bundle inicial observado de 406,71 kB (105,10 kB estimados para transferência).
- `npm --prefix frontend audit --omit=dev`: **0 vulnerabilidades**.
- A aplicação foi iniciada para verificação visual com banco H2 em memória, sem alterar o arquivo H2 local. Via REST foram criados dois ativos QA e quatro manutenções, todos identificados com `QA-REPORT`; os `GET /api/computadores` e `GET /api/manutencoes` retornaram esses registros e a página apresentou 2 equipamentos, 4 manutenções, 3 abertas e 1 atrasada.
- No navegador, o relatório de manutenções exibiu entrada, previsão, saída real e os quatro estados: pendente, em andamento, concluída e atrasada. A previsão passada de uma manutenção não concluída foi classificada como atrasada; a previsão passada da manutenção concluída não foi classificada como atraso.
- Os filtros de período (`03/12/2026`), marca Dell, modelo Latitude 5440 e status em andamento reduziram o resultado a uma linha correspondente. O filtro **Atrasada** também reduziu a tabela a um registro, com patrimônio e datas corretos.
- O CSV foi capturado no navegador com MIME `text/csv;charset=utf-8`, cabeçalhos, acentos e somente a linha filtrada. O Excel produziu MIME XLSX e arquivo ZIP íntegro com as cinco partes mínimas de workbook/planilha; a planilha continha o patrimônio e o status atrasado selecionados.
- No modo de impressão, cabeçalho e tabela permaneceram visíveis, enquanto filtros e ações foram ocultados. Em viewport de 375 px, a largura total não excedeu a viewport; a tabela mantém rolagem horizontal própria.

O driver PostgreSQL está incluído e é selecionado pela URL JDBC; o esquema usa coluna anulável e atualização aditiva para preservar linhas antigas. Não havia serviço PostgreSQL, Docker ou configuração Render neste ambiente; esses destinos não foram publicados nem testados contra infraestrutura real. Para Render/Docker, configure a URL JDBC, credenciais e `PORT` como variáveis de ambiente conforme [README](../README.md). O deploy de produção continua exigindo configurar a URL real da API e CORS.
