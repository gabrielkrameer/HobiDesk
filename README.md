# HobiDesk — Sistema de Chamados de TI

Monorepo do **Sistema de Chamados de TI**, organizado em três módulos:
- `api/` — API REST em **Kotlin + Spring Boot**, autenticação stateless JWT, controle de perfis (`SOLICITANTE`, `TECNICO`, `ADMIN`), ciclo de vida de chamados, cálculo e pausa de SLA, upload de anexos em pasta local, fechamento automático após 7 dias, painel de indicadores e documentação OpenAPI/Swagger.
- `web/` — Aplicação web em **Angular** para técnicos e gestor de TI *(em desenvolvimento)*.
- `app/` — Aplicativo Android em **Kotlin + Jetpack Compose** para solicitantes *(em desenvolvimento)*.

---

## Pré-requisitos
- **Java 17+** (JDK 17 ou 21 recomendado no `JAVA_HOME`)
- **PostgreSQL 16** (local ou via Docker Compose)

---

## Como subir o banco de dados

Usando Docker Compose:

```bash
docker compose up -d
```

Ou configure as variáveis de ambiente apontando para um PostgreSQL local:

```bash
DB_URL=jdbc:postgresql://localhost:5433/chamados_ti
DB_USER=chamados_user
DB_PASSWORD=chamados_password
```

As migrações **Flyway** (`api/src/main/resources/db/migration`) executam automaticamente ao iniciar a API:
- `V1__create_schema.sql` — 10 tabelas do escopo base
- `V2__seed_initial_data.sql` — usuários, setores, prioridades e categorias iniciais
- `V3__create_aviso.sql` — tabela `aviso` (desafio extra: painel de avisos e manutenções)
- `V4__create_resposta_rapida.sql` — tabela `resposta_rapida` + 3 modelos iniciais (desafio extra: respostas rápidas)

---

## Como rodar a API

```bash
cd api
./mvnw spring-boot:run
```

No Windows PowerShell (caso o `JAVA_HOME` global seja Java 8, aponte para JDK 17+):

```powershell
cd api
$env:JAVA_HOME="C:\Program Files\Java\jdk-20"
.\mvnw.cmd spring-boot:run
```

A API sobe em `http://localhost:8080`.

### Documentação Swagger UI (`RNF-06`)
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

---

## Usuários iniciais (Flyway `V2__seed_initial_data.sql`)

| Perfil | E-mail | Senha |
| :--- | :--- | :--- |
| `ADMIN` | `admin@hobidesk.com` | `123456` |
| `TECNICO` | `tecnico@hobidesk.com` | `123456` |
| `SOLICITANTE` | `solicitante@hobidesk.com` | `123456` |

> Faça `POST /api/auth/login` e use o token retornado no botão **Authorize** do Swagger (`Bearer <token>`).

---

## Principais endpoints (escopo base)

- **Autenticação (`RF-01`, `RF-02`)**: `/api/auth/login`, `/api/auth/me`, `/api/auth/senha`
- **Cadastros (`RF-03` a `RF-06`)**: `/api/usuarios`, `/api/setores`, `/api/categorias`, `/api/prioridades`
- **Chamados (`RF-10` a `RF-21`)**: `/api/chamados`, `/api/chamados/{id}`, `/assumir`, `/transferir`, `/prioridade`, `/pedir-informacao`, `/resolver`, `/confirmar`, `/reabrir`, `/cancelar`
- **Interações (`RF-16`, `RF-17`, `RF-22`)**: `/api/chamados/{id}/comentarios`, `/api/chamados/{id}/anexos`, `/api/chamados/{id}/anexos/{anexoId}/download`, `/api/chamados/{id}/avaliacao`
- **Indicadores (`RF-30` a `RF-33` — `ADMIN`)**: `/api/indicadores/painel`, `/totais`, `/sla`, `/tempos-por-tecnico`, `/avaliacoes-por-tecnico`

---

## Desafios extras (iniciativa própria além do escopo original)

Além de atender 100% dos requisitos da especificação base, foram propostos e implementados **por iniciativa própria** 5 desafios extras focados em produtividade da equipe de TI, prevenção de incidentes em massa e apoio gerencial:

1. **Painel de avisos e manutenções (`RN-024`)**: permite publicar avisos de manutenção programada ou incidentes em andamento (gerais ou por categoria) para evitar abertura em massa de chamados duplicados.
   - `GET /api/avisos/ativos` (qualquer usuário autenticado — App e Web; aceita `?categoriaId=` e `?incluirAgendados=true`)
   - `GET/POST/PUT/PATCH /api/avisos` (`TECNICO` e `ADMIN`)
2. **Sinalização de SLA em risco (`RN-025`)**: adiciona o campo booleano `slaEmRisco` nas respostas de listagem e detalhe de chamados quando um chamado ativo (`ABERTO` ou `EM_ATENDIMENTO`, não pausado e ainda não atrasado) está com **20% ou menos** do prazo total de solução restante.
3. **Busca textual na fila de chamados**: adiciona o parâmetro opcional `?q=` em `GET /api/chamados`, realizando busca case-insensitive por número (`AAAA-NNNNN`), título e descrição, combinável com todos os demais filtros da fila.
4. **Respostas rápidas / templates para técnicos**: cadastro de modelos de mensagens reutilizáveis (gerais ou vinculados a uma categoria) para agilizar respostas e soluções da equipe técnica.
   - `GET/POST/PUT/PATCH /api/respostas-rapidas` (`TECNICO` e `ADMIN`; aceita `?categoriaId=` e `?somenteAtivas=true`)
5. **Exportação CSV de relatórios gerenciais**: download direto de planilha CSV (UTF-8 com BOM para Excel, escape RFC-4180 e datas em `America/Sao_Paulo`) com todos os chamados e status de SLA do período.
   - `GET /api/indicadores/exportar-csv` (`ADMIN`; aceita `?inicio=` e `?fim=`)

---

## Testes unitários e Catálogo de Regras de Negócio

Executar todos os testes unitários (JUnit 5 + MockK):

```bash
cd api
./mvnw test
```

Consulte o catálogo completo de regras do escopo base (`RN-001` a `RN-023`) e dos desafios extras de iniciativa própria (`RN-024`, `RN-025` e demais recursos) vinculado aos respectivos testes em [`api/docs/regras-negocio.md`](api/docs/regras-negocio.md).
