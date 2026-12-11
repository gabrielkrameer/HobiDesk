# Catálogo de Regras de Negócio — Sistema de Chamados de TI (`HobiPortal`)

Toda regra violada devolve **HTTP 422** com o ID da regra no campo `codigo` do corpo de erro (`ApiErrorResponse`), exceto quando especificado outro código HTTP (como `404` em `RN-017`).

Cada regra possui ao menos um teste unitário (JUnit 5 + MockK) cujo nome inicia pelo seu ID (`RN-XXX`).

---

## Abertura e prioridade

| ID | Regra | Testes vinculados |
| :--- | :--- | :--- |
| **RN-001** | O solicitante só abre chamado para si mesmo. O técnico pode abrir em nome de um colaborador; o chamado guarda quem é o solicitante e quem registrou. | `ChamadoServiceTest`: `RN-001 solicitante não pode abrir chamado para outro colaborador`; `RN-001 técnico pode abrir chamado em nome de colaborador registrando solicitante e quem registrou` |
| **RN-002** | O número do chamado é sequencial por ano, no formato `AAAA-NNNNN` (ex.: `2027-00042`), e reinicia em 1 a cada ano (`SELECT ... FOR UPDATE`). | `ChamadoSlaServiceTest`: `RN-002 gera número sequencial anual no formato AAAA-NNNNN e reinicia em novo ano` |
| **RN-003** | A prioridade inicial é a prioridade padrão da categoria. Só técnico ou admin altera a prioridade, com justificativa obrigatória. | `ChamadoServiceTest`: `RN-003 e RN-020 alterar prioridade recalcula prazos e registra histórico com justificativa` |
| **RN-004** | Na abertura, o sistema calcula o prazo de primeira resposta e o prazo de solução a partir da prioridade. Se a prioridade mudar, os prazos são recalculados a partir da data de abertura. | `ChamadoSlaServiceTest`: `RN-004 calcula prazos iniciais e recalcula a partir da abertura ao alterar prioridade`; `PrioridadeServiceTest`: `RN-004 rejeita prioridade quando horas de solução não é maior que primeira resposta` |
| **RN-022** | Categoria inativa não aparece para abertura de chamado; chamados já abertos nela continuam válidos. | `CategoriaServiceTest`: `RN-022 listagem para abertura retorna apenas categorias ativas`; `ChamadoServiceTest`: `RN-022 não permite abrir chamado em categoria inativa` |

---

## Atendimento

| ID | Regra | Testes vinculados |
| :--- | :--- | :--- |
| **RN-005** | Só são permitidas as transições de status do ciclo de vida; qualquer outra é rejeitada. | `ChamadoServiceTest`: `RN-005 rejeita transição inválida ao tentar resolver chamado em status Aberto` |
| **RN-006** | Só técnico ou admin assume um chamado. Ao assumir, ele vira o responsável, o status passa a `EM_ATENDIMENTO` e a data de primeira resposta é gravada, se ainda estiver vazia. | `ChamadoServiceTest`: `RN-006 ao assumir chamado técnico vira responsável, status passa para Em atendimento e grava primeira resposta` |
| **RN-007** | O técnico só altera chamados dos quais é o responsável; o admin altera qualquer chamado. | `ChamadoServiceTest`: `RN-007 técnico que não é o responsável não pode alterar o chamado` |
| **RN-008** | A transferência só pode ir para um técnico ativo diferente do atual e exige comentário com o motivo. | `ChamadoServiceTest`: `RN-008 transferência exige técnico ativo diferente do atual e grava motivo no histórico e comentário` |
| **RN-009** | O tempo em `AGUARDANDO_SOLICITANTE` não conta no prazo de solução: o prazo é estendido pelo tempo total em pausa. | `ChamadoServiceTest`: `RN-009 pedir informação grava comentário público, abre pausa e muda status para Aguardando solicitante`; `ChamadoSlaServiceTest`: `RN-009 encerrar pausa estende prazo de solução pelo tempo em espera` |
| **RN-010** | Quando o solicitante comenta em um chamado `AGUARDANDO_SOLICITANTE`, o chamado volta sozinho para `EM_ATENDIMENTO`. | `ChamadoComentarioServiceTest`: `RN-010 quando solicitante comenta em chamado Aguardando solicitante, encerra pausa e volta para Em atendimento` |
| **RN-011** | Resolver exige a descrição da solução, que fica visível ao solicitante. | `ChamadoServiceTest`: `RN-011 resolver chamado exige descrição da solução e grava data de resolução` |
| **RN-023** | Um chamado está atrasado quando a hora atual passou do prazo de solução (já estendido pelas pausas) e ele não está `RESOLVIDO`, `FECHADO` ou `CANCELADO`. | `ChamadoSlaServiceTest`: `RN-023 identifica chamado atrasado apenas quando passa do prazo e não está resolvido, fechado ou cancelado`; `RN-023 chamado pausado em Aguardando solicitante antes do vencimento não conta como atrasado durante a pausa` |

