# DroidMentor — Plano do Projeto

Este documento identifica as entregas de cada milestone, as tarefas planeadas e o membro responsável por cada uma.

**Membros**
- **Membro 1** — Guilherme Dias (52977)
- **Membro 2** — Miguel Almeida (52565)

> Nas tabelas, a coluna **Responsável** indica o membro (Membro 1, Membro 2 ou ambos).

---

## Milestone 1 — Plano do projeto (21/09/2026)

**Entregas:** repositório criado, `README.md` com a identificação do grupo, este plano.

| # | Tarefa | Responsável |
|---|--------|-------------|
| 1.1 | Criar o repositório no GitHub e dar acesso total aos docentes (Prof. Paulo Pereira, Prof. Diogo Cardoso) | Membro 1 |
| 1.2 | `README.md` com a identificação dos membros | Membro 2 |
| 1.3 | Plano do projeto (`PLANO.md`) com tarefas e responsáveis | Membro 1 + Membro 2 |
| 1.4 | Definir convenções: branches, Pull Requests, mensagens de commit | Membro 1 + Membro 2 |
| 1.5 | Criar a tag `mentor_1` | Membro 1 |

---

## Milestone 2 — Estado do projeto (12/10/2026)

**Objetivo:** aplicação navegável com todos os ecrãs implementados sobre dados *fake*, arquitetura base definida e estratégia de verificação escolhida.

**Entregas:** vídeo de 5–7 min (demonstração, decisões relevantes, estratégia de verificação, estado atual) com link no `README.md`.

| # | Tarefa | Responsável |
|---|--------|-------------|
| 2.1 | Esqueleto do projeto Android (Compose, Gradle, dependências) | Membro 1 |
| 2.2 | Classe `Application` como *service locator* e interfaces dos serviços (`MentorService`, `ConversationRepository`, `SettingsRepository`) com implementações *fake* | Membro 1 |
| 2.3 | Ecrã **Title** (menu principal) | Membro 2 |
| 2.4 | Ecrã **About** (informação da app e autores) | Membro 2 |
| 2.5 | Ecrã **Settings** (UI de introdução da chave da API) | Membro 2 |
| 2.6 | Ecrã **Chat History** (lista de conversas, botão "nova conversa") | Membro 1 |
| 2.7 | Ecrã **Active Chat** (lista de mensagens user/model, campo de input) | Membro 1 |
| 2.8 | Navegação entre ecrãs conforme a Figura 1 do enunciado | Membro 2 |
| 2.9 | ViewModels de cada ecrã, com estado exposto via `StateFlow` | Membro 1 + Membro 2 |
| 2.10 | Estratégia de verificação: testes unitários dos ViewModels com serviços *fake* e testes de UI Compose para os fluxos principais | Membro 1 + Membro 2 |
| 2.11 | Gravação do vídeo e tag `mentor_2` | Membro 1 + Membro 2 |

---

## Milestone 3 — Estado do projeto (16/11/2026)

**Objetivo:** comunicação real com a Gemini API, persistência local e funcionamento *offline-first*.

**Entregas:** vídeo de 5–7 min (demonstração, decisões relevantes, estado atual) com link no `README.md`.

| # | Tarefa | Responsável |
|---|--------|-------------|
| 3.1 | Modelos de pedido/resposta do `generateContent` com Kotlinx Serialization (`contents`, `role`, `parts`, `system_instruction`) | Membro 1 |
| 3.2 | Cliente Ktor para `generateContent` na variante *stateless*: envio do histórico completo, alternando papéis `user`/`model`, em cada pedido | Membro 2 |
| 3.3 | `system_instruction` com a persona de mentor de engenharia Android | Membro 1 |
| 3.4 | Persistência da chave da API com DataStore e ligação ao ecrã Settings | Membro 2 |
| 3.5 | Room: entidades `Conversation` e `Message`, DAOs e base de dados | Membro 2 |
| 3.6 | Repositório de conversas (Room como fonte de verdade; UI observa `Flow`) | Membro 2 |
| 3.7 | Verificação da conectividade antes de cada pedido e indicação clara ao utilizador quando está *offline* | Membro 2 |
| 3.8 | Tratamento de erros HTTP (ex.: 429, 500, chave inválida) com feedback ao utilizador sem *crashes* | Membro 1 |
| 3.9 | Remoção de conversas anteriores | Membro 2 |
| 3.10 | Testes: repositório (Room *in-memory*), cliente HTTP (Ktor `MockEngine`), ViewModels | Membro 1 + Membro 2 |
| 3.11 | Gravação do vídeo e tag `mentor_3` | Membro 1 + Membro 2 |

---

## Entrega final (12/12/2026)

**Objetivo:** aplicação completa, estável e com todas as funcionalidades integradas.

**Entregas:** versão final funcional, vídeo de demonstração de 5–7 min com link no `README.md`, tag `mentor_f`.

| # | Tarefa | Responsável |
|---|--------|-------------|
| F.1 | Reescrita de conversa: editar qualquer mensagem, invalidar as trocas seguintes e gerar novas respostas | Membro 1 |
| F.2 | Retomar a última conversa ativa ao arrancar a app (se o utilizador não a fechou explicitamente) | Membro 2 |
| F.3 | *(Opcional)* Imagens da galeria ou câmara: ficheiro guardado no armazenamento local, apenas o URI/caminho guardado no Room, envio como `inline_data` no pedido | Membro 1 + Membro 2 |
| F.4 | Polimento de UI/UX, estados de carregamento e vazios, mudanças de configuração (rotação) | Membro 2 |
| F.5 | Testes finais, correção de bugs e revisão do código | Membro 1 + Membro 2 |
| F.6 | Atualização do `README.md`, vídeo final e tag `mentor_f` | Membro 1 + Membro 2 |

---

## Distribuição de responsabilidades (resumo)

| Área | Responsável principal |
|------|----------------------|
| Arquitetura, *service locator*, ecrãs de conversa, modelos e persona da Gemini, tratamento de erros, reescrita de mensagens | Membro 1 |
| Ecrãs Title/About/Settings, navegação, cliente Ktor (Gemini), DataStore, Room, conectividade, retoma da última conversa | Membro 2 |
| Testes, imagens (opcional), vídeos, entregas | Membro 1 + Membro 2 |
