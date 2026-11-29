# Issue #27 — Entrada de livros e ordenação

## Livros

`POST /api/v1/books` recebe `CreateBookRequest`. `PUT /api/v1/books/{id}` recebe
`UpdateBookRequest`. As respostas e os status de sucesso anteriores são preservados.

- `isbn13` deve conter 13 dígitos. `title` é obrigatório, com até 255 caracteres.
- `titleEn` aceita até 255 caracteres; `versionInfo`, 100; `sampleCodeUrl`, 500.
- Preços são opcionais, não negativos, com até oito dígitos inteiros e duas casas decimais.
- `pages` e `edition`, quando informados, devem ser positivos.
- `level`, quando informado, deve ser `BEGINNER`, `INTERMEDIATE` ou `ADVANCED`.
- A editora continua sendo informada como `publisher: {"id": 1}`. O ID deve ser
  positivo e existir. Dados adicionais da editora não são aceitos para alteração.
- Campos fora dos DTOs, inclusive `id`, são ignorados. O servidor gera o ID no
  POST; o PUT usa exclusivamente o ID da rota.
- O PUT continua substituindo os campos editáveis: campos opcionais ausentes
  ficam nulos. Não se trata de PATCH.

Falhas de Bean Validation retornam `400`, com código `VALIDATION_ERROR`.
Editora inexistente retorna `400`, com código `INVALID_ARGUMENT`.

## Ordenação

Campos fora das listas abaixo, caminhos de associações e direções diferentes de
`asc`/`desc` retornam `400`, com código `INVALID_ARGUMENT`, antes da consulta.
As direções aceitam maiúsculas ou minúsculas.

- **Livros** (`sortBy` + `sortDir`): `id`, `isbn13`, `title`, `titleEn`,
  `publicationDate`, `edition`, `listPrice`, `sellingPrice`, `pages`, `level`,
  `versionInfo`, `sampleCodeUrl`. Padrão: `id`, `asc`.
- **Clientes** (`sort=campo,direção`): `id`, `name`, `nameKana`, `email`, `phone`,
  `customerType`, `status`, `birthDate`, `gender`, `occupation`, `companyName`,
  `department`, `postalCode`, `createdAt`, `updatedAt`. Padrão: `name,asc`.
  Somente o campo também é aceito, com direção `asc`. Vírgulas extras, campo
  vazio ou direção vazia não são aceitos.
- **Pedidos** (`sortBy` + `sortDir`): `id`, `orderNumber`, `customerId`, `status`,
  `type`, `paymentMethod`, `totalAmount`, `orderDate`, `confirmedDate`,
  `shippedDate`, `deliveredDate`, `createdAt`, `updatedAt`. Padrão: `orderDate`, `desc`.

## Validação

Com Java 21 ativo, em `backend/`:

```bash
bash ./mvnw -B -Dtest=BookInputAndSortIntegrationTest test
```

Os testes usam HTTP via MockMvc, autenticação de teste, CSRF e persistência real
em H2. Cobrem IDs enviados no corpo, proteção da editora, mapeamento dos campos
editáveis, validação de POST/PUT e ordenação permitida/inválida nos três recursos.
Cada teste executa em uma transação revertida ao final. Não validam PostgreSQL.

Validação local com Java 21: `bash ./mvnw -B clean test` passou com 226 testes,
sem falhas, erros ou testes ignorados, incluindo os 31 casos novos desta issue.