---

## Encerramento

| ID | Regra | Testes vinculados |
| :--- | :--- | :--- |
| **RN-012** | Depois de `RESOLVIDO`, o solicitante tem 7 dias para confirmar (`FECHADO`) ou reabrir. Passado esse prazo, a rotina agendada fecha o chamado. | `ChamadoServiceTest`: `RN-012 solicitante confirma solução e fecha o chamado`; `FechamentoAutomaticoServiceTest`: `RN-012 rotina agendada fecha chamados resolvidos há mais de 7 dias e grava histórico sem usuário` |
| **RN-013** | Reabrir exige motivo e devolve o chamado ao mesmo responsável, em `EM_ATENDIMENTO`. | `ChamadoServiceTest`: `RN-013 reabrir exige motivo e devolve chamado ao mesmo responsável em Em atendimento` |
| **RN-014** | Só o solicitante cancela, só com o chamado em `ABERTO` (ninguém assumiu ainda) e com motivo obrigatório. | `ChamadoServiceTest`: `RN-014 só cancela chamado em status Aberto` |
| **RN-015** | Só o solicitante avalia, uma única vez, com nota de 1 a 5, e só depois de o chamado estar `FECHADO`. | `ChamadoAvaliacaoServiceTest`: `RN-015 solicitante avalia chamado fechado com nota de 1 a 5`; `RN-015 impede avaliação antes de o chamado estar Fechado`; `RN-015 impede segunda avaliação no mesmo chamado`; `RN-015 técnico não pode avaliar chamado` |
| **RN-019** | Chamado `FECHADO` ou `CANCELADO` não aceita comentário, anexo nem alteração. | `ChamadoServiceTest`: `RN-019 chamado Fechado ou Cancelado não aceita alterações`; `ChamadoComentarioServiceTest`: `RN-019 chamado Fechado ou Cancelado não aceita comentário`; `ChamadoAnexoServiceTest`: `RN-019 chamado Cancelado ou Fechado não aceita anexos` |

---

## Visibilidade, anexos e usuários

| ID | Regra | Testes vinculados |
| :--- | :--- | :--- |
| **RN-016** | Comentário interno só é visto por técnico e admin; a API nunca devolve comentários internos ao solicitante. | `ChamadoServiceTest`: `RN-016 detalhe do chamado nunca devolve comentários internos ao solicitante`; `ChamadoComentarioServiceTest`: `RN-016 técnico pode criar comentário interno e solicitante nunca vê comentários internos` |
| **RN-017** | O solicitante só vê os próprios chamados; buscar o chamado de outra pessoa devolve `404`. | `ChamadoServiceTest`: `RN-017 solicitante buscando chamado de outra pessoa recebe 404` |
| **RN-018** | Cada chamado aceita até 5 anexos, de até 5 MB cada, nos tipos `image/jpeg`, `image/png` ou `application/pdf`. | `ChamadoAnexoServiceTest`: `RN-018 grava anexo válido em pasta local e persiste metadados`; `RN-018 rejeita mais de 5 anexos no mesmo chamado`; `RN-018 rejeita arquivo maior que 5 MB`; `RN-018 rejeita tipo de arquivo não permitido` |
| **RN-020** | Toda mudança de status, prioridade ou responsável grava um registro no histórico, com valor anterior, valor novo, usuário e data. | `ChamadoServiceTest`: `RN-020 toda mudança de status, prioridade ou responsável grava histórico com valor anterior, novo, usuário e data`; `RN-003 e RN-020 alterar prioridade recalcula prazos e registra histórico com justificativa` |
| **RN-021** | Usuário inativo não faz login. Um técnico com chamados em andamento não pode ser inativado; antes, os chamados dele devem ser transferidos. | `AuthServiceTest`: `RN-021 usuário inativo não faz login`; `UsuarioServiceTest`: `RN-021 impede inativar técnico que possui chamados em andamento`; `RN-021 permite inativar técnico sem chamados em andamento` |

