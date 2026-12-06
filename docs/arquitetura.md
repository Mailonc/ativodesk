# Arquitetura

## Visão geral

No desenvolvimento local, o projeto é composto por duas aplicações que se comunicam por HTTP/JSON:

```text
Navegador (Angular SPA :4200)
        │ HTTP / JSON, prefixo /api
        ▼
API REST (Spring Boot :8080) ─────► H2 em arquivo (backend/data)
        ├── HTTPS para pesquisa de imagens ──► Openverse API
        └── HTTPS para pesquisa de imagens ──► Wikimedia Commons API
```

Na implantação Docker, o Angular é compilado para arquivos estáticos e incorporado ao JAR Spring Boot. Um único serviço atende a SPA e `/api/**`; o frontend usa a URL relativa `/api`. O perfil `prod` conecta a PostgreSQL por variáveis de ambiente, enquanto o perfil padrão continua usando H2 local.

## Back-end

O backend adota camadas com responsabilidades explícitas:

- **controller**: rotas REST, status HTTP, parâmetros e validação de entrada.
- **service**: regras de negócio, transações e orquestração.
- **repository**: persistência e consultas por meio de Spring Data JPA.
- **model**: entidades e enumeração do domínio.
- **dto**: contratos de entrada e saída, sem expor entidades JPA diretamente.
- **exception**: tratamento centralizado e respostas de erro consistentes.
- **config**: CORS configurável por padrões de origem, incluindo as portas loopback dinâmicas usadas por navegadores integrados de desenvolvimento.

As entidades são `Computador` e `Manutencao`. Patrimônio é normalizado para maiúsculas antes de persistir, e a consulta de unicidade não diferencia maiúsculas/minúsculas. Uma manutenção pertence a um computador e guarda defeito, datas, solução e status. Uma manutenção concluída exige data de conclusão e solução; sua data não pode anteceder a abertura.

O H2 é configurado em arquivo e Hibernate atualiza o esquema (`ddl-auto=update`) durante o desenvolvimento. `open-in-view` é desativado; as respostas são montadas dentro das transações de serviço. Em produção, `application-prod.properties` seleciona PostgreSQL, desativa o console H2, usa pool Hikari de até três conexões e restringe threads HTTP. Hibernate ainda atualiza o esquema; adote migrações versionadas antes de evoluções que exijam controle de dados.

### Imagens dos computadores

`ImagemController` expõe `GET /api/imagens/pesquisa`; `ImagemBuscaService` consulta Openverse e Wikimedia Commons em paralelo, com até quatro variações de marca/modelo (incluindo aliases explicitamente configurados). A resposta combina e deduplica os candidatos. São aceitas apenas as licenças `CC BY`, `CC BY-SA`, `CC0` e `PDM`, com URL HTTPS, fonte, autoria, atribuição e licença. Resultados cuja URL de origem pertence a um domínio de fabricante reconhecido são priorizados somente quando também passam pelo filtro de licença. Não há chave no frontend.

Resultados positivos são cacheados por 24 horas, buscas vazias por 10 minutos e falhas por um minuto; o cache LRU comporta até 256 combinações normalizadas. `atualizar=true` remove a chave e força nova consulta. Os provedores usam timeout de conexão de 3 s e leitura de 5 s; a pesquisa é separada da gravação, portanto salvar computador nunca depende da disponibilidade externa. O H2 guarda a referência e os metadados da imagem no computador; manutenções reutilizam a mesma imagem pelo vínculo ao computador. A ausência de imagem é representada por `null` e o Angular exibe SVG local.

O browser consulta o backend após uma breve pausa na digitação, mostra a prévia, alternativas e metadados de atribuição. **Buscar novamente** ignora o cache. A relevância exige correspondência do modelo no título, para evitar que uma descrição genérica faça outra variante parecer correta. Imagens são sempre descritas como ilustrativas. A prévia e as listagens usam miniaturas quando fornecidas; se a miniatura e a URL original falharem, o SVG local permanece disponível.

O Ollama foi testado como possível normalizador da consulta, mas não trouxe melhoria sobre os termos exatos informados. Open Icecat também foi avaliado: o acesso gratuito depende de registro e de cobertura/licença confirmadas para cada produto. Nenhum dos dois foi integrado como dependência; a busca funciona com as APIs abertas e independentes do Ollama. A cobertura dessas fontes é limitada e um resultado vazio não comprova que não exista imagem em outro lugar.

## Front-end

O frontend usa Angular standalone components, roteamento cliente, `HttpClient` e TypeScript estrito. A aplicação é zoneless (padrão do Angular 22); componentes com subscriptions imperativas notificam o detector com `ChangeDetectorRef.markForCheck()`. `ApiService` centraliza chamadas HTTP. As páginas cobrem painel, computadores (com pesquisa, cadastro, edição, histórico, seleção de imagem e exportação CSV) e manutenções (imagem do equipamento, cadastro, filtros, atualização de status e exportação CSV). Estilos globais responsivos estão em `frontend/src/styles.scss`.

## Fluxo de uma operação

1. O componente envia um DTO para o serviço HTTP.
2. O controller valida o corpo com Bean Validation.
3. O serviço aplica as regras de domínio e chama os repositórios na transação.
4. O controller retorna DTO e status HTTP; exceções conhecidas são convertidas pelo `ApiExceptionHandler`.
5. A interface atualiza sua lista ou mostra o erro devolvido pelo backend.

## Considerações de segurança e evolução

Esta versão é voltada a estudo e execução local, sem autenticação, autorização, paginação ou trilha de auditoria. O CORS local aceita portas loopback dinâmicas; na implantação de origem única, o navegador usa a mesma origem e CORS não é necessário. Se separar frontend e backend, restrinja `CORS_ALLOWED_ORIGIN_PATTERNS` a origens HTTPS explícitas. Implemente autenticação/autorização e migrações versionadas (por exemplo, Flyway) antes de usar dados reais. O nome e a descrição do sistema não implicam garantia de disponibilidade/segurança em produção.
