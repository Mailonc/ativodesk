# AtivoDesk — Gerenciamento de Manutenção de Computadores

Aplicação web para inventariar computadores e acompanhar o ciclo de manutenção, desenvolvida como base para o Projeto Integrador II de Engenharia de Software.

## Funcionalidades

- Cadastro, listagem, pesquisa e edição de computadores.
- Identificação por patrimônio (único, sem distinção entre maiúsculas/minúsculas), marca, modelo, número de série e localização.
- Registro e atualização de manutenções associadas a um computador.
- Defeito, datas de abertura, previsão de saída e conclusão, solução aplicada e status `PENDENTE`, `EM_MANUTENCAO` ou `CONCLUIDA`.
- Histórico de manutenção acessível pelo inventário.
- Pesquisa automática de imagens licenciadas por marca/modelo, com seleção, atribuição da licença e imagem padrão.
- Imagens ilustrativas no inventário, detalhes e manutenções; a imagem representa o modelo, não o equipamento físico.
- Dashboard com totais de ativos e manutenções por status.
- Área **Relatórios** com indicadores, filtros por período/patrimônio/marca/modelo/status e relatórios de equipamentos e manutenções, incluindo atrasos.
- Exportação CSV e XLSX dos resultados filtrados; impressão e geração de PDF pelo diálogo de impressão do navegador.
- Exportação CSV dos computadores exibidos e das manutenções do filtro selecionado nas páginas atuais.
- Validação no cliente e no servidor; erros da API retornam JSON com status HTTP apropriado.
- H2 em arquivo local para manter os dados entre inicializações.

## Tecnologias

- Java 21, Spring Boot 3.5.7, Spring Web, Spring Data JPA e Bean Validation.
- Maven, H2 2.x e driver PostgreSQL.
- Angular 22, TypeScript 6, HTML e SCSS.

## Pré-requisitos

- JDK 21 ou superior (o Maven compila para Java 21).
- Maven 3.8+.
- Node.js 26+ e npm 11+.

Confira as versões com `java -version`, `mvn -version`, `node --version` e `npm --version`.

## Instalação e execução local

Instale as dependências do frontend uma vez e inicie os dois serviços na raiz:

```bash
npm --prefix frontend ci
./start.sh
./status.sh
```

Abra `http://localhost:4200`; a API responde em `http://localhost:8080/api`. O script compila o JAR, inicia os serviços apenas em interfaces locais e grava logs e PIDs em `.runtime/`. Para consultar os logs, use `tail -f .runtime/logs/backend.log` ou `tail -f .runtime/logs/frontend.log`. `./stop.sh` encerra somente processos cujos PIDs e comandos correspondem a esta cópia do projeto; não encerra processos de outras aplicações nem o Ollama. Se uma porta estiver ocupada por processo não gerenciado, o script informa o conflito e não o encerra.

O primeiro início cria `backend/data/manutencao-db.mv.db`; reinicializações preservam os dados. Para inspecionar o H2, use `http://localhost:8080/h2-console` enquanto o backend estiver rodando:

- JDBC URL: `jdbc:h2:file:./data/manutencao-db`
- Usuário: `sa`
- Senha: em branco (padrão local)

Não há autenticação nesta versão. Mantenha os serviços limitados a uso local/de demonstração até implementar controle de acesso antes de publicar.

## Busca automática de imagens

Ao informar marca e modelo, o Angular consulta `GET /api/imagens/pesquisa`; somente o Spring Boot acessa as fontes externas, sem chaves no navegador:

