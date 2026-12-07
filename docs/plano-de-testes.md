# Plano de testes

## Automatizados disponíveis

Os testes de integração em `backend/src/test/java/br/com/projetointegrador/manutencao/ApiIntegrationTest.java` usam Spring Boot, MockMvc e H2 em memória (isolado do banco local persistente):

1. Criar computador válido retorna `201` e normaliza patrimônio para maiúsculas; criar duplicado sem diferenciar caixa retorna `409`.
2. Campos obrigatórios inválidos retornam `400` com corpo de erro.
3. Pesquisa, edição e leitura por ID preservam os dados e atualizam os totais do dashboard.
4. CORS permite o preflight da origem do navegador integrado do VS Code em `http://localhost:43607`, além dos endereços locais do frontend.
5. Criar manutenção, alterar status, validar conclusão, persistir solução e consultar histórico.
6. Dashboard contabiliza status após operações de manutenção.
7. Pesquisar imagem com licenças abertas, ordenar fonte oficial quando identificada, armazenar referência selecionada e permitir cadastro sem imagem.
8. Repetir marca/modelo com diferenças de caixa/espaços reutiliza cache; falha do provedor retorna estado indisponível sem impedir cadastro.
9. Criar manutenção com previsão de saída retorna e persiste a data; previsão anterior à abertura retorna `409`, e clientes que omitem o campo continuam compatíveis.

Executar com `cd backend && mvn test`. A compilação estrita do Angular valida TypeScript e templates com `cd frontend && npm run build`.

## Casos funcionais para validação manual

| ID | Cenário | Resultado esperado |
|---|---|---|
| CT-01 | Abrir painel sem registros | Indicadores exibem zero e estados vazios são apresentados. |
| CT-02 | Cadastrar computador completo | Ativo aparece na listagem e no total do dashboard. |
| CT-03 | Cadastrar patrimônio já usado, alterando caixa | API recusa o cadastro e a interface mostra mensagem de conflito. |
| CT-04 | Pesquisar por patrimônio, modelo ou localização | Lista apresenta somente os itens correspondentes. |
| CT-05 | Editar computador existente | Dados atualizados aparecem na listagem e a unicidade é mantida. |
| CT-06 | Registrar manutenção pendente/em andamento | Registro aparece na listagem, no histórico do ativo e nos indicadores. |
| CT-07 | Concluir sem solução ou data de conclusão | Interface valida o formulário e API recusa os dados incompletos. |
| CT-08 | Concluir com solução e data igual/posterior à abertura | Status, solução e datas persistem; dashboard atualiza os totais. |
| CT-09 | Tentar conclusão anterior à abertura | API responde conflito com mensagem explicativa. |
| CT-10 | Consultar histórico do computador | Atendimentos são listados do mais recente para o mais antigo. |
| CT-11 | Acessar endpoint com ID inexistente | API retorna `404` com mensagem de recurso não encontrado. |
| CT-12 | Redimensionar a interface para tela móvel | Navegação, formulários e tabelas permanecem utilizáveis. |
| CT-13 | Exportar computadores e manutenções pelas páginas existentes | Cada botão baixa CSV UTF-8 do resultado/filtro exibido. |
| CT-14 | Reiniciar serviços e consultar ativo/manutenção existentes | Dados permanecem no H2 em arquivo. |
| CT-15 | Preencher marca e modelo no cadastro | Busca automática mostra imagem ilustrativa, origem e licença; usuário confirma ou escolhe outro resultado. |
| CT-16 | Deixar imagem sem seleção ou interromper provedor de busca | SVG padrão aparece e o cadastro continua sem referência de imagem. |
| CT-17 | Cadastrar computador com imagem confirmada | URL, origem, autor e licença ficam no H2 e retornam em computador e manutenção. |
| CT-18 | Ver inventário, detalhes/histórico e manutenção | Mesma imagem ilustrativa aparece nos três contextos com links de atribuição. |
| CT-19 | Repetir busca da mesma marca/modelo | Cache por resultado/falha evita chamadas repetidas; `atualizar=true` ignora o cache. |
| CT-20 | Buscar os oito modelos documentados no laudo | Só candidatos com licença permitida e título correspondente aparecem; resultados vazios usam a imagem padrão sem bloquear cadastro. |
| CT-21 | Escolher um candidato, confirmar e salvar; depois reiniciar serviços | Origem, título, URL, autoria e licença permanecem no H2 e aparecem no inventário, detalhes e manutenção. |
| CT-22 | Usar **Buscar novamente** depois de uma busca | O frontend envia `atualizar=true`, mostra carregamento e atualiza prévia/resultados após sucesso ou falha. |
| CT-23 | Abrir **Relatórios** com computadores/manutenções persistidos | Indicadores e tabelas correspondem às respostas atuais de `GET /api/computadores` e `GET /api/manutencoes`; erro de API é informado sem dados de exemplo. |
| CT-24 | Filtrar relatórios por datas, patrimônio, marca e modelo | Equipamentos são filtrados por data de cadastro e manutenções por data de abertura, mantendo correspondência pelos dados relacionados do computador. |
| CT-25 | Filtrar manutenções por pendente, em andamento, concluída e atrasada | Cada status apresenta os registros correspondentes; atraso considera previsão anterior à data local atual e status não concluído. |
| CT-26 | Exportar cada relatório em CSV e Excel após filtrar | Arquivos refletem a aba e os filtros selecionados, com datas/status e texto acentuado preservados. |
| CT-27 | Acionar **Salvar PDF** e **Imprimir** | O diálogo de impressão apresenta somente o relatório, em layout legível; salvar como PDF produz o documento filtrado. |
| CT-28 | Usar relatórios em viewport móvel | Filtros e ações quebram em linhas; tabelas podem ser percorridas horizontalmente sem quebrar a navegação. |

## Ambientes e dados

Os testes automatizados usam H2 em memória e transações revertidas, sem tocar no H2 persistente. Os casos manuais ponta a ponta devem usar registros identificáveis de QA, sem informações pessoais ou credenciais reais; o resultado da execução realizada está em [laudo de qualidade](laudo-qualidade.md).
