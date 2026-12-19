# Contrato de eventos

Este documento define a integração assíncrona entre `ms-unidades`/`ms-agendamento` e o modelo de leitura de `ms-lotacao`. O checkout atual não contém `docs/modelo-dados.md`; o README descreve apenas unidades, fichas e lotação em nível conceitual. Os campos abaixo seguem a especificação desta tarefa e devem ser alinhados quando o modelo detalhado for versionado.

## Envelope e versões

Todos os eventos usam `br.gov.sus.agora.commons.eventos.EventoEnvelope<T>`:

| Campo | Tipo JSON | Regra |
|---|---|---|
| `eventId` | UUID string | Identificador único da ocorrência |
| `tipo` | string | Igual à routing key |
| `versao` | inteiro | Versão do schema do payload, iniciando em `1` |
| `ocorridoEm` | string ISO-8601 | Instante UTC da ocorrência, terminado em `Z` |
| `payload` | objeto | `UnidadeEvento` ou `FichaEvento` |

Instantes são serializados como ISO-8601 (por exemplo, `2026-12-11T14:30:00Z`), nunca como timestamp numérico. O módulo `commons` registra `JavaTimeModule` e desativa timestamps numéricos. Consumidores devem ignorar campos adicionais desconhecidos.

## Eventos e routing keys

Exchange de publicação: `sus.eventos` (tipo `topic`, durável).

| Evento (`tipo`) | Routing key | Payload |
|---|---|---|
| Unidade criada | `unidade.criada` | `UnidadeEvento` |
| Unidade atualizada | `unidade.atualizada` | `UnidadeEvento` |
| Ficha aberta | `ficha.aberta` | `FichaEvento` |
| Atendimento iniciado | `ficha.atendimento-iniciado` | `FichaEvento` |
| Ficha encerrada | `ficha.encerrada` | `FichaEvento` |

O payload `UnidadeEvento` contém `unidadeId`, `codigoCnes`, `nome`, `tipo`, `porte`, `latitude`, `longitude`, `municipio`, `uf`, `statusOperacao`, `funciona24h`, `horarios` e `especialidades`. `horarios` é um mapa de dia da semana (`SEGUNDA`...`DOMINGO`) para lista de intervalos locais no formato `HH:mm-HH:mm`. `especialidades` contém códigos, não descrições livres. Coordenadas usam números decimais. `tipo`, `porte` e `statusOperacao` são códigos estáveis definidos pelo domínio.

O payload `FichaEvento` contém `fichaId`, `unidadeId`, `statusAnterior`, `statusNovo`, `entradaEm`, `inicioAtendimentoEm` e `motivoEncerramento`. Status são códigos estáveis; timestamps podem ser `null` quando ainda não aplicáveis. `motivoEncerramento` é um código controlado, nunca texto livre.

## Topologia de consumo

O `ms-lotacao` declara as filas duráveis abaixo e as vincula ao exchange `sus.eventos`:

| Fila | Binding | DLQ | Binding da DLQ |
|---|---|---|---|
| `lotacao.unidades` | `unidade.*` | `lotacao.unidades.dlq` | `lotacao.unidades.dlq` |
| `lotacao.fichas` | `ficha.*` | `lotacao.fichas.dlq` | `lotacao.fichas.dlq` |

As filas principais usam `x-dead-letter-exchange=sus.eventos.dlx` e `x-dead-letter-routing-key` igual ao nome de sua DLQ. `sus.eventos.dlx` é um exchange `direct`, durável, com as duas DLQs duráveis vinculadas às respectivas routing keys. Mensagens sem sucesso após a política de retry do consumidor são rejeitadas sem requeue para encaminhamento à DLQ. A infraestrutura/declaração efetiva desta topologia é responsabilidade dos serviços; este contrato documenta os nomes e bindings acordados.

## Exemplos

### Unidade atualizada

```json
{
  "eventId": "2c6f486c-367b-4f39-b793-a2c7d347a70d",
  "tipo": "unidade.atualizada",
  "versao": 1,
  "ocorridoEm": "2026-12-11T14:30:00Z",
  "payload": {
    "unidadeId": "31705469-5711-44dc-ae7e-d083379b4568",
    "codigoCnes": "1234567",
    "nome": "UBS Central",
    "tipo": "UBS",
    "porte": "II",
    "latitude": -23.550520,
    "longitude": -46.633308,
    "municipio": "Sao Paulo",
    "uf": "SP",
    "statusOperacao": "ABERTA",
    "funciona24h": false,
    "horarios": { "SEGUNDA": ["08:00-17:00"], "TERCA": ["08:00-17:00"] },
    "especialidades": ["CLINICA_GERAL", "PEDIATRIA"]
  }
}
```

### Atendimento iniciado

```json
{
  "eventId": "5843daf9-3ac2-46cf-a449-3c960d654151",
  "tipo": "ficha.atendimento-iniciado",
  "versao": 1,
  "ocorridoEm": "2026-12-11T14:45:00Z",
  "payload": {
    "fichaId": "397f13df-34f9-4506-b4d5-ddbcd3efbe88",
    "unidadeId": "31705469-5711-44dc-ae7e-d083379b4568",
    "statusAnterior": "AGUARDANDO",
    "statusNovo": "EM_ATENDIMENTO",
    "entradaEm": "2026-12-11T14:30:00Z",
    "inicioAtendimentoEm": "2026-12-11T14:45:00Z",
    "motivoEncerramento": null
  }
}
```

## Privacidade e evolução

Eventos não podem conter nome de paciente/profissional, CPF, diagnóstico ou qualquer dado pessoal. Não incluir texto livre que possa carregar esses dados; identificadores são IDs técnicos. A inclusão de campos é compatível somente quando opcionais e com comportamento padrão documentado. Alteração incompatível exige nova `versao` do schema (e estratégia de publicação/consumo paralela); não se reutiliza a versão existente.