- [Openverse API](https://api.openverse.org/v1/images/), índice gratuito de mídia com metadados de licença. Na consulta observada em 06/12/2026, os cabeçalhos indicaram limites anônimos de 100 requisições/minuto e 1.000/dia; os limites podem mudar.
- [Wikimedia Commons API](https://commons.wikimedia.org/w/api.php), catálogo comunitário. O backend usa a API de metadados de arquivos e aceita apenas licenças abertas verificáveis.

São feitas consultas com marca/modelo, modelo isolado, variações de espaçamento e aliases específicos documentados. Os resultados só são aceitos se título e marca/modelo corresponderem com rigor; resultados semelhantes de outros modelos são descartados. São permitidas licenças `CC BY`, `CC BY-SA`, `CC0` e `PDM`. Fonte, título, autoria, atribuição e licença são persistidos no H2. Uma fonte oficial do fabricante só recebe prioridade quando o resultado também declara licença permitida; as imagens comunitárias não são apresentadas como oficiais.

O botão **Buscar novamente** força uma nova consulta (`atualizar=true`), ignorando o cache. Resultados positivos ficam em cache por 24 horas, buscas sem resultado por 10 minutos e falhas por 1 minuto; o cache em memória comporta até 256 combinações por instância. A prévia usa miniaturas dos provedores quando disponíveis. Ausência de candidato, indisponibilidade externa ou imagem remota quebrada não impede salvar: o computador pode usar a imagem padrão local. Todas as imagens são identificadas como ilustrativas e não representam o item físico.

### Cobertura observada

Consultas reais pelo formulário Angular, em 06/12/2026:

| Marca e modelo | Resultado elegível |
|---|---|
| Samsung Chromebook XE310XBA | Nenhum; imagem padrão |
| Positivo Master N1011 | Nenhum; imagem padrão |
| Dell OptiPlex 7010 | `Dell Optiplex 7010 DT (Front)`, Wikimedia Commons, CC BY-SA 4.0. O título identifica a variante DT; não representa necessariamente outro formato do OptiPlex 7010. |
| Lenovo ThinkPad T480 | Nenhum; imagem padrão |
| Acer Aspire 5 | Nenhum; imagem padrão |
| HP EliteBook 840 G8 | `HP EliteBook 840 G8`, Wikimedia Commons, CC BY-SA 4.0 |
| Samsung Galaxy Book 2 | Nenhum; imagem padrão |
| ASUS VivoBook X1500 | Nenhum; imagem padrão |

“Nenhum” significa que as fontes não retornaram candidato licenciado com correspondência suficiente nessas consultas; não significa que não existam imagens na internet. A página oficial da [Samsung para XE310XBA-K01US](https://www.samsung.com/us/support/model/XE310XBA-K01US/) identifica o Chromebook 4 e exibe uma imagem, mas não foi localizada uma licença pública que autorize seu uso, então ela não é reutilizada.

O [Open Icecat](https://icecat.biz/en/registration) foi avaliado, mas não integrado: acesso e conteúdo dependem de registro, cobertura de fabricantes participantes e confirmação dos termos/licença por produto. Não há credenciais configuradas. O Ollama também foi testado como normalizador; não melhorou os termos exatos e não é dependência da busca.

O resultado, os limites observados e as restrições de cobertura estão registrados no [laudo de qualidade](docs/laudo-qualidade.md). Antes de redistribuir qualquer imagem, confira a página de origem e cumpra a licença e a atribuição.

## Compilação e testes

```bash
cd backend
mvn test
mvn package
```

```bash
cd frontend
npm ci
npm run build
```

Os testes de integração usam H2 em memória para não tocar nos dados locais; verificam CRUD/pesquisa de computadores, CORS, patrimônio duplicado, manutenção, transições de status, validações, indicadores, cache da busca de imagens e gravação com imagem padrão. O build Angular valida templates e tipos. Os testes manuais ponta a ponta e seus registros identificados estão no [laudo de qualidade](docs/laudo-qualidade.md); consulte também o [plano de testes](docs/plano-de-testes.md).

## Estrutura

```text
backend/
  src/main/java/br/com/projetointegrador/manutencao/
    config/ controller/ dto/ exception/ model/ repository/ service/
  src/main/resources/application.properties
  src/test/
frontend/
  src/app/{pages,services}/
  src/environments/
docs/
  arquitetura.md
  endpoints.md
  diagrama-de-classes.md
  diagrama-entidade-relacionamento.md
  laudo-qualidade.md
  plano-de-testes.md
```

## Configuração local

O perfil padrão mantém o H2 em arquivo para desenvolvimento. O backend aceita:

| Variável | Padrão | Uso |
|---|---|---|
| `PORT` | `8080` | Porta HTTP da API |
| `DATABASE_URL` | `jdbc:h2:file:./data/manutencao-db;DB_CLOSE_ON_EXIT=FALSE;AUTO_RECONNECT=TRUE` | URL JDBC |
| `DATABASE_USERNAME` | `sa` | Usuário do banco |
| `DATABASE_PASSWORD` | vazio | Senha do banco |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | `http://localhost:[*],http://127.0.0.1:[*]` | Padrões de origem permitidos, separados por vírgula |
| `H2_CONSOLE_ENABLED` | `true` | Habilita console H2 (desabilite em implantação pública) |

O endereço local da API fica em `frontend/src/environments/environment.ts`. O build de produção usa `/api`, para que o Angular e a API compartilhem a mesma origem.
O perfil local mantém H2 como padrão; para usar PostgreSQL localmente, informe uma URL JDBC em `DATABASE_URL` e as credenciais em `DATABASE_USERNAME`/`DATABASE_PASSWORD`. No Docker/Render, use as variáveis `SPRING_DATASOURCE_*` descritas na seção de hospedagem. A previsão de saída foi adicionada como coluna anulável, sem exigir preenchimento nos registros existentes.

## Git e GitHub

O repositório remoto é [Mailonc/ativodesk](https://github.com/Mailonc/ativodesk), na branch `main`. As regras do `.gitignore` e `.dockerignore` excluem bancos locais, dependências, artefatos e segredos; nunca versione senhas, tokens ou arquivos de banco.

## Hospedagem no Render com Docker

O [Dockerfile](./Dockerfile) tem três etapas: compila o Angular, compila o Spring Boot com Java 21 e copia o JAR final para uma imagem JRE menor. O build Angular fica dentro de `classpath:/static`; o Spring serve a SPA, a API `/api/**` e encaminha `/computadores` e `/manutencoes` para `index.html`, permitindo atualizar essas páginas. O perfil Docker padrão é `prod`; a execução local existente continua usando H2.

### Criar o serviço

1. No Render, crie um **Web Service** conectado ao repositório, selecione **Docker** como runtime, use a raiz do repositório como diretório e o `Dockerfile` da raiz. Selecione o plano **Free** (512 MB). Neon não compartilha a rede privada do Render; escolha uma região próxima e considere a latência da conexão externa.
2. Configure o health check como `/api/dashboard`. O Render fornece `PORT` automaticamente; não fixe outra porta. O backend escuta em `0.0.0.0`.
3. Crie primeiro um PostgreSQL persistente, configure as variáveis abaixo no painel do serviço (valores secretos nos campos protegidos), e então faça o primeiro deploy.

### Variáveis de ambiente

| Variável | Obrigatória | Valor / observação |
|---|---:|---|
| `SPRING_PROFILES_ACTIVE` | Não | A imagem Docker já usa `prod`; definir explicitamente no painel é recomendado |
| `SPRING_DATASOURCE_URL` | Sim | URL JDBC, exemplo `jdbc:postgresql://HOST:5432/DB?sslmode=require`; mantenha senha fora da URL |
| `SPRING_DATASOURCE_USERNAME` | Sim | Usuário fornecido pelo PostgreSQL |
| `SPRING_DATASOURCE_PASSWORD` | Sim | Senha fornecida pelo PostgreSQL; configure como segredo |
| `CORS_ALLOWED_ORIGIN_PATTERNS` | Não | Vazio por padrão; defina origens HTTPS exatas, separadas por vírgula, somente se o frontend for servido em outro domínio |
| `PORT` | Não configurar | Fornecida pelo Render; localmente o padrão é `8080` |

Para o Neon, copie host, banco, usuário e senha do painel. Use o host (incluindo `-pooler` se escolher a conexão pooled) e configure `SPRING_DATASOURCE_URL` como `jdbc:postgresql://HOST/DB?sslmode=require`; informe o usuário e a senha nas variáveis separadas. Não copie `postgresql://` literalmente como JDBC e nunca coloque credenciais no repositório. Para outro provedor, siga o formato JDBC e os requisitos TLS daquele provedor.

O perfil `prod` exige as três variáveis `SPRING_DATASOURCE_*`, desativa o console H2, limita o pool Hikari a 3 conexões e limita o Tomcat a 20 threads. O esquema é atualizado por Hibernate (`ddl-auto=update`); para dados importantes, planeje migrações versionadas e backup antes de evoluir o modelo.

### PostgreSQL gratuito e limites

**Alternativa recomendada para avaliação: Neon Free.** Na documentação consultada em 06/12/2026, oferece 1 GB por projeto, até 20 GB no total da conta e 100 CU-horas por projeto; o compute escala a zero após 5 minutos sem uso. A documentação não lista prazo de expiração do projeto Free, mas limites e termos podem mudar: mantenha exportações próprias e confirme as condições atuais antes de armazenar dados importantes. Consulte [planos do Neon](https://neon.com/docs/introduction/plans).

**Render Postgres Free não é apropriado como banco permanente:** 1 GB, expiração 30 dias após criação, mais 14 dias de tolerância para upgrade; após esse prazo os dados são apagados. Também não oferece backups no plano gratuito. Veja os [limites oficiais do Render Free](https://render.com/docs/free#free-postgres).

O serviço web gratuito do Render fornece 512 MB e 0,1 CPU, suspende após 15 minutos sem tráfego (o primeiro acesso pode levar cerca de um minuto), usa filesystem efêmero e não aceita disco persistente. Há 750 horas gratuitas por workspace/mês; limites de banda e minutos de build também se aplicam. Esses limites tornam o plano adequado a demonstrações acadêmicas, não a produção com exigência de disponibilidade. Veja [planos de compute](https://render.com/docs/compute-plans) e [limitações do plano Free](https://render.com/docs/free).

### Memória, segurança e validação

A JVM usa heap máximo de 224 MB, metaspace de 128 MB, memória direta de 32 MB, Serial GC e um processador ativo; Hikari e Tomcat também são limitados. Isso deixa margem para o sistema operacional e memória nativa, mas não garante ausência de OOM sob carga. Monitore o uso no Render e reduza carga ou escolha mais memória se necessário.

Esta aplicação ainda não possui autenticação ou autorização. Não a exponha com registros reais da escola ou dados pessoais; use dados fictícios até implementar controle de acesso e uma política de backup/privacidade.

Verificações locais:

```bash
cd backend && mvn test && mvn package
cd ../frontend && npm ci && npm run build
```

O Dockerfile e a execução integrada devem também ser testados em um host com Docker (ou durante o primeiro deploy no Render). A cópia preparada para esta alteração não tem Docker/Podman instalados; portanto, build da imagem, conexão real a PostgreSQL e execução no Render ainda não foram validados neste ambiente.

## Documentação complementar

- [Arquitetura e decisões](docs/arquitetura.md)
- [Endpoints REST e exemplos](docs/endpoints.md)
- [Diagrama de classes UML](docs/diagrama-de-classes.md)
- [Diagrama entidade-relacionamento](docs/diagrama-entidade-relacionamento.md)
- [Plano de testes](docs/plano-de-testes.md)

## Licença e uso acadêmico

Projeto acadêmico. Defina uma licença apropriada antes de redistribuir ou hospedar publicamente.
