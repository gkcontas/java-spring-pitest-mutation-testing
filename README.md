# Mutation testing com PIT

Um motor de preços de pedidos testado por **duas suítes** sobre o mesmo código. As
duas dão 100% de cobertura de linhas e de ramos no JaCoCo. Uma mata 98% dos mutantes
do PIT e a outra, 70%. O projeto mostra de onde vem essa diferença, como ela muda a
forma de escrever o teste e como colocar o mutation testing no build com um limite
mínimo.

```
                 JaCoCo (linhas / ramos)      PIT (mutantes mortos)
suíte fraca      100% / 100%                  31/44  (70%)
suíte forte      100% / 100%                  43/44  (98%)   ◄── gate de 95% no check
```

## Tecnologias

- **Java 21** e **Spring Boot 3.5** (Web, Data JPA, Validation, Actuator)
- **PIT 1.30** (mutation testing) com o **pitest-junit5-plugin** e o
  **gradle-pitest-plugin**
- **JUnit 5** e **AssertJ**, com testes parametrizados
- **JaCoCo** para cobertura de linhas e ramos
- **PostgreSQL 16** com **Flyway**
- **Testcontainers** nos testes de integração

## O que é mutation testing

O PIT altera o bytecode da aplicação, uma mudança pequena de cada vez: troca `>=`
por `>`, inverte uma condição, troca `+` por `-`, faz um método devolver `null` ou
zero. Cada versão alterada é um **mutante**. Para cada mutante ele roda os testes que
cobrem aquela linha. Se algum teste falha, o mutante foi **morto**. Se todos passam,
ele **sobreviveu**: o código mudou de comportamento e nenhum teste percebeu.

Cobertura responde "esta linha executou?". Mutation testing responde "se esta linha
estivesse errada, algum teste avisaria?". Um teste sem asserção cobre tanto quanto
um bom teste, mas não mata mutante nenhum.

## O domínio

O motor (`com.gkcontas.pricing.engine`) é Java puro, sem Spring, e cheio de
fronteiras, que é onde as duas métricas mais se separam:

- **desconto por volume** em cada linha: a partir de 10 unidades 2%, de 20 unidades
  5% e de 50 unidades 10%;
- **desconto de categoria** do cliente: STANDARD 0%, SILVER 3%, GOLD 5%;
- **cupom** percentual, com teto em reais, subtotal mínimo, validade inclusiva e
  limite de resgates. O cupom **não acumula** com a categoria: vale o maior, e no
  empate fica o desconto de categoria e o cupom não é consumido;
- **frete** grátis a partir de 200,00. Abaixo disso, 15,00 até 1 kg e mais 2,50 por
  kg iniciado;
- **imposto** de 10% sobre as mercadorias com desconto, com arredondamento
  HALF_EVEN em centavos.

Em volta do motor há uma API pequena com cupons e cotações gravados no Postgres. O
resgate do cupom é um `UPDATE ... WHERE redemptions < max_redemptions`: o banco
decide quem levou o último resgate, e não um `SELECT` feito antes.

## As duas suítes

**Suíte fraca** (`src/weakTest`). É o tipo de suíte que passa em code review: nomes
claros, valores realistas, asserção em todo teste. Ela exercita todos os ramos, mas
sempre com valores no meio da faixa (15, 30 e 80 unidades) e muitas vezes confere só
que "veio algo coerente": o desconto é positivo, o frete é maior que a tarifa base, o
total é menor que sem cupom.

**Suíte forte** (`src/test`). Foi escrita a partir dos 13 mutantes que a fraca
deixou vivos (12 matáveis e 1 equivalente, explicado adiante). Cada tipo de
sobrevivente pediu um tipo de teste:

| sobrevivente                                    | o teste que o mata                                  |
|-------------------------------------------------|-----------------------------------------------------|
| `quantity >= 20` virou `> 20`                   | parametrizado nos dois lados de cada limite: 9/10, 19/20, 49/50 |
| `redemptions >= max` virou `>`                  | o último resgate passa, o seguinte é recusado       |
| `subtotal < min` virou `<=`                     | subtotal exatamente igual ao mínimo é aceito        |
| `goods >= 200` virou `> 200`                    | 199,99 paga frete, 200,00 não                       |
| `peso - 1000` virou `peso + 1000`               | frete exato em 1000, 1001, 2000 e 2001 g, e não "maior que a base" |
| `candidato > categoria` virou `>=` (desempate)  | empate de 5% x 5%: fica a categoria, cupom não aplicado |
| `preço < 0` e `peso < 0` viraram `<= 0`         | preço zero e peso zero são aceitos                  |

Além disso, os testes do `PriceCalculator` comparam o **detalhamento inteiro**
(subtotal, cada desconto, frete, imposto, total e se o cupom foi aplicado), não só o
total. Um total pode estar certo com duas parcelas erradas em sentidos opostos.

