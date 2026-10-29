# Guía completa de Cursor — maximiza tu suscripción

Documento de referencia (2025–2026) basado en la [documentación oficial](https://cursor.com/docs) y el [índice llms.txt](https://cursor.com/llms.txt).

El producto evoluciona rápido: si algo no aparece en tu build, actualiza Cursor y contrasta con los enlaces.

---

## 0. Qué desbloquea cada plan

| Plan (X Subscription) | Precio aprox. | Uso incluido | Destacados |
| --- | --- | --- | --- |
| Free | $0 | Limitado | Agent, Chat, Tab con modelos Cursor |
| Plus | $8/mes | Base (pool semanal) | Solo modelos Cursor; **sin** Auto avanzado, Cloud Agents, Bugbot, Origin, terceros |
| Premium | $30/mes | ~4× Plus | Cloud Agents, Automations, Bugbot, Origin, modelos terceros (crédito) |
| Super | $100/mes | ~15× Plus | Todo Premium + prioridad en picos |
| Ultra | $200/mes | ~50× Plus | Todo Super + acceso temprano a novedades |
| Teams | Por asiento | Según tier | Admin, marketplace de equipo, SSO, analytics |
| Enterprise | Custom | Pooled | SCIM, controles avanzados |

**Legacy** (si aún los tienes): Pro ≈ Premium, Pro+ ≈ Super, Ultra ≈ Ultra. Dos pools mensuales (Cursor Models + Other Models).

Fuentes: [Models & Pricing](https://cursor.com/docs/models-and-pricing.md) · [Pricing help](https://cursor.com/help/account-and-billing/pricing.md)

**Tip de valor:** usa Composer 2.5 / Grok para el día a día (pool incluido) y reserva Claude/GPT/Gemini para arquitectura, seguridad o bugs difíciles.

---

## 1. Funciones core del IDE

### 1.1 Tab completion

| | |
| --- | --- |
| **Qué hace** | Autocompletado predictivo multi-línea según ediciones recientes, contexto y linter. |
| **Cuándo** | Escritura fluida, boilerplate, correcciones locales. |
| **Tip** | Tras aceptar con `Tab`, otra `Tab` puede saltar al siguiente punto útil. `Cmd/Ctrl+→` acepta palabra a palabra. |
| **Docs** | [Tab](https://cursor.com/help/ai-features/tab.md) |

### 1.2 Inline Edit → selección + Agent

| | |
| --- | --- |
| **Qué hace hoy** | `Cmd/Ctrl+K` / `L` / `I` abre el Agent con el código seleccionado referenciado. |
| **Tip** | No busques un panel “Inline Edit” aparte; el flujo oficial es seleccionar → instruir al Agent. |
| **Docs** | [Agent](https://cursor.com/help/ai-features/agent.md) |

### 1.3 Panel Agent / Chat

| | |
| --- | --- |
| **Qué hace** | Busca en el repo, edita, corre terminal, browser, MCP, etc. Acceso: `Cmd/Ctrl+I`. |
| **Tip** | Sé específico. `Enter` encola mensajes; `Cmd/Ctrl+Enter` dirige al Agent ya. |
| **Docs** | [Agent overview](https://cursor.com/docs/agent/overview.md) |

### 1.4 Modos: Agent / Ask / Plan / Debug / Design

| Modo | Qué hace | Cuándo usarlo |
| --- | --- | --- |
| **Agent** | Edita, terminal, tools | Implementar (default) |
| **Ask** | Solo lectura | Explorar sin tocar código |
| **Plan** | Investiga, plan en markdown → “Build” | Features multi-archivo / arquitectura |
| **Debug** | Hipótesis → logs → reproduce → fix | Bugs difíciles, races, perf |
| **Design** | Anota UI en el browser del Agents Window | Frontend visual (`Cmd+Shift+D`) |

Cambio rápido: `Shift+Tab` o menú de modos. Cada modo tiene **contexto propio**.

Docs: [Ask](https://cursor.com/help/ai-features/ask-mode.md) · [Plan](https://cursor.com/docs/agent/plan-mode.md) · [Debug](https://cursor.com/docs/agent/debug-mode.md) · [Design](https://cursor.com/docs/agent/design-mode.md)

### 1.5 “Composer” hoy

- La UI antigua **Composer** fue absorbida por **Agent**.
- **Composer 2.5** es el modelo propio de Cursor (rápido, barato, pool incluido). Ideal para UI y trabajo diario.

---

## 2. Contexto: cómo alimentar al Agent

### 2.1 @ mentions y contexto

| Mención / vía | Uso |
| --- | --- |
| `@archivo` / `@carpeta` | Adjuntar contexto explícito |
| `@Terminals` | Salida de builds/tests |
| `@Chats` | Retomar decisiones de chats previos |
| `@Commit` / `@Branch` | Diffs para reviews |
| `@Browser` | Contexto del browser integrado |
| Imágenes | Arrastra o `Cmd/Ctrl+V` (mockups, errores) |

Hoy muchas cosas antiguas (`@web`, `@git`, `@linter`) se hacen en **lenguaje natural** o con tools del Agent.

Docs: [Context](https://cursor.com/help/customization/context.md) · [Prompting](https://cursor.com/docs/agent/prompting.md)

### 2.2 Rules (instrucciones persistentes)

| Tipo | Dónde |
| --- | --- |
| Project | `.cursor/rules/*.mdc` |
| User | Settings → User Rules |
| Team | Dashboard del equipo |
| Simple | `AGENTS.md` (también anidado por carpeta) |

Aplicación: Always / Intelligent / Globs / Manual (`@regla`).

**Buenas prácticas**

1. Empieza mínimo; añade reglas cuando el Agent **repite** el mismo error.
2. Always Apply solo para no negociables.
3. Globs por área (`**/*.tsx`, `api/**`).
4. Referencia archivos canónicos con `@plantilla.ts` en vez de pegar código largo.
5. Separar Bugbot (`.cursor/BUGBOT.md`) de rules de Agent.
6. Precedencia típica: Team → Project → User. Rules **no** afectan Tab.

Docs: [Rules](https://cursor.com/docs/rules.md)

### 2.3 Memories

- En el **IDE**, Memories fueron **retiradas** (~2.1.17+). Exporta a Rules si aún tienes.
- En **Automations**, siguen existiendo Memories entre runs.

Persistencia diaria recomendada: **Rules + Skills + User Rules**.

### 2.4 Ignore files

- `.cursorignore` (+ `.gitignore`) excluye del contexto.
- Por defecto suelen ignorarse `.env`, `.git/`, locks.
- **Ojo:** terminal y MCP pueden seguir leyendo rutas ignoradas; no es sandbox total.

Docs: [Ignore files](https://cursor.com/help/customization/ignore-files.md)

---

## 3. Capas avanzadas (aquí se explota la suscripción)

### 3.1 MCP (Model Context Protocol)

Conecta Linear, Figma, Notion, bases de datos, APIs, etc.

| Transport | Uso típico |
| --- | --- |
| `stdio` | Local, un usuario |
| SSE / Streamable HTTP | Remoto, multi-usuario, OAuth |

Config: página **Customize**, `.cursor/mcp.json`, `~/.cursor/mcp.json`.

**Tip:** marketplace oficial + [cursor.directory](https://cursor.directory). Secrets con `${env:…}`.

Docs: [MCP](https://cursor.com/docs/mcp.md)

### 3.2 Skills (`SKILL.md`)

Playbooks que el Agent carga cuando aplican o vía `/nombre`.

| Ubicación | Alcance |
| --- | --- |
| `.cursor/skills/` | Proyecto (git) |
| Agent Store personal | Todos tus proyectos (sync) |
| Built-ins | Gestionados por Cursor |

**Skills built-in útiles**

| Skill | Para qué |
| --- | --- |
| `/create-rule` | Crear rules |
| `/create-skill` | Crear skills |
| `/create-hook` | Automatizar ciclo del Agent |
| `/create-subagent` | Subagentes custom |
| `/canvas` | Artefactos React interactivos |
| `/automate` | Automations programadas/eventos |
| `/autopilot` | Mantener un PR merge-ready |
| `/review` / `/review-bugbot` / `/review-security` | Reviews |
| `/split-to-prs` | Partir trabajo grande en PRs |
| `/loop` | Repetir prompt/skill en intervalo |
| `/sdk` | Integrar Cursor SDK |

`Option/Alt+Enter` = Custom Mode (skill activo toda la sesión).

Docs: [Skills](https://cursor.com/docs/skills.md)

### 3.3 Hooks (policy en el loop)

Scripts JSON stdin/stdout en eventos del Agent.

| Evento | Uso típico |
| --- | --- |
| `afterFileEdit` | Formatter / lint auto |
| `beforeShellExecution` | Bloquear `rm`, deploy a prod |
| `beforeMCPExecution` | Gate de tools externas |
| `beforeSubmitPrompt` | Detectar secretos en el prompt |
| `sessionStart` | Inyectar contexto |
| `subagentStart` / `Stop` | Controlar delegación |

Config: `.cursor/hooks.json` (proyecto) o `~/.cursor/hooks.json` (usuario).

**Tip:** hooks de proyecto van a Cloud Agents; hooks solo de usuario local **no**.

Docs: [Hooks](https://cursor.com/docs/hooks.md)

### 3.4 Subagents

Agentes hijos con contexto propio (paralelo / especialización).

- Built-in: Explore, Browser, etc.
- Custom: `.cursor/agents/*.md`
- Cloud: `/in-cloud`, `/autopilot`

**Skills** = tareas cortas repetibles. **Subagents** = investigación larga o trabajo en paralelo (cuestan ×N tokens).

Docs: [Subagents](https://cursor.com/docs/subagents.md)

### 3.5 Cloud Agents (ex Background Agents)

Agent en VM remota: clona, testea, abre PRs, artifacts, desktop remoto.

Lanzables desde: Desktop, [cursor.com/agents](https://cursor.com/agents), iOS, Slack, GitHub `@cursor`, Linear, API.

**Requisito:** Premium+ (o legacy de pago). Free/Plus no incluyen.

**Tip crítico:** configura bien el environment/snapshot; sin entorno es un dev sin máquina.

Docs: [Cloud Agents](https://cursor.com/docs/cloud-agent.md)

### 3.6 Browser + Design Mode

- Navegar, click, type, scroll, screenshot, consola, red.
- Ideal para E2E, a11y, design→code.
- Empieza en aprobación manual; Auto-run solo en entornos de confianza.

Docs: [Browser](https://cursor.com/docs/agent/tools/browser.md)

### 3.7 Terminal + Run Modes

| Modo | Comportamiento |
| --- | --- |
| **Auto-review** (recomendado) | Allowlist inmediata; shell sandboxed; resto al clasificador |
| **Allowlist** | Solo lo permitido |
| **Run Everything** | Todo automático, sin sandbox — máximo riesgo |

Docs: [Run Modes](https://cursor.com/docs/agent/security/run-modes.md)

### 3.8 Checkpoints

Snapshots locales antes de cambios grandes. Restore revierte archivos (no borra el chat).

**Checkpoints ≠ Git.** Checkpoint = undo del Agent; Git = historia permanente.

### 3.9 Otras capacidades de sesión

- Side chats: `/side` o `/btw`
- `/goal` — objetivo de larga duración
- Agent Review: `/agent-review` o post-commit ([docs](https://cursor.com/docs/agent/agent-review.md))
- Canvas: artefactos interactivos junto al chat ([docs](https://cursor.com/docs/agent/tools/canvas.md))

---

## 4. Colaboración e integraciones

### 4.1 Bugbot

Review automático de PRs (bugs, seguridad, calidad).

- Trigger: push, o `cursor review` / `bugbot run`
- Rules: `.cursor/BUGBOT.md`
- Local pre-push: `/review-bugbot`

### 4.2 Bugbot Autofix

Cloud Agent que corrige hallazgos (preferir **rama nueva** para evitar loops).

Docs: [Bugbot](https://cursor.com/docs/bugbot.md)

### 4.3 Slack / Linear / GitHub

| Integración | Uso |
| --- | --- |
| GitHub | Cloud Agents, Bugbot, `@cursor` en PRs/issues |
| Slack | `@Cursor` lanza Cloud Agents |
| Linear | Asignar a Cursor / `@Cursor` |
| Otros | GitLab, Bitbucket, Azure DevOps, Teams, Notion, JetBrains, Xcode |

### 4.4 Automations

Cloud Agents por horario o evento (PR, Slack, webhook, Linear, Sentry, PagerDuty…). Incluye agentes gestionados (Bugbot, Security, PR Routing).

Docs: [Automations](https://cursor.com/docs/cloud-agent/automations.md)

---

## 5. Modelos, Max Mode y límites

### Selección

- Picker en chat o `Cmd/Ctrl+/`
- Incluidos (pool Cursor): Grok 4.x, Composer 2.5
- Terceros (Premium+): Claude, GPT, Gemini, etc.
- Variantes Thinking / Fast (Fast suele costar más)

### Max Mode

- Solo planes **legacy request-based**
- Extiende contexto; cobra API + ~20%
- En X Subscription: no hay Max Mode clásico; eliges modelo/contexto

### Estrategia anti-desperdicio

1. Rutinario → Composer / Grok  
2. Difícil → Claude Opus / GPT Sol / thinking  
3. Plan Mode primero en features grandes  
4. Subagents Explore en modelos rápidos  
5. Monitoriza uso en el editor + dashboard; Auto Top-up con tope  

Docs: [Models & Pricing](https://cursor.com/docs/models-and-pricing.md) · [Usage limits](https://cursor.com/help/models-and-usage/usage-limits.md)

---

## 6. Atajos esenciales

| Acción | Mac | Win/Linux |
| --- | --- | --- |
| Panel Agent | `Cmd+I` / `L` / `K` | `Ctrl+I` / `L` / `K` |
| Menú de modos | `Cmd+.` | `Ctrl+.` |
| Rotar modos | `Shift+Tab` | `Shift+Tab` |
| Ciclar modelos | `Cmd+/` | `Ctrl+/` |
| Design Mode | `Cmd+Shift+D` | equivalente |
| Aceptar Tab | `Tab` | `Tab` |

Docs: [Keyboard shortcuts](https://cursor.com/help/customization/keyboard-shortcuts.md)

---

## 7. Setup avanzado recomendado (checklist)

### Nivel 1 — base (1 hora)

- [ ] User Rules con tu estilo (idioma, commits, no tocar secrets)
- [ ] `AGENTS.md` o 2–3 project rules mínimas
- [ ] `.cursorignore` para `.env`, builds, dumps
- [ ] Privacy Mode según sensibilidad del código
- [ ] Run Mode = **Auto-review** (no Run Everything)

### Nivel 2 — potencia (medio día)

- [ ] MCP de tus tools diarias (Linear/Jira, Notion, DB, Figma…)
- [ ] 1–2 Skills propias (deploy, review, testing del stack)
- [ ] Hook `afterFileEdit` → formatter
- [ ] Hook `beforeShellExecution` → denegar comandos peligrosos
- [ ] Bugbot en repos activos + `/review-bugbot` pre-push

### Nivel 3 — suscripción Premium+ al máximo

- [ ] Cloud Agents con environment/snapshot listo
- [ ] Automations: PR checks, triage Slack, nightly
- [ ] Autopilot en PRs críticos
- [ ] Team marketplace (plugins/skills/MCP compartidos)
- [ ] CLI + SDK si automatizas fuera del IDE
- [ ] Origin (hosting Cursor) si aplica a tu flujo

Docs de personalización: [Customize](https://cursor.com/docs/customize-cursor.md) · [Plugins](https://cursor.com/docs/plugins.md)

---

## 8. Mapa rápido “qué usar cuándo”

| Objetivo | Herramienta |
| --- | --- |
| Completar mientras escribes | Tab |
| Entender sin editar | Ask |
| Feature compleja | Plan → Agent |
| Bug oscuro | Debug |
| UI visual | Design Mode + Browser |
| Trabajo largo sin laptop | Cloud Agent |
| Review de PR | Bugbot (± Autofix) |
| Conectar Linear/Figma/DB | MCP |
| Estándares del repo | Rules / AGENTS.md |
| Playbook repetible | Skill / Custom Mode |
| Policy automática | Hooks |
| Dashboard / análisis | Canvas |
| Mantener PR vivo | `/autopilot` |
| Partir cambio enorme | `/split-to-prs` |

---

## 9. 15 tips para exprimir el plan de pago

1. Elige el tier correcto: **Premium** si quieres Cloud/Bugbot; Super/Ultra si corres varios agents a la vez.
2. Gasta primero el pool semanal en Grok/Composer.
3. **Plan Mode** en features grandes → menos reintentos caros.
4. **Ask** antes de Agent cuando solo exploras.
5. Rules + Skills + Hooks = menos prompts repetidos.
6. Cloud Agents en paralelo (Slack/Linear/web) mientras usas el IDE.
7. Bugbot + Autofix en repos activos; review local pre-push.
8. Auto-review, no Run Everything, con secretos.
9. MCP de equipo una vez; todos reutilizan.
10. Monitoriza uso; tope en Auto Top-up.
11. Legacy: Max Mode solo si realmente necesitas contexto enorme.
12. Subagents Explore para búsquedas masivas sin hinchar el chat.
13. Checkpoints + Git juntos.
14. Privacy Mode on en código sensible.
15. Marketplace de equipo (Teams+) para estandarizar.

---

## 10. Fuentes oficiales

- [Documentación](https://cursor.com/docs.md)
- [Índice completo (llms.txt)](https://cursor.com/llms.txt)
- [Models & Pricing](https://cursor.com/docs/models-and-pricing.md)
- [Agent](https://cursor.com/docs/agent/overview.md)
- [Rules](https://cursor.com/docs/rules.md) · [Skills](https://cursor.com/docs/skills.md) · [Hooks](https://cursor.com/docs/hooks.md) · [MCP](https://cursor.com/docs/mcp.md) · [Subagents](https://cursor.com/docs/subagents.md)
- [Cloud Agents](https://cursor.com/docs/cloud-agent.md) · [Bugbot](https://cursor.com/docs/bugbot.md) · [Automations](https://cursor.com/docs/cloud-agent/automations.md)
- Versión ES: muchas páginas con prefijo `/es/` (ej. `https://cursor.com/es/docs/bugbot`)

---

## 11. Stack que ya tienes conectado (aprovecha ahora)

En esta sesión aparecen integraciones/plugins listos o disponibles:

| Área | Qué puedes pedirle al Agent |
| --- | --- |
| Notion / Atlassian | Docs, tickets, sprints, Confluence |
| Gmail / Calendar | Correo y agenda |
| Postman | APIs, mocks, monitors, contratos |
| Descript | Video / edición |
| Adapter | Memoria de largo plazo entre sesiones |
| Browser IDE | Probar UI sin salir de Cursor |
| Origin | Repos hospedados en Cursor |

**Siguiente paso práctico:** dime tu plan (Plus / Premium / Super / Ultra / Teams) y tu stack (Expo, Supabase, etc.) y te armo un setup concreto: rules + skills + MCP + hooks para este repo `ejercicio`.
