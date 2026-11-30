# T-16 — Separação por responsabilidade

## Relatórios HTTP

Os 32 endpoints de `ReportController` mantêm rotas, parâmetros, validações e
payloads em `/api/v1/reports`. Agora pertencem a:

- `SalesReportController`: vendas, rankings, tendências e rentabilidade.
- `InventoryReportController`: estoque, giro e sugestões de reposição.
- `CustomerReportController`: clientes, segmentos, RFM e jornada técnica.
- `DashboardReportController`: indicadores, tendências e alertas.
- `DemandPlanningReportController`: previsões e análises de apoio ao planejamento.
- `CustomReportController`: relatórios personalizados, templates, drill-down e exportação.
- `ReportBatchController`: execução administrativa de lotes.

## Lógica e composição

- `ReportService` foi substituído por `SalesReportService`, `InventoryReportService`,
  `CustomerReportService` e `DashboardReportService`.
- A montagem dos payloads enriquecidos saiu dos controllers para
  `EnhancedSalesReportService`, `InventoryOptimizationReportService` e
  `CustomerJourneyReportService`.
- `AnalyticsService` foi substituído por `SalesAnalyticsService`,
  `InventoryAnalyticsService`, `DemandPlanningAnalysisService` e `TechTrendReportService`.
  Estoque delega os detalhes de descarte e obsolescência a `DeadStockAnalysisService`
  e `InventoryRiskAnalysisService`. `AnalyticsCategorySupport` mantém a classificação
  compartilhada, sem duplicar regras entre esses módulos.
- `IntelligentOrderingService` mantém a obtenção de dados e a composição das sugestões.
  `OrderStrategyService`, `OrderCategoryService`, `OrderEvaluationService` e
  `OrderConstraintService` concentram estratégias, categorias, avaliação e restrições.
- `CustomReportService` gera e armazena relatórios personalizados.
  `ReportTemplateService`, `ReportDrillDownService` e `ReportExportService` cuidam,
  respectivamente, de templates, detalhamento e exportação.

Os consumidores e testes usam os módulos específicos. Não há fachadas legadas para
`ReportController`, `ReportService` ou `AnalyticsService`.

## Transações e compatibilidade

- Os pontos de entrada de vendas que atualizam o cache continuam graváveis:
  `generateSalesReport`, `generateTechTrendsReport` e `generateCustomReport`.
  A composição enriquecida também abre uma transação gravável.
- `InventoryAnalyticsService.generateInventoryAnalysis` preserva a transação gravável
  da T-10, inclusive quando chama os módulos extraídos.
- A atualização de cache expirado preserva a entidade e sua chave única.
- Os dados simulados e os exportadores simplificados existentes não foram substituídos.
  A T-16 separa responsabilidades; não implementa a T-21.

## Validação

A base integrada tinha bloqueios de compilação: faltava fechar
`ConstraintOptimizationService` e alguns testes ainda usavam construtores antigos
e acessos de `Map` em DTOs tipados. Esses ajustes não alteram regras de negócio e
ficam em um commit separado da refatoração.

```sh
cd backend
mise exec java@21.0.2 -- bash ./mvnw -B clean test
```

`SalesReportCacheIntegrationTest` usa Spring e H2 sem uma transação global do teste.
Ele verifica transações graváveis e atualização do cache expirado pelos quatro
pontos de entrada de vendas, incluindo a composição enriquecida.