---

## Desafios extras (iniciativa própria além do escopo original)

> **Nota de autoria:** As regras e funcionalidades listadas abaixo **não faziam parte da especificação original do projeto**. Elas foram propostas e implementadas por iniciativa própria como **desafios extras** para agregar valor operacional ao atendimento de TI e à gestão de chamados.

### Regras de negócio extras

| ID | Regra | Testes vinculados |
| :--- | :--- | :--- |
| **RN-024** | **(Painel de avisos e manutenções)** Em um aviso de manutenção programada ou incidente em andamento, a data de término (`fim_em`), quando informada, deve ser posterior à data de início (`inicio_em`). | `AvisoServiceTest`: `RN-024 rejeita aviso quando data de término não é posterior à data de início`; `aviso cria incidente vinculado a categoria com início imediato quando inicioEm é omitido`; `aviso permite encerrar manualmente alterando status para inativo` |
| **RN-025** | **(Sinalização de SLA em risco)** Um chamado ativo (`ABERTO` ou `EM_ATENDIMENTO`), que não está pausado nem atrasado, é sinalizado com `slaEmRisco = true` quando resta **20% ou menos** do prazo total de solução até `prazo_solucao`. | `ChamadoSlaServiceTest`: `RN-025 sinaliza SLA em risco quando restam 20 por cento ou menos do prazo de solução e chamado está ativo` |

### Funcionalidades extras implementadas

| Desafio extra | Descrição e endpoint / recurso | Cobertura de testes / implementação |
| :--- | :--- | :--- |
| **1. Painel de avisos e manutenções** | Divulgação de manutenções programadas e incidentes ativos (opcionalmente filtrados por categoria) para evitar abertura em massa de chamados duplicados. Endpoints: `GET /api/avisos/ativos`, `GET/POST/PUT/PATCH /api/avisos` (tabela `aviso`, migração `V3__create_aviso.sql`). | `AvisoServiceTest` (3 testes) |
| **2. Sinalização de SLA em risco (`slaEmRisco`)** | Campo booleano `slaEmRisco` incluído nos DTOs `ChamadoResumoResponse` e `ChamadoDetalheResponse`, permitindo destacar visualmente na fila os chamados próximos de estourar o SLA (`RN-025`). | `ChamadoSlaServiceTest`: `RN-025 sinaliza SLA em risco quando restam 20 por cento ou menos do prazo de solução e chamado está ativo` |
| **3. Busca textual na fila de chamados (`q`)** | Parâmetro de consulta opcional `q` em `GET /api/chamados` com busca case-insensitive por `numero`, `titulo` e `descricao` combinável com todos os demais filtros da fila. | `ChamadoSpecification.comFiltros` + `ChamadoController.listar` |
| **4. Respostas rápidas / templates para técnicos** | Cadastro de modelos de resposta reutilizáveis (opcionais por categoria) para agilizar comentários e soluções da equipe de TI. Endpoints: `GET/POST/PUT/PATCH /api/respostas-rapidas` (`TECNICO` e `ADMIN`, tabela `resposta_rapida`, migração `V4__create_resposta_rapida.sql` com 3 templates iniciais). | `RespostaRapidaServiceTest`: `EXTRA cria resposta rápida vinculada à categoria`; `EXTRA impede criar resposta rápida com título duplicado`; `EXTRA permite inativar resposta rápida` |
| **5. Exportação CSV de relatórios gerenciais** | Download de planilha CSV (`UTF-8` com BOM para abertura direta no Excel, escape RFC-4180 e datas formatadas em `America/Sao_Paulo`) com todos os chamados e indicadores de SLA do período. Endpoint: `GET /api/indicadores/exportar-csv` (`ADMIN`). | `IndicadoresServiceTest`: `EXTRA exportarCsv gera CSV com BOM UTF-8, escape RFC-4180 e datas em America Sao Paulo` |
