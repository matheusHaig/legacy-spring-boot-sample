# T-18 — Respostas assíncronas e rotas canônicas

## Execução assíncrona

`POST /api/v1/inventory/integrated/comprehensive-analysis` retorna
`CompletableFuture<ResponseEntity<IntegratedAnalysisResult>>`. Quando
`asyncExecution=true`, a thread do servlet é liberada enquanto a análise executa.
O modo explicitamente síncrono (`false`, padrão anterior) continua disponível.

`POST /api/v1/inventory/integrated/batch-optimization` sempre usa a execução
assíncrona. A resposta continua trazendo o resultado final, não um protocolo novo
de polling. Nenhum dos dois endpoints chama `get()` ou `join()` no future.
Falhas assíncronas passam pelo mesmo `GlobalExceptionHandler` das demais rotas.

## Migração de rotas

Todas as rotas REST usam `/api/v1`. `TechTrendController` passa a ser o único
responsável pelas rotas de tendências tecnológicas:

| Rota anterior | Rota canônica |
| --- | --- |
| `/api/tech-trends/**` | `/api/v1/tech-trends/**` |
| `/api/v1/reports/tech-trends?days=90` | `/api/v1/tech-trends?days=90` |
| `/api/v1/reports/trends/tech-categories?categoryCode=JAVA` | `/api/v1/tech-trends/category-trends?categoryCode=JAVA` |
| `/api/v1/reports/tech-trends/comprehensive-analysis` | `/api/v1/tech-trends/comprehensive-analysis` |

As rotas anteriores foram removidas, sem aliases duplicados. Os formatos de
resposta, parâmetros e validação de `days` foram preservados. `/report` continua
retornando o relatório de mercado; a rota raiz retorna o relatório de vendas por
tendência. São contratos diferentes, não aliases para respostas incompatíveis.

## Idioma

`I18nController` usa o `LocaleResolver` configurado em `WebMvcConfig`, em vez de
interpretar `Accept-Language` por conta própria. O cookie `language`, o parâmetro
`lang` do interceptor e o idioma padrão japonês seguem a mesma configuração das
outras páginas. Com o padrão fixo atual, `Accept-Language` isolado não substitui
o idioma padrão. `MessageService` recebe o locale resolvido explicitamente; o
controller não altera `LocaleContextHolder`.

## Validação

`AsyncInventoryContractTest` mantém futures incompletos para comprovar que as
requisições liberam a thread antes da conclusão; também verifica erros de domínio
no dispatch assíncrono. `ApiErrorHandlingTest` protege a resposta segura para
falhas inesperadas. `I18nLocaleContractTest` verifica cookie e alteração por `lang`.