## Mutantes equivalentes

Sobra um sobrevivente na suíte forte, e ele não pode ser morto:

```java
if (discount.compareTo(maxDiscount) > 0) {
    discount = maxDiscount;
}
```

Trocar `> 0` por `>= 0` só muda o caso em que o desconto é **igual** ao teto, e aí os
dois caminhos devolvem o mesmo valor. É um **mutante equivalente**: o comportamento
não muda, então nenhum teste pode distingui-lo. Por isso o limite do build é 95%, não
100%. Um gate de 100% empurra as pessoas a torcer o código para agradar a ferramenta.

Às vezes, o sobrevivente "impossível de matar" mostra código redundante. O frete
tinha um `if (excesso <= 0) return tarifaBase` antes do cálculo por kg iniciado. Para
qualquer peso válido, o cálculo já dava zero kg extra, e remover o `if` inteiro não
mudava nada. A saída foi apagar o `if` e deixar só
`Math.max(0, Math.ceilDiv(peso - 1000, 1000))`. Um mutante equivalente pede uma de
duas decisões: aceitar e documentar, ou simplificar o código.

## PIT no build

```kotlin
pitest {
    targetClasses = setOf("com.gkcontas.pricing.engine.*")
    targetTests = setOf("com.gkcontas.pricing.engine.*Test")
    excludedTestClasses = setOf("*IntegrationTest")
    mutationThreshold = 95
    jvmPath = layout.file(toolchainJava.map { it.asFile })
    ...
}
tasks.check { dependsOn(tasks.named("pitest")) }
```

**O gate fica no `check`, não num passo do CI.** `./gradlew build` reprova igual no
laptop e no runner. Trocando os valores de fronteira do teste de volume por valores
no meio da faixa (5, 15, 30 e 80 unidades), a cobertura continua 100% e o build
reprova com `Mutation score of 93 is below threshold of 95`.

**O escopo é o motor.** Os testes de integração sobem Spring e Postgres. Sob o PIT,
cada minion (a JVM que roda os mutantes) sobe tudo de novo. A aplicação inteira com
os testes de integração levou 90 s, contra 3 s do motor. O escopo amplo continua
disponível em `-PpitScope=all`, sem gate, como inspeção. Ele achou três lacunas
reais: os testes de 404 e 409 conferiam só o status (um handler que devolvesse corpo
`null` passava), e nem o JSON malformado nem o `GET` de cupom inexistente tinham
teste. Os testes de integração passaram a conferir o `code` do erro.

**Spring confunde o PIT.** No escopo amplo, sobrevivem dois mutantes que fazem os
métodos `@Bean` de `PricingConfig` devolverem `null`. Aplicada à mão, a mesma mudança
derruba 7 de 7 testes, porque o contexto nem sobe. Sob o PIT, o minion reaproveita o
contexto Spring que já estava em cache e o método mutado nunca roda de novo. São
**falsos sobreviventes**, e isso é mais um motivo para manter o gate no código puro.

**`jvmPath` é obrigatório quando o Gradle roda numa JVM mais antiga.** Os minions
herdam o `java` do processo do Gradle. Se ele for mais antigo que o alvo da
compilação, o minion não carrega as classes, todo mutante aparece como `NO_COVERAGE`
e o resultado é 0%, sem stack trace. O `jvmPath` aponta para a JVM da toolchain.

**`pitestWeak` usa a linha de comando do PIT**, com o mesmo escopo e os mesmos
mutadores, e sem limite, porque existe para comparar. Ele passa `--mutableCodePaths`
com só as classes de produção. Sem isso, o PIT procura alvos no classpath inteiro, e
o filtro `engine.*` casa também com as classes de teste do mesmo pacote: ele
mutaria os próprios testes.

**Sem análise incremental.** No PIT 1.30, o histórico entre execuções faz parte dos
plugins comerciais da Arcmutate. Ligado com o PIT aberto, ele aborta a execução. Para
manter o PIT rápido, o projeto restringe o escopo ao motor.

## Números medidos

Medido numa única sessão, em 26/11/2026, num Intel i7-8700 (12 threads, 23 GB),
com JDK 21 (Corretto 21.0.5). O PIT rodou com 4 threads, via `./gradlew --no-daemon`
e com o daemon do Gradle parado. Os tempos são os que o PIT reporta para a análise,
sem a inicialização do Gradle. A API rodou como jar empacotado, contra o Postgres 16
do Docker Compose.

### Cobertura x mutantes mortos

Escopo: as 10 classes do motor, 44 mutantes com os mutadores `DEFAULTS`.

