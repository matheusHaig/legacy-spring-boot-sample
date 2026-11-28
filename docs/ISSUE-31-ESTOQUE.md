# Issue #31 — Estoque e concorrência

## Comportamento

- Pedido e venda direta usam a mesma baixa em `AdvancedInventoryService.sellStock`.
- A quantidade deve ser positiva e caber no saldo da loja e na disponibilidade total após reservas.
- A baixa preserva depósito e reservas, atualiza a data da venda e grava uma movimentação `SELL` aprovada.
- Nos pedidos, `referenceNumber` identifica o pedido. Se existir, o usuário legado `system` é associado à movimentação; sua ausência não cria usuários durante a venda.
- Estoque, pedido e reserva usam `@Version`. Uma gravação desatualizada falha e sua transação inteira sofre rollback, incluindo movimentações e reservas inseridas.
- Conflitos retornam HTTP `409`, código `CONCURRENT_UPDATE`, sem detalhes de persistência. O cliente deve recarregar os dados antes de tentar novamente. Não há retry automático.
- Pedidos novos usam `ORD-<UUID>` (40 caracteres), mantendo a constraint única do banco. Números existentes continuam válidos e não são alterados.
- A venda direta mantém os contratos anteriores: `400` vazio por saldo insuficiente e `404` vazio por estoque ausente. Quantidade inválida retorna `400`.

## Atualizar um banco PostgreSQL existente

O projeto ainda não ativa Flyway. Os perfis `staging` e `prod` usam `ddl-auto: validate`; não criam estas colunas automaticamente.

1. Pare **todas** as instâncias da aplicação e faça backup do banco.
2. Com a conexão do ambiente configurada, execute a partir da raiz:

   ```bash
   psql --single-transaction -v ON_ERROR_STOP=1 \
     -f scripts/db/issue-31-stock-concurrency.sql
   ```

3. Inicie a versão nova e confirme a validação do schema.

O script deve ser aplicado uma única vez. Uma falha aborta a transação; investigue antes de repetir.
Não misture instâncias antigas e novas: a versão antiga não atualiza a coluna `version`.
Para reverter a aplicação, pare todas as instâncias novamente. As colunas adicionais e o campo ampliado podem permanecer; não reduza o tamanho do campo após gerar UUIDs.
O rollback da aplicação reintroduz os defeitos antigos. O script não corrige saldos negativos já existentes.

No perfil `dev` e nos testes H2, o Hibernate recria o schema. O default `0` permite carregar os dados iniciais que não informam a versão.

## Validação

Com Java 21 ativo, execute em `backend/`:

```bash
bash ./mvnw -B \
  -Dtest=OrderServiceTest,AdvancedInventoryServiceTest,InventoryControllerTest,OrderStockIntegrationTest,StockConcurrencyIntegrationTest \
  clean test
```

- A regressão de loja = 2, depósito = 8 e pedido = 5 agora executa sempre.
- O teste de rollback verifica que não sobra movimentação quando o segundo item falha.
- Os testes concorrentes usam transações e threads independentes, sincronizadas após ler a mesma versão. Cobrem venda versus pedido, confirmação duplicada, reservas concorrentes, liberação duplicada e mudanças concorrentes de status.
- A criação concorrente de pedidos usa duas instâncias independentes do serviço e verifica UUIDs distintos persistidos.

Os testes de integração usam a conexão configurada no perfil `test` (H2 por padrão), sem substituir automaticamente o datasource.

Para executar em PostgreSQL, configure as variáveis abaixo para um **banco descartável**. O Hibernate usa `create-drop`: não aponte para um banco com dados que devam ser preservados.

```bash
bash ./mvnw -B \
  -Dtest=OrderStockIntegrationTest,StockConcurrencyIntegrationTest \
  -Dspring.datasource.url="$TEST_DATABASE_URL" \
  -Dspring.datasource.username="$TEST_DATABASE_USER" \
  -Dspring.datasource.password="$TEST_DATABASE_PASSWORD" \
  -Dspring.datasource.driver-class-name=org.postgresql.Driver \
  -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
  test
```

Validação local em 28/11/2026, com Java 21:

- Suíte completa: `bash ./mvnw -B clean test` — **195 testes, 0 falhas, 0 erros, 0 ignorados**.
- Integração em PostgreSQL 18.6: **8 testes, 0 falhas, 0 erros, 0 ignorados**, em cluster temporário encerrado após a execução.

O SQL de atualização também passou em um banco temporário com registros existentes: versões inicializadas em `0`, números antigos preservados e campo ampliado para 40 caracteres.
