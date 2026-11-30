# Tratamento de erros — issues #28 e #29

Os controllers delegam os erros ao `GlobalExceptionHandler`. As respostas de
sucesso permanecem iguais. Respostas de erro antes vazias ou específicas de cada
endpoint passam a usar `code`, `message` e `timestamp`.

- Falhas inesperadas retornam HTTP 500, código `INTERNAL_ERROR` e mensagem
  `An unexpected error occurred`. A exceção completa fica no log SLF4J.
- Recursos ausentes retornam HTTP 404 com o código do domínio:
  `BOOK_NOT_FOUND`, `ORDER_NOT_FOUND`, `INVENTORY_NOT_FOUND`,
  `RESERVATION_NOT_FOUND` ou `TECH_CATEGORY_NOT_FOUND`.
- Estoque insuficiente retorna HTTP 400 com `INSUFFICIENT_INVENTORY`.
- Argumentos inválidos retornam HTTP 400 com `INVALID_ARGUMENT`.
- JSON inválido retorna HTTP 400 com `INVALID_REQUEST`, sem detalhes do parser.
- Leitura de código de barras não implementada continua retornando HTTP 400,
  agora com `OPERATION_NOT_SUPPORTED` e mensagem segura.
- Conflitos de atualização continuam retornando HTTP 409 com `CONCURRENT_UPDATE`.
- Validação retorna HTTP 400 com `VALIDATION_ERROR` e `fieldErrors`. Erros de
  campo usam o nome do campo; erros de classe usam o nome do objeto validado.

Falhas internas de transferência, reserva, liberação de reserva e execução de
batch deixam de retornar HTTP 400 e passam a retornar HTTP 500. Na criação de
relatórios personalizados, falhas internas deixam de retornar HTTP 200 com DTO
`FAILED`; na exportação, deixam de retornar HTTP 400 vazio. Ambas passam pelo
handler global. Formatos de exportação não suportados continuam retornando 400.

Os clientes devem usar `code` para identificar erros e não depender dos corpos
antigos. O processamento assíncrono bloqueante e os relatórios simulados não
foram substituídos nestas issues.

## Validação

Com Java 21, na pasta `backend`:

```bash
mise exec java@21.0.2 -- bash ./mvnw -B clean test
```