| suíte  | linhas (JaCoCo) | ramos (JaCoCo) | mortos  | score | testes executados por mutante |
|--------|----------------:|---------------:|--------:|------:|------------------------------:|
| fraca  | 88/88 (100%)    | 32/32 (100%)   | 31/44   | 70%   | 3,93                          |
| forte  | 88/88 (100%)    | 32/32 (100%)   | 43/44   | 98%   | 1,93                          |

A suíte forte roda **menos** testes por mutante. Os testes dela são mais focados, e o
PIT para no primeiro teste que falha. Na suíte fraca, os mutantes sobrevivem a
todos os testes que cobrem a linha, e todos rodam.

Os 13 sobreviventes da suíte fraca: 10 de limite (`ConditionalsBoundary`), 2 de
condição removida e 1 aritmético. Um deles é o equivalente. Nenhum sem cobertura: **todos estavam em linhas
cobertas**.

### Conjunto de mutadores

| mutadores  | mutantes | fraca       | forte       | tempo do PIT |
|------------|---------:|------------:|------------:|-------------:|
| `DEFAULTS` | 44       | 31 (70%)    | 43 (98%)    | 3 s          |
| `STRONGER` | 59       | 43 (73%)    | 58 (98%)    | 3 s          |

O `STRONGER` gera 34% a mais de mutantes. A suíte forte mata todos os novos. O único
sobrevivente continua sendo o equivalente do teto.

### Custo do escopo

| escopo                                     | mutantes | mortos     | tempo do PIT |
|--------------------------------------------|---------:|-----------:|-------------:|
| motor, testes unitários (gate)             | 44       | 43 (98%)   | 3 s          |
| aplicação inteira, com os de integração    | 73       | 71 (97%)   | 1 min 30 s   |

No escopo inteiro, os 2 sobreviventes são os falsos do contexto Spring em cache.

### O gate reprovando

| suíte forte                                    | linhas | mortos    | `./gradlew check` |
|------------------------------------------------|-------:|----------:|-------------------|
| como está                                      | 100%   | 43 (98%)  | passa             |
| teste de volume com valores no meio da faixa   | 100%   | 41 (93%)  | **reprova**       |

### A API

- Cotação com duas linhas (`POST /quotes`), 1000 chamadas sequenciais depois de 300
  de aquecimento: **p50 2,49 ms**, p95 3,90 ms, p99 5,18 ms.
- 20 cotações simultâneas disputando um cupom com 2 resgates restantes: **2 × 201,
  18 × 422** `COUPON_EXHAUSTED`, e o contador terminou exatamente no limite (3).

## Como rodar

```bash
./gradlew build                          # testes, suíte fraca, JaCoCo e o gate do PIT
./gradlew pitestWeak                     # PIT contra a suíte fraca (sem gate)
./gradlew pitest pitestWeak -PpitMutators=STRONGER
./gradlew pitest -PpitScope=all          # aplicação inteira, com os testes de integração
```

Relatórios em `build/reports/pitest/index.html` (forte),
`build/reports/pitest-weak/index.html` (fraca) e `build/reports/jacoco/`.

Para subir a API:

```bash
docker compose up -d
./gradlew bootRun
```

```bash
curl -s -X POST localhost:8080/coupons -H 'Content-Type: application/json' -d '{
  "code": "WELCOME10", "percentOff": 10, "maxDiscount": "50.00",
  "minSubtotal": "0.00", "validUntil": "2026-12-31", "maxRedemptions": 100
}'

curl -s -X POST localhost:8080/quotes -H 'Content-Type: application/json' -d '{
  "customerTier": "GOLD", "couponCode": "WELCOME10",
  "items": [ { "sku": "A-1", "unitPrice": "100.00", "quantity": 1, "weightGrams": 100 } ]
}'
# {"id":"…","customerTier":"GOLD","couponCode":"WELCOME10","subtotal":100.00,
#  "volumeDiscount":0.00,"tierDiscount":0.00,"couponDiscount":10.00,
#  "shipping":15.00,"tax":9.00,"total":114.00,"createdAt":"…"}

curl -s localhost:8080/quotes/<id>
curl -s localhost:8080/coupons/WELCOME10
```

Erros respondem com `code` e `message`. Cupom vencido, esgotado, abaixo do mínimo ou
inexistente dá **422** (`COUPON_EXPIRED`, `COUPON_EXHAUSTED`,
`COUPON_BELOW_MIN_SUBTOTAL`, `COUPON_UNKNOWN`). Requisição inválida dá **400**,
recurso inexistente dá **404** e cupom duplicado dá **409**.

## Estrutura

```
src/main/java/com/gkcontas/pricing/
  engine/     motor de preços, Java puro: alvo do PIT e do gate
  coupon/     cupons no Postgres e resgate atômico
  quote/      cotações: chama o motor, resgata o cupom e grava
  web/        controllers, requests validados e tratamento de erros
src/test/     suíte forte do motor e testes de integração (Testcontainers)
src/weakTest/ suíte fraca do motor, para comparação
```
