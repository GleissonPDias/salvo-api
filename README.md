# Salvô API — Back-end

API REST do **Salvô**, sistema de gestão para oficinas mecânicas. Este repositório contém o back-end em **Spring Boot 4 / Java 21**, responsável por autenticação, isolamento por oficina (SaaS multi-oficina), clientes, veículos, ordens de serviço, catálogo, estoque, financeiro, agenda e notificações.

O front-end React está em um repositório separado (`pi05`) e consome esta API via HTTP.

> **Status:** em desenvolvimento. A API está publicada em `https://salvo-api.onrender.com`.
> Documentação interativa (Swagger UI): `https://salvo-api.onrender.com/swagger-ui/index.html`.

---

## Sumário

- [Visão geral](#visão-geral)
- [Tecnologias](#tecnologias)
- [Como rodar localmente](#como-rodar-localmente)
- [Variáveis de ambiente](#variáveis-de-ambiente)
- [Autenticação](#autenticação)
- [Multi-oficina (tenancy)](#multi-oficina-tenancy)
- [Grupos de endpoints](#grupos-de-endpoints)
- [Funcionalidades principais](#funcionalidades-principais)
- [Boxes e dados da oficina](#boxes-e-dados-da-oficina)
- [Banco de dados e Flyway](#banco-de-dados-e-flyway)
- [Deploy no Render](#deploy-no-render)
- [Estrutura do projeto](#estrutura-do-projeto)
- [Erros e validação](#erros-e-validação)
- [Documentação detalhada](#documentação-detalhada)
- [Problemas comuns](#problemas-comuns)

---

## Visão geral

| Item | Descrição |
| --- | --- |
| Framework | Spring Boot 4.1.1 |
| Java | 21 |
| Banco | PostgreSQL (Supabase) |
| Migrações | Flyway (`src/main/resources/db/migration`) |
| ORM | Spring Data JPA / Hibernate (`ddl-auto=validate`) |
| Autenticação | JWT do Supabase Auth (OAuth2 Resource Server) |
| Documentação | springdoc OpenAPI / Swagger UI |
| Build | Maven (`mvnw`) |
| Deploy | Render (Docker) |

Princípios do projeto:

- **Multi-oficina:** toda consulta e escrita é filtrada pela oficina do usuário autenticado.
- **Migrações aditivas:** nenhuma migração apaga dados existentes.
- **Contrato estável:** o front-end antigo continua funcionando durante a evolução do schema.
- **Validação no banco:** regras críticas (estoque, numeração, unicidade) também existem no PostgreSQL.

---

## Tecnologias

- Spring Boot Web MVC
- Spring Data JPA
- Spring Security + OAuth2 Resource Server
- Bean Validation (`jakarta.validation`)
- Flyway
- PostgreSQL / Supabase
- Lombok
- springdoc OpenAPI
- Maven

---

## Como rodar localmente

### Pré-requisitos

- Java 21 (JDK)
- PostgreSQL 15+ (local, Docker ou Supabase)
- Maven (ou use o wrapper `./mvnw`)

### Passo a passo

```bash
# 1. Clonar o repositório
git clone <url-do-repositorio>
cd salvo-api

# 2. Configurar as variáveis de ambiente (veja a seção abaixo)
export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/postgres"
export SPRING_DATASOURCE_USERNAME="postgres"
export SPRING_DATASOURCE_PASSWORD="postgres"
export SUPABASE_AUTH_JWK_SET_URI="https://SEU-PROJETO.supabase.co/auth/v1/.well-known/jwks.json"
export SUPABASE_AUTH_URL="https://SEU-PROJETO.supabase.co/auth/v1"
export SUPABASE_ANON_KEY="sua-anon-key"

# 3. Subir a aplicação (Flyway aplica as migrações automaticamente)
./mvnw spring-boot:run
```

A API sobe em `http://localhost:8080`.

### Scripts úteis

| Comando | O que faz |
| --- | --- |
| `./mvnw spring-boot:run` | Inicia a API em desenvolvimento |
| `./mvnw clean package` | Gera o JAR em `target/` |
| `./mvnw test` | Executa os testes |
| `java -jar target/salvo-api-0.0.1-SNAPSHOT.jar` | Executa o JAR gerado |

### Perfis

O projeto usa `SPRING_PROFILES_ACTIVE` (vazio por padrão). Para configurações locais que não devem ir para o Git, crie `src/main/resources/application-local.properties` e rode com:

```bash
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

---

## Variáveis de ambiente

Todas têm valor padrão em `src/main/resources/application.properties`, mas em produção devem ser definidas explicitamente.

### Banco de dados

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/postgres` | URL JDBC do PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | Usuário do banco |
| `SPRING_DATASOURCE_PASSWORD` | `postgres` | Senha do banco |

### Supabase Auth

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `SUPABASE_AUTH_ISSUER` | `https://seu-projeto.supabase.co/auth/v1` | Emissor esperado do JWT |
| `SUPABASE_AUTH_JWK_SET_URI` | `https://seu-projeto.supabase.co/auth/v1/.well-known/jwks.json` | Chaves públicas para validar o JWT |
| `SUPABASE_AUTH_URL` | `https://gkgnfxkbwexpihqybcue.supabase.co/auth/v1` | Base do Supabase Auth usada em login/cadastro |
| `SUPABASE_ANON_KEY` | vazio | Chave anon usada em `/auth/login` e `/auth/registrar` |
| `SUPABASE_SERVICE_ROLE_KEY` | vazio | Chave de serviço usada pela Admin API para cadastrar funcionários, redefinir senha e banir usuários |
| `SUPABASE_JWT_SECRET` | vazio | Reservado para validação simétrica legada |

> Sem `SUPABASE_ANON_KEY`, o login e o cadastro retornam erro de regra de negócio explicando que a chave precisa ser configurada. Sem `SUPABASE_SERVICE_ROLE_KEY`, os endpoints de equipe que dependem do Supabase Admin retornam `503`; o restante da API continua funcionando.

### Flyway / JPA

| Propriedade | Valor | Observação |
| --- | --- | --- |
| `spring.flyway.enabled` | `true` | Migrações aplicadas no start |
| `spring.flyway.baseline-on-migrate` | `true` | Bancos já existentes recebem baseline |
| `spring.flyway.baseline-version` | `0` | V1 roda em bancos legados |
| `spring.flyway.validate-on-migrate` | `true` | Checksums validados |
| `spring.flyway.postgresql.transactional.lock` | `false` | Evita deadlock no Supabase |
| `spring.jpa.hibernate.ddl-auto` | `validate` | O schema é responsabilidade do Flyway |

---

## Autenticação

A identidade é gerenciada pelo **Supabase Auth**; a API apenas valida o JWT e associa o `sub` do token ao usuário local (`usuarios.auth_user_id`).

### Login

```http
POST /auth/login
Content-Type: application/json

{
  "email": "usuario@oficina.com",
  "password": "12345678"
}
```

Resposta (snake_case, igual ao contrato do Supabase):

```json
{
  "access_token": "eyJ...",
  "token_type": "bearer",
  "expires_in": 3600,
  "refresh_token": "..."
}
```

O front-end guarda o token e envia `Authorization: Bearer <access_token>` em todas as chamadas.

### Cadastro de oficina

```http
POST /auth/registrar
Content-Type: application/json

{
  "nomeOficina": "Auto Mecânica Silva",
  "nomeUsuario": "Carlos Silva",
  "email": "carlos@silva.com",
  "password": "12345678",
  "telefone": "(11) 99999-9999",
  "cnpj": "00.000.000/0001-00"
}
```

O fluxo:

1. Verifica e-mail/CNPJ duplicado no banco local.
2. Cria o usuário no Supabase Auth (`/signup`).
3. Cria a oficina e o usuário local com cargo `ADMIN`.
4. Cria o checklist padrão da oficina (12 itens).
5. Retorna tokens **se a confirmação de e-mail estiver desabilitada** no Supabase; caso contrário, retorna apenas os dados do usuário e o front exibe a mensagem de confirmação.

### Usuário logado

```http
GET /auth/me
Authorization: Bearer <token>
```

Retorna `id`, `oficinaId`, `oficinaNome`, `nome`, `email`, `cargo`, `perfil`, `ativo`, `executaOs`, `telefone`, `especialidades`, `lider`, `comissaoPercentual`, `corAgenda`, `fotoUrl`, `deveTrocarSenha`, `dono` e `permissoes`.

`perfil` é `ADMIN`, `FUNCIONARIO` ou `VENDEDOR`. `executaOs` indica se o usuário pode ser escolhido como mecânico responsável na OS. `dono` identifica o usuário que faz login direto no app; `permissoes` lista os módulos liberados (administradores recebem todos).

### Rotas públicas

- `POST /auth/login`
- `POST /auth/registrar`
- `GET /actuator/health`
- `/v3/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`
- `OPTIONS /**` (preflight CORS)

Todas as demais exigem JWT válido.

---

## Multi-oficina (tenancy)

- O JWT contém o `sub` do Supabase (`auth.uid`).
- `OficinaContexto` resolve o usuário local pelo `auth_user_id` e obtém `oficina_id`.
- Serviços e repositórios sempre filtram por `oficina_id`.
- O banco tem RLS habilitado em `public`; a policy permissiva (`api_role_full_access`) é criada para o papel da API (`postgres`). `anon` e `authenticated` não recebem grants — o front nunca fala direto com o banco.
- Se um JWT válido não tiver usuário local correspondente **ou** o usuário estiver inativo, a API responde `403 ACESSO_NEGADO`.
- O perfil (`ADMIN`/`FUNCIONARIO`/`VENDEDOR`) e as permissões por módulo são lidos do banco, não do JWT, e aplicados com `@PreAuthorize` via `@permissoes` (`PermissaoService`). Administradores têm acesso total; funcionários e vendedores acessam apenas os módulos marcados. Equipe (escrita), Configurações (`PUT /oficina`) e Auditoria são exclusivos do `ADMIN`.

---

## Grupos de endpoints

Referência completa, com corpos de requisição e resposta em [docs/API.md](docs/API.md).

| Grupo | Base | Resumo |
| --- | --- | --- |
| Auth | `/auth` | Login, cadastro de oficina, usuário logado (`/me`), troca de usuário e senhas |
| Oficina | `/oficina` | Dados cadastrais e parâmetros da oficina (`PUT` restrito a `ADMIN`) |
| Boxes | `/boxes` | CRUD de boxes de atendimento (`POST`/`PUT`/`DELETE` restritos a `ADMIN`) |
| Clientes | `/clientes` | CRUD paginado com busca e `numero` sequencial por oficina; exclusão lógica |
| Veículos | `/veiculos`, `/clientes/{id}/veiculos` | CRUD paginado por oficina com `numero` sequencial; inativação lógica (`DELETE`) e reativação |
| Ordens de Serviço | `/ordens-servico` | Lista paginada, detalhe por número, status, serviços, peças e histórico |
| Vistoria | `/ordens-servico/{numero}/vistoria` | Vistoria de entrada com danos e `checklist` JSONB |
| Orçamentos | `/orcamentos` | CRUD de orçamentos, itens avulsos/catálogo, fluxo de status e conversão em OS |
| Catálogo | `/servicos`, `/pecas`, `/mecanicos` | Serviços, peças, peças sugeridas e equipe técnica |
| Estoque | `/pecas/{id}/movimentacoes`, `/estoque/movimentacoes` | Entradas, saídas, devoluções, ajustes e histórico com custo médio |
| Fornecedores | `/fornecedores` | CRUD de fornecedores com exclusão lógica |
| Pedidos de compra | `/pedidos-compra` | Criação com numeração por oficina, recebimento e entrada automática no estoque |
| Financeiro | `/pagamentos`, `/despesas` | Contas a receber e a pagar (listagem paginada e status) |
| Agenda | `/agendamentos` | Agendamentos paginados por período, status, mecânico e box |
| Equipe | `/usuarios` | Cadastro e gestão de funcionários via Supabase Admin (escrita somente `ADMIN`) |
| Auditoria | `/auditoria` | Relatório paginado de ações com usuário, data/hora, módulo e resumo (somente `ADMIN`) |
| Notificações | `/notificacoes` | Listagem, contador de não lidas e marcação |

---

## Funcionalidades principais

### Multi-oficina e numeração sequencial

- Todas as entidades principais vinculam-se a `oficinas` (`oficina_id`).
- Unicidade de placa, chassi, CPF/CNPJ, código de serviço/peça, nome de box e fornecedor é garantida **por oficina**.
- Numeração sequencial automática por oficina para `ordens_servico`, `orcamentos` e `pedidos_compra` via tabela `oficina_sequencias` e funções PostgreSQL atômicas (números imutáveis por trigger).
- `clientes` e `veiculos` possuem coluna `numero` sequencial por oficina (adicionada na `V4`).

### Ordens de serviço, orçamentos e vistoria

- Status de OS (`V2`): `ABERTA`, `EM_ORCAMENTO`, `EM_DIAGNOSTICO`, `AGUARDANDO_APROVACAO`, `AGUARDANDO_PECA`, `EM_EXECUCAO`, `EM_TESTE`, `PRONTA`, `ENTREGUE` e `CANCELADA` (`CONCLUIDA` mantida inativa como legado).
- Cabeçalho completo da OS com prioridade (enum nativo `prioridade_os`), previsão de entrega, nível de combustível, km entrada/saída, desconto (valor/percentual), forma de pagamento, garantia, aprovação e cancelamento, além de trilha em `os_historico` e autoria (`criadoPorId`, `criadoPorNome`).
- Vistoria de entrada (`GET/PUT /ordens-servico/{numero}/vistoria`) com registro de danos (`os_vistoria_danos`) e `checklist` JSONB (`V5`).
- Orçamentos (`/orcamentos`) com itens de catálogo ou avulsos, fluxo de status (`RASCUNHO`, `ENVIADO`, `APROVADO`, `REJEITADO`, `CONVERTIDO`, `CANCELADO`) e conversão em OS (`POST /orcamentos/{id}/converter`).

### Catálogo, estoque e compras

- CRUD de serviços e peças com geração automática de código (`SV-001`, `PC-001`) e peças sugeridas por serviço (`servico_pecas_sugeridas`).
- Movimentações de estoque (`entrada`, `devolucao`, `saida`, `ajuste`) com trigger `BEFORE INSERT` (`fn_aplica_movimentacao_estoque`) usando `SELECT ... FOR UPDATE`, bloqueio de saldo negativo e atualização de custo médio ponderado em entradas com custo.
- Pedidos de compra (`/pedidos-compra`) com numeração por oficina; ao alterar para `RECEBIDO`, dá entrada automática das quantidades pendentes no estoque.

### Equipe, permissões e auditoria

- Perfis `ADMIN`, `FUNCIONARIO` e `VENDEDOR` (`V3`).
- `usuarios.dono` identifica o único usuário com login direto via `/auth/login`; funcionários entram via troca de usuário (`/auth/trocar-usuario`) com senha temporária e troca obrigatória (`deve_trocar_senha`).
- `usuario_permissoes`: módulos `CLIENTES`, `VEICULOS`, `OS`, `ORCAMENTOS`, `ESTOQUE`, `AGENDA` e `FINANCEIRO` aplicados com `@PreAuthorize` via `@permissoes`.
- `auditoria`: `AuditoriaInterceptor` + `AuditoriaResponseCacheFilter` registram toda escrita `2xx` com usuário, módulo, entidade, ID e resumo extraído da resposta; consulta paginada em `GET /auditoria` (somente `ADMIN`).
- `GET /usuarios` exige permissão `ORCAMENTOS` e oculta dados sensíveis (`email`, `telefone`, `comissaoPercentual`, `permissoes`) para não-administradores; escrita em `/usuarios` é exclusiva de `ADMIN`.

### Financeiro, agenda e notificações

- `pagamentos` (contas a receber) e `despesas` (contas a pagar) com listagem paginada e status validados.
- `agendamentos` paginados com filtro por status/período e validação `fim > inicio`.
- `notificacoes` por oficina/usuário, com contador de não lidas.

---

## Boxes e dados da oficina

- `GET /boxes` (ativos por padrão, `incluirInativos=true` para todos), `POST /boxes`, `PUT /boxes/{id}` e `DELETE /boxes/{id}` (desativação). Escrita restrita ao `ADMIN`; nome único por oficina.
- `GET /oficina` e `PUT /oficina` com dados cadastrais (nome fantasia, CNPJ, contatos, endereço, validade de orçamento, desconto máximo e cor primária). Usados no cabeçalho dos documentos impressos. Escrita restrita ao `ADMIN`.
- Não exige migração nova: usa as tabelas `boxes` e `oficinas` já criadas pela V1/V2/V4.

Detalhes e exemplos em [docs/API.md](docs/API.md#boxes-e-oficina).

## Banco de dados e Flyway

As migrações ficam em `src/main/resources/db/migration`:

| Versão | Arquivo | Conteúdo |
| --- | --- | --- |
| V1 | `V1__baseline.sql` | Schema consolidado (34 tabelas, 6 enums, 9 funções, 1 view, triggers, RLS e políticas) |
| V2 | `V2__seed_status_ordens_servico.sql` | Seed idempotente dos 11 status de Ordem de Serviço |
| V3 | `V3__perfil_vendedor.sql` | Atualiza `usuarios_perfil_chk` para aceitar `ADMIN`, `FUNCIONARIO` e `VENDEDOR` |
| V4 | `V4__numero_por_oficina_clientes_veiculos.sql` | Adiciona `numero` sequencial por oficina em `clientes` e `veiculos` com backfill e índices únicos |
| V5 | `V5__os_vistoria_checklist.sql` | Adiciona coluna `checklist` (`jsonb`) em `os_vistorias` |

Regras importantes:

- **Nunca edite uma migração já aplicada em produção.** Toda mudança nova entra em uma nova versão (`V6`, `V7`...).
- Novas migrações devem ser **idempotentes** e **aditivas**.
- Detalhes de triggers, RLS e validação local estão em [docs/BANCO-E-MIGRACOES.md](docs/BANCO-E-MIGRACOES.md).
- As migrações anteriores à consolidação estão no histórico do git (commit `1ab2bdf` e anteriores).

---

## Deploy no Render

1. Configure as variáveis de ambiente no Render (`SPRING_DATASOURCE_*`, `SUPABASE_*` e `SUPABASE_SERVICE_ROLE_KEY`).
2. Faça o deploy da `main`.
3. No start, o Flyway aplica as migrações pendentes (`V1`–`V5`).
4. Confirme nos logs:
   - `Successfully applied ... migration`;
   - `Started SalvoApiApplication`;
   - nenhuma falha de `ddl-auto=validate`.
5. Verifique `GET /actuator/health` e o Swagger (`/swagger-ui/index.html`).

O `Dockerfile` usa build em duas etapas (Maven 3.9 + Eclipse Temurin JRE 21) e expõe a porta `8080`.

---

## Estrutura do projeto

```text
salvo-api/
├── Dockerfile
├── pom.xml
├── mvnw / mvnw.cmd
├── docs/
│   ├── ALTERACOES.md
│   ├── API.md
│   ├── BANCO-E-MIGRACOES.md
│   └── PLANO-EQUIPE.md
└── src/
    ├── main/
    │   ├── java/com/salvo/salvo_api/
    │   │   ├── configs/        # Segurança JWT, CORS, OpenAPI, OficinaContexto, Auditoria
    │   │   ├── controllers/    # 16 controllers REST
    │   │   ├── domain/         # Enums de domínio (PerfilUsuario, ModuloPermissao, etc.)
    │   │   ├── dtos/           # Records de entrada/saída com Bean Validation
    │   │   ├── entities/       # 27 classes JPA
    │   │   ├── exceptions/     # Exceções de domínio e GlobalExceptionHandler
    │   │   ├── repositories/   # 20 repositórios Spring Data JPA
    │   │   ├── services/       # 19 services com regras de negócio
    │   │   └── SalvoApiApplication.java
    │   └── resources/
    │       ├── application.properties
    │       └── db/migration/   # V1 a V5 (Flyway)
    └── test/                   # Testes de contexto e unitários (Mockito + AssertJ)
```

---

## Erros e validação

Formato único de erro (`ErroDTO`):

```json
{
  "codigo": "REGRA_DE_NEGOCIO",
  "mensagem": "Estoque insuficiente da peça 12: saldo 2, movimento -5",
  "detalhes": [],
  "timestamp": "2026-11-10T12:00:00Z"
}
```

| HTTP | Código | Quando |
| --- | --- | --- |
| 400 | `VALIDACAO` | Erro de sintaxe ou parâmetro obrigatório ausente |
| 401 | — | Token ausente, inválido ou expirado |
| 403 | `ACESSO_NEGADO` | Usuário sem oficina/registro local, inativo ou sem permissão |
| 404 | `NAO_ENCONTRADO` | Recurso inexistente na oficina ou rota inválida |
| 405 | `METODO_NAO_PERMITIDO` | Método HTTP não suportado na rota |
| 409 | `CONFLITO` | Unicidade (CPF, placa, código, e-mail...) |
| 422 | `VALIDACAO` | Campos inválidos (com `detalhes`) |
| 422 | `REGRA_DE_NEGOCIO` | Regra de negócio ou integridade referencial violada |
| 503 | `SERVICO_INDISPONIVEL` | Dependência externa não configurada (ex.: `SUPABASE_SERVICE_ROLE_KEY`) |
| 500 | `ERRO_INTERNO` | Falha inesperada |

---

## Documentação detalhada

- [docs/API.md](docs/API.md) — referência de endpoints, contratos e exemplos.
- [docs/BANCO-E-MIGRACOES.md](docs/BANCO-E-MIGRACOES.md) — schema, triggers, RLS, V1–V5 e validação local.
- [docs/ALTERACOES.md](docs/ALTERACOES.md) — changelog das entregas.
- [docs/PLANO-EQUIPE.md](docs/PLANO-EQUIPE.md) — plano de cadastro de equipe e permissões.

---

## Problemas comuns

**`Schema-validation: missing column` ou `wrong column type` no start**
O banco está atrás das migrações ou uma migração nova não foi aplicada. Verifique se o Flyway rodou (`spring.flyway.enabled=true`) e se `ddl-auto=validate` está falhando por divergência real entre entidade e schema.

**`Flyway detected resolved migration not applied to database`**
Há migração nova no repositório que ainda não foi aplicada no banco. Faça o deploy/restart e confira os logs.

**401 com erro de CORS no navegador**
Token inválido/expirado pode fazer a API responder 401 **sem** cabeçalhos CORS; o navegador exibe erro de CORS. Faça login novamente antes de investigar o `CorsConfig`.

**`anon-key` não configurada**
Defina `SUPABASE_ANON_KEY` no ambiente. Sem ela, `/auth/login` e `/auth/registrar` não funcionam.

**Deadlock na migração**
A V4 ignora `flyway_schema_history` no loop de RLS justamente para evitar o deadlock entre `ALTER TABLE` e o advisory lock do Flyway. Se você criar uma migração nova com loop de RLS, mantenha essa exclusão.

**Banco vazio falha na V2**
A `V2` do repositório não é totalmente compatível com um banco criado do zero (dependência do enum `tipo_orcamento_item`). A validação local usa uma cópia corrigida em `/tmp`, sem alterar o arquivo versionado. Veja [docs/BANCO-E-MIGRACOES.md](docs/BANCO-E-MIGRACOES.md).
