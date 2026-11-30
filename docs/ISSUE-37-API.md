# T-17 — Contratos tipados e DTOs sem dependência de JPA

- Requests e responses com estrutura fixa usam DTOs em `dto`. Os grupos
  `ReportPayloads`, `TechTrendPayloads`, `IntegratedPayloads`, `CustomReportPayloads`,
  `OptimizationPayloads`, `CustomerPayloads` e `PerformancePayloads` descrevem os
  campos antes representados por `Map<String, Object>`.
- Dicionários homogêneos continuam sendo mapas tipados: traduções, contagens por
  chave e métricas numéricas. Eles não transportam valores de tipo `Object`.
- Requests e resultados de estoque/otimização foram extraídos dos controllers e
  services para `dto`. Construtores de DTOs não recebem mais entidades JPA.
- Os mappers em `mapper` fazem a conversão explícita. `OrderResponseService`
  mantém a transação aberta durante a montagem dos DTOs e de seus itens, sem
  depender de Open Session in View nem paginar coleções com `JOIN FETCH`.

## Compatibilidade

Os nomes dos campos JSON dos relatórios foram preservados. Campos opcionais dos
novos payloads de relatório são omitidos quando nulos.

- `/api/v1/optimization/order-suggestions` recebe `bookIds` tipado como lista de
  `Long`, obrigatória e não vazia. `orderType` ausente usa `OPTIMIZED`.
- `/api/v1/optimization/constraint-optimize` recebe `maxBudget` como `BigDecimal`,
  sem conversão intermediária para `double`; `maxItems` deve ser positivo.
- As respostas de geração/busca de previsões e de gravação da configuração de
  estoque retornam `bookId` no lugar da propriedade `book` com a entidade inteira.
- Filtros de relatórios usam `ReportFilters`: `category`, `categoryCode`, `level`,
  `publisher`, `status`, `timeRange`, `customerSegment`, `bookId`, `customerId`,
  `startDate` e `endDate`. Propriedades desconhecidas não são refletidas na resposta.
- Status e tipos de transação continuam sendo strings no JSON. Os DTOs não
  importam os enums internos das entidades.

Não foram divididas as God Classes da T-16, nem alterada a lógica de transações
de `ReportService`/`AnalyticsService` tratada pela T-10.

## Regressões protegidas

`TypedPayloadContractTest` verifica IDs numéricos, precisão decimal, validação de
requests e ausência de entidades nas previsões. `OrderDtoSerializationIntegrationTest`
verifica pedidos e itens com H2 e `spring.jpa.open-in-view=false`, sem uma transação
do próprio teste envolvendo a requisição HTTP.
