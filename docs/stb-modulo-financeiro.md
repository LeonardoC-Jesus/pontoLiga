# Modulo financeiro (STB)

## Contrato com a integracao (Leo)

```java
// para cada pagina de GET /v2/transactions, ate "next" ser null
importacaoService.importar(accountId, results);   // results: List<JsonNode>, sem modificar
// no webhook transactions/deleted
importacaoService.remover(idsDasTransacoes);
```

- Ler o JSON com `DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS` ligado.
- Uma transacao invalida nao derruba a pagina: ela volta em `Resultado.rejeitadas` e vai para o log. Conferir essa lista.

## Contrato com o frontend (Kalil)

Base `/api/financeiro`, somente GET. Datas em `AAAA-MM-DD`.

| Rota | Parametros |
|---|---|
| `/movimentacoes`, `/entradas`, `/saidas` | `de`, `ate`, `pagina` (0), `tamanho` (20, max. 100) |
| `/movimentacoes/{id}` | |
| `/resumo` | `de`, `ate` |

Listagem: `{itens, pagina, tamanho, total, totalPaginas}`.
Item: `{id, data, dataHora, valor, tipo, status, descricao, categoria, metodoPagamento, pagador, recebedor}`.
`valor` e sempre positivo; a direcao vem de `tipo` (ENTRADA ou SAIDA). `status`: PENDENTE ou EFETIVADA.

Resumo: `{entradas, saidas, resultado, entradasPendentes, saidasPendentes, quantidade}`.
`resultado` e entradas menos saidas do periodo, nao o saldo da conta.

## Autenticacao

As rotas ja exigem a sessao do administrador (SegurancaConfig). Definir com a equipe quem mais pode consultar.

## Protecao no banco

Rodar `docs/stb-proteger-originais.sql` uma vez.

## Sincronizacao

`POST /api/financeiro/sincronizacao` (login de admin e token CSRF) busca na Pluggy e guarda. `accountId` so e necessario se a conexao tiver mais de uma conta. Variaveis: `PLUGGY_CLIENT_ID`, `PLUGGY_CLIENT_SECRET`.
