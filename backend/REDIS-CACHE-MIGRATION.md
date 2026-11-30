# Migração dos caches Redis para JSON

Os caches de `IntegratedCacheConfiguration` passam a usar `GenericJackson2JsonRedisSerializer` para valores. Registros Java nativos anteriores são incompatíveis com o leitor JSON; não devem ser desserializados com um leitor Java como fallback. Os valores são derivados e podem ser recalculados pelos serviços.

## Configurações preservadas

| Cache | TTL | Formato anterior | Aceita nulos |
| --- | --- | --- | --- |
| `baseInventoryReport` | 5 minutos | JSON | Sim |
| `advancedAnalysis` | 15 minutos | Java nativo | Sim |
| `forecastAnalysis` | 30 minutos | Java nativo | Sim |
| `integratedAnalysis` | 10 minutos | Java nativo | Sim |
| `performanceMetrics` | 2 minutos | Java nativo | Sim |
| `dashboardData` | 1 minuto | Java nativo | Sim |
| Padrão para caches dinâmicos | 5 minutos | JSON | Não |

Todos passam a usar a mesma configuração JSON. As chaves continuam com `StringRedisSerializer`, os nomes e o prefixo padrão `<nomeDoCache>::` são preservados. Não houve alteração no gerenciador de cache simples dos testes.

O Jackson exclusivo do cache registra `JavaTimeModule` e inclui metadados de tipo para recuperar DTOs, coleções e valores finais. A desserialização polimórfica permite somente o pacote de DTOs e os tipos de valores e coleções explicitamente listados na configuração. Tipos adicionais exigem revisão dessa lista e teste de ida e volta. A configuração HTTP de Jackson permanece independente. Formatos de apresentação de datas dos DTOs são ignorados apenas no cache para preservar nanossegundos.

## Invalidação durante a implantação

1. Identifique a instância e o banco lógico Redis usados pela aplicação, os caches dinâmicos efetivamente utilizados e os proprietários dos prefixos. Confirme que os prefixos pertencem exclusivamente a esta aplicação nesse banco. O prefixo padrão não distingue aplicações que compartilham nomes de cache.
2. Suspenda tráfego, tarefas agendadas e todas as instâncias da versão antiga que possam ler ou gravar esses caches. Evite uma implantação com versões antigas e novas usando os mesmos prefixos ao mesmo tempo.
3. Com os escritores antigos parados, aguarde pelo menos 30 minutos desde a última gravação antiga, o maior TTL configurado. Verifique se existem entradas sem expiração ou caches dinâmicos com outras configurações antes de depender exclusivamente da espera.
4. Quando a espera não for viável, invalide somente as chaves dos prefixos de propriedade confirmada. Percorra cada prefixo exato com `SCAN MATCH '<nomeDoCache>::*' COUNT 100` até o cursor voltar a zero, e remova as chaves retornadas em pequenos lotes com `UNLINK`. Use um cliente que preserve as chaves como bytes; evite pipelines de shell que as dividam por espaços. Repita a verificação até não restarem entradas. Não use `KEYS`, `FLUSHDB` ou `FLUSHALL`.
5. Considere os seis caches nomeados e os caches dinâmicos usados. Embora o padrão e `baseInventoryReport` já fossem JSON, o leitor anterior não tinha a mesma configuração de datas e metadados; invalidá-los junto aos demais evita dependência de compatibilidade com esse formato anterior.
6. Inicie somente a nova versão, reaqueça os caches por chamadas válidas à API e acompanhe os erros de serialização. Confirme o JSON e a expiração com uma chave de teste de propriedade conhecida. Em um rollback, repita a invalidação coordenada antes de iniciar a versão que espera serialização Java.

Nenhuma operação de limpeza é executada automaticamente por esta alteração. Se os prefixos forem compartilhados, não os remova: coordene uma janela com seus proprietários ou aguarde a expiração com os escritores antigos suspensos.

## Verificação automatizada

`RedisCacheSerializationTest` verifica as configurações efetivas do gerenciador Redis para todos os caches nomeados e um cache dinâmico: JSON, TTL, prefixos, chaves, política de nulos, DTOs sem `Serializable`, coleções, valores monetários, datas e bloqueio de tipos não autorizados. Inclui os payloads usados pelos dois métodos atualmente anotados com `@Cacheable`.

Esses testes usam a conexão simulada apenas para construir o gerenciador e exercitam os pares reais de serialização. Não comprovam comunicação com um servidor Redis. No ambiente desta task, o Docker daemon está indisponível e não há infraestrutura de testes Redis real configurada no projeto.

`InputValidationContractTest` usa `@WebMvcTest`, validação por proxy, filtros de segurança ativos, usuário autenticado e CSRF nas mutações. Cobre parâmetros inválidos, validação em cascata dos itens, erros de leitura e conversão, ausência de chamadas aos serviços e requisições válidas. Também exercita `HandlerMethodValidationException` com um controller exclusivo de teste.
