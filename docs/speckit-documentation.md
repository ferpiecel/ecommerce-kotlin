# GUÍA COMPLETA DE COMANDOS SPECKIT

**Versión**: 1.0
**Fecha**: 2025-12-20
**Proyecto**: ShopNow E-Commerce Backend
**Audiencia**: Desarrolladores nuevos y equipos técnicos

---

## Tabla de Contenidos

1. [Introducción](#introducción)
2. [Los 9 Comandos Principales](#los-9-comandos-principales)
3. [Flujo Completo Recomendado](#flujo-completo-recomendado)
4. [Tabla Rápida de Referencia](#tabla-rápida-de-referencia)
5. [Diferencias Entre Comandos](#diferencias-clave-entre-comandos)
6. [Casos de Uso Reales](#casos-de-uso-reales)
7. [Errores Comunes a Evitar](#errores-comunes-a-evitar)
8. [Guía para Desarrolladores Nuevos](#para-desarrolladores-nuevos)

---

## Introducción

**Speckit** es un conjunto de herramientas integradas en Claude Code que facilita el ciclo completo de desarrollo de software, desde la especificación de requisitos hasta la implementación de código. Sigue un flujo estructurado que garantiza:

- ✅ Especificaciones claras y sin ambigüedades
- ✅ Planificación técnica alineada con principios arquitectónicos
- ✅ Desglose ejecutable de tareas con dependencias claras
- ✅ Validación de consistencia antes de implementar
- ✅ Implementación guiada por tests (TDD)

Este documento es una referencia rápida para entender **qué hace cada comando, cuándo usarlo, y cómo se integra en el workflow completo**.

---

## Los 9 Comandos Principales

Organizados por su flujo natural de uso en el ciclo de desarrollo.

---

### FASE 1: CONFIGURACIÓN DEL PROYECTO

#### 1. `/speckit.constitution`

**Propósito**: Crear o actualizar la constitución del proyecto que define los principios y reglas fundamentales que guiarán todas las decisiones arquitectónicas y de diseño.

**Cuándo usarlo**: Una sola vez al inicio del proyecto, o cuando necesites actualizar los principios fundamentales.

**Input requerido**:
- `.specify/memory/constitution.md` (plantilla existente)
- Descripción textual de los principios del proyecto

**Output generado**:
- `.specify/memory/constitution.md` actualizado
- Reporte de impacto de cambios en plantillas dependientes

**Ejemplo de uso**:
```bash
/speckit.constitution

# Proporciona los principios del proyecto:
- Hexagonal Architecture (DDD)
- Reactive end-to-end (non-blocking I/O)
- Schema-per-context isolation
- Event-driven communication
```

**Duración estimada**: 15-30 minutos

**Frecuencia**: Una sola vez (o cuando cambien principios arquitectónicos)

---

### FASE 2: ESPECIFICACIÓN DE CARACTERÍSTICAS

#### 2. `/speckit.specify`

**Propósito**: Crear la especificación funcional de una nueva característica desde una descripción en lenguaje natural. Genera un archivo `spec.md` completo y testeable.

**Cuándo usarlo**: Al inicio de cada nueva característica, como primer paso del workflow.

**Input requerido**:
- Descripción de la característica en lenguaje natural (qué se necesita, no cómo implementarlo)

**Output generado**:
- `specs/{numero}-{nombre}/spec.md` - Especificación completa de la característica
- `specs/{numero}-{nombre}/checklists/requirements.md` - Checklist de validación de calidad
- Nueva rama git: `{numero}-{nombre}`

**Ejemplo de uso**:
```bash
/speckit.specify

Agregar soporte para búsqueda de productos con filtros por categoría,
precio y disponibilidad. Los usuarios deben poder guardar búsquedas favoritas
y recibir notificaciones cuando productos matching se actualicen.
```

**Salida esperada**:
- ✅ `specs/001-search-filters/spec.md`
- ✅ `specs/001-search-filters/checklists/requirements.md`
- ✅ Rama creada: `001-search-filters`

**Duración estimada**: 20-40 minutos

**Contenido de spec.md**:
- User Stories con prioridades (P1, P2, P3)
- Functional Requirements (FR-001, FR-002, ...)
- Success Criteria (métricas medibles)
- Edge Cases
- Assumptions
- Out of Scope

---

#### 3. `/speckit.clarify`

**Propósito**: Identificar y resolver ambigüedades en la especificación actual mediante preguntas dirigidas. Actualiza el `spec.md` con las clarificaciones.

**Cuándo usarlo**: Después de `/speckit.specify` para completar detalles faltantes, antes de pasar a la planificación técnica.

**Input requerido**:
- `spec.md` existente con potenciales ambigüedades

**Output generado**:
- `spec.md` actualizado con una nueva sección `## Clarifications` que documenta Q&A
- Cambios en secciones del spec (Functional Requirements, User Stories, Edge Cases, etc.)

**Ejemplo de uso**:
```bash
/speckit.clarify

Tengo dudas sobre los criterios de búsqueda y las políticas de notificación.
```

**Interacción típica**:
```
Question 1: Scope of Notifications

Recommended: Option B - Notify on price drops ≥10%

| Option | Description |
|--------|-------------|
| A | Real-time on any change |
| B | Notify on price drops ≥10% or stock restoration |
| C | Weekly digest only |

Reply with A, B, C, or provide your own answer.
```

**Salida esperada**:
- ✅ `specs/001-search-filters/spec.md` con sección `## Clarifications`
- Respuestas documentadas en secciones relevantes del spec

**Duración estimada**: 10-20 minutos

**Número de preguntas**: Máximo 5 preguntas altamente dirigidas

---

### FASE 3: PLANIFICACIÓN TÉCNICA

#### 4. `/speckit.plan`

**Propósito**: Crear el plan técnico de implementación que incluye arquitectura, tecnología, estructura de datos y contratos API.

**Cuándo usarlo**: Después de que el `spec.md` esté completo y clarificado. Genera la hoja de ruta técnica.

**Input requerido**:
- `spec.md` finalizado (ejecutar `/speckit.specify` y `/speckit.clarify` antes)

**Output generado**:
- `specs/{numero}-{nombre}/plan.md` - Plan técnico completo
- `specs/{numero}-{nombre}/research.md` - Investigación de decisiones técnicas
- `specs/{numero}-{nombre}/data-model.md` - Modelo de datos / entidades
- `specs/{numero}-{nombre}/contracts/` - OpenAPI/GraphQL contracts
- `specs/{numero}-{nombre}/quickstart.md` - Guía rápida de inicio

**Ejemplo de uso**:
```bash
/speckit.plan

Necesito un plan técnico para la búsqueda usando Kotlin/Spring Boot,
con base de datos PostgreSQL y caché Redis.
```

**Fases internas del plan**:
1. **Phase 0: Research** - Resuelve unknowns, mejores prácticas, decisiones técnicas
2. **Phase 1: Design** - Data model, API contracts, arquitectura detallada
3. **Phase 2: Agent Setup** - Actualiza contexto del agente (CLAUDE.md)

**Salida esperada**:
- ✅ `specs/001-search-filters/plan.md` con:
  - Contexto técnico (stack, dependencias, restricciones)
  - Constitution Check (validación de principios)
  - Estructura del proyecto
  - Tracking de complejidad
- ✅ `specs/001-search-filters/research.md` con decisiones arquitecturales
- ✅ `specs/001-search-filters/data-model.md` con entidades, aggregates, value objects
- ✅ `specs/001-search-filters/contracts/search-api.yaml` (OpenAPI)

**Duración estimada**: 30-60 minutos

**Validaciones**:
- Verifica que todos los principios de constitution.md se cumplan
- Detecta violaciones arquitectónicas
- Marca decisiones técnicas con rationale

---

### FASE 4: DESGLOSE EN TAREAS

#### 5. `/speckit.tasks`

**Propósito**: Convertir el plan técnico en un conjunto de tareas ejecutables, independientes y ordenadas por dependencia. Cada tarea es específica y puede ser completada por una IA o desarrollador.

**Cuándo usarlo**: Después de que el `plan.md` esté completo. Genera la lista ejecutable de trabajo.

**Input requerido**:
- `plan.md` completo
- `spec.md` con prioridades de user stories
- `data-model.md` (opcional pero recomendado)
- `contracts/` (opcional)

**Output generado**:
- `specs/{numero}-{nombre}/tasks.md` - Lista completa de tareas ordenadas

**Formato de tareas**:
```markdown
- [ ] [T001] [P] [US1] Description with file path
        ├─ Checkbox: ✅ Siempre presente
        ├─ Task ID: T001, T002, etc. (orden de ejecución)
        ├─ [P]: Opcional - indica paralelizable
        ├─ [US1]: Para tareas de user stories (no en Setup)
        └─ Descripción clara con ruta de archivo
```

**Ejemplo de uso**:
```bash
/speckit.tasks

Necesito desglosar el plan en tareas ejecutables con TDD (test-driven).
```

**Estructura de tasks.md**:
```markdown
# Phase 1: Setup
- [ ] T001 Create project structure
- [ ] T002 [P] Configure linting

# Phase 2: Foundational (BLOCKS all user stories)
- [ ] T003 Setup database connection
- [ ] T004 [P] Setup Redis cache

# Phase 3: User Story 1 - Search Functionality (P1)
- [ ] T005 [US1] [P] Create SearchFilter entity in src/models/SearchFilter.kt
- [ ] T006 [US1] Create SearchRepository in src/repositories/SearchRepository.kt
- [ ] T007 [US1] Create SearchService in src/services/SearchService.kt
- [ ] T008 [US1] [P] Create SearchController in src/controllers/SearchController.kt

# Phase 4: User Story 2 - Save Searches (P2)
- [ ] T009 [US2] Create SavedSearch entity
...

# Phase N: Polish & Cross-Cutting Concerns
- [ ] TXXX [P] Documentation updates
- [ ] TXXX Performance optimization
```

**Salida esperada**:
- ✅ `tasks.md` con estructura por fases
- ✅ Dependencias claramente marcadas
- ✅ Oportunidades de paralelización identificadas ([P])
- ✅ Tasks organizadas por User Story ([US1], [US2], ...)
- ✅ Sección de "Parallel Opportunities" con ejemplos

**Duración estimada**: 20-40 minutos

**Organización por User Story**:
- Cada user story es independiente y completamente testeable
- MVP = Solo User Stories con prioridad P1
- Incremental delivery = Agregar P2, luego P3

---

### FASE 5: VALIDACIÓN (PRE-IMPLEMENTACIÓN)

#### 6. `/speckit.checklist`

**Propósito**: Crear listas de verificación (checklists) que validan la **CALIDAD DE LOS REQUISITOS** (no la implementación). Sirven como "unit tests para los requisitos".

**Cuándo usarlo**: En cualquier momento para validar que los requisitos estén bien escritos, completos y sin ambigüedades. Típicamente antes de `/speckit.implement`.

**Input requerido**:
- `spec.md` existente
- Tipo de checklist deseado (ux, api, security, performance, etc.)

**Output generado**:
- `specs/{numero}-{nombre}/checklists/{tipo}.md` - Nueva lista de verificación
- Múltiples checklists permitidas (una por tipo)

**Ejemplo de uso**:
```bash
/speckit.checklist

Crea un checklist de calidad de API requirements para validar que
el contrato OpenAPI esté completo.
```

**Interacción con clarificaciones**:
```
Q1: Scope & Focus

Should this include API contract validation, error handling coverage,
or all non-functional API requirements?

| Option | Coverage | When to use |
|--------|----------|-------------|
| A | API contract only | Pre-contract review |
| B | Error handling + rates | Integration focus |
| C | All (contracts + errors + rates + security) | Comprehensive gate |
```

**Ejemplo de checklist generado** (API quality):
```markdown
# API Requirements Quality Checklist

## Completeness
- [ ] CHK001 Are all HTTP methods (GET, POST, PUT, DELETE, PATCH) documented?
- [ ] CHK002 Are error response formats specified for all failure scenarios?
- [ ] CHK003 Are all query parameters documented with types and constraints?

## Clarity
- [ ] CHK004 Are rate limiting requirements quantified with specific thresholds?
- [ ] CHK005 Are timeout requirements specified in milliseconds?
- [ ] CHK006 Are all status codes (2xx, 4xx, 5xx) mapped to scenarios?

## Consistency
- [ ] CHK007 Are authentication requirements consistent across all endpoints?
- [ ] CHK008 Are naming conventions consistent (camelCase vs snake_case)?
- [ ] CHK009 Are versioning strategies applied uniformly?

## Coverage
- [ ] CHK010 Are retry/timeout requirements defined for external dependencies?
- [ ] CHK011 Are pagination strategies specified for all list endpoints?
- [ ] CHK012 Are CORS requirements documented?

## Gaps
- [ ] CHK013 Is versioning strategy documented in requirements?
- [ ] CHK014 Are deprecation policies defined?
- [ ] CHK015 Are monitoring/observability requirements included?
```

**Salida esperada**:
- ✅ `specs/001-search-filters/checklists/api.md` con items de validación
- ✅ `specs/001-search-filters/checklists/ux.md` (si es necesario)
- ✅ `specs/001-search-filters/checklists/security.md` (si es necesario)

**Duración estimada**: 10-20 minutos

**Tipos de checklist comunes**:
- `api` - Calidad de contratos API
- `ux` - Completitud de experiencia de usuario
- `security` - Requisitos de seguridad
- `performance` - Métricas de rendimiento
- `data` - Integridad y validación de datos

**⚠️ IMPORTANTE**: Los checklists validan **requisitos**, NO código:
- ❌ "Verifica que el botón haga click" (esto es testing de código)
- ✅ "¿Están los estados de hover del botón especificados?" (esto es validación de requisitos)

---

#### 7. `/speckit.analyze`

**Propósito**: Realizar un análisis **NO DESTRUCTIVO** de consistencia y calidad entre `spec.md`, `plan.md` y `tasks.md`. Detecta duplicaciones, ambigüedades, gaps de cobertura y violaciones de la constitución.

**Cuándo usarlo**: Después de `/speckit.tasks`, antes de `/speckit.implement`. Para validar que todo esté alineado.

**Input requerido**:
- `spec.md` finalizado
- `plan.md` completo
- `tasks.md` generado

**Output generado**:
- Reporte de análisis (en consola, **NO modifica archivos**)
- Tabla de inconsistencias con severidad
- Tabla de cobertura de requisitos vs tareas
- Métricas de calidad

**Ejemplo de uso**:
```bash
/speckit.analyze

Ejecuta un análisis de consistencia antes de implementar.
```

**Análisis realizados**:
- ✅ **Duplicaciones** de requisitos o tareas
- ✅ **Ambigüedades** (vague terms sin métricas cuantificables)
- ✅ **Underspecification** (requisitos sin tareas correspondientes)
- ✅ **Violaciones de constitución** (principios arquitectónicos no respetados)
- ✅ **Gaps de cobertura** (user stories sin implementación)
- ✅ **Inconsistencias terminológicas** (mismo concepto con nombres diferentes)

**Salida esperada** (ejemplo):
```markdown
## Specification Analysis Report

### Critical Issues (BLOCKER - must fix before implementation)
| ID | Category | Severity | Location | Summary | Recommendation |
|----|----------|----------|----------|---------|----------------|
| D3 | Constitution | CRITICAL | plan.md:L20 | No event store design (violates DDD principle) | Add event sourcing pattern |

### High Priority Issues (should fix)
| ID | Category | Severity | Location | Summary | Recommendation |
|----|----------|----------|----------|---------|----------------|
| A1 | Duplication | HIGH | spec.md:L45,L78 | "Fast search" defined twice with different metrics | Merge definitions, use single metric |
| U2 | Underspec | HIGH | spec.md:FR-008 | No tasks implement FR-008 (notification system) | Add tasks T050-T055 |

### Medium Priority Issues (recommended fix)
| ID | Category | Severity | Location | Summary | Recommendation |
|----|----------|----------|----------|---------|----------------|
| C2 | Clarity | MEDIUM | spec.md:L55 | "Optimal performance" not quantified | Add specific metric: "<500ms p95" |
| I4 | Inconsistency | MEDIUM | spec.md vs plan.md | spec uses "Product", plan uses "Item" | Standardize to "Product" |

**Coverage Summary:**
- Total Requirements: 12
- Total Tasks: 15
- Coverage: 92% (11/12 requirements have tasks)
- Missing Coverage: FR-008 (notification system)

**Quality Metrics:**
- Ambiguous terms: 3
- Duplicate definitions: 1
- Constitution violations: 1 CRITICAL
- Underspecified requirements: 1

**Recommendation**: Fix CRITICAL issues before proceeding to /speckit.implement
```

**Duración estimada**: 10-15 minutos

**⚠️ CRÍTICO**: Este comando **NO modifica archivos**. Solo reporta problemas para que los corrijas manualmente.

**Severidades**:
- **CRITICAL**: Bloqueadores que DEBEN resolverse antes de implementar (ej: violaciones de constitución)
- **HIGH**: Problemas importantes que pueden causar retrabajo significativo
- **MEDIUM**: Mejoras recomendadas para calidad
- **LOW**: Sugerencias opcionales

---

### FASE 6: IMPLEMENTACIÓN

#### 8. `/speckit.implement`

**Propósito**: Ejecutar el plan de implementación completando todas las tareas definidas en `tasks.md` de manera ordenada y progresiva.

**Cuándo usarlo**: Cuando `tasks.md` esté listo, todos los checklists pasen, y el análisis no muestre issues críticos.

**Input requerido**:
- `tasks.md` completo
- `plan.md` con stack técnico
- `spec.md` con requisitos funcionales
- `data-model.md` con entidades
- `contracts/` con API contracts
- Checklists completados (opcional pero recomendado)

**Output generado**:
- Código implementado en los paths especificados en las tareas
- Archivos de configuración
- Tests (si fueron parte de las tareas)
- Progreso marcado en `tasks.md` (checkboxes cambian de `[ ]` a `[X]`)
- Commits sugeridos por fase

**Ejemplo de uso**:
```bash
/speckit.implement

Comienza la implementación de todas las tareas. Usa TDD y respeta
el orden de dependencias.
```

**Flujo de ejecución**:

1. **Verificación inicial**:
   - Verifica estado de checklists (si existen)
   - Si hay checklists incompletos, pregunta si continuar
   - Valida que `tasks.md`, `plan.md`, `spec.md` existan

2. **Carga de contexto**:
   - Lee `plan.md` (stack técnico, arquitectura)
   - Lee `spec.md` (requisitos funcionales)
   - Lee `data-model.md` (entidades, aggregates)
   - Lee `contracts/` (API contracts)

3. **Ejecución por fases**:
   - **Phase 1: Setup** - Estructura de proyecto, dependencias
   - **Phase 2: Foundational** - Código base compartido (BLOQUEA user stories)
   - **Phase 3+: User Stories** - Funcionalidad por story (P1 → P2 → P3)
   - **Final: Polish** - Tests, documentación, optimizaciones

4. **Respeta paralelización**:
   - Tareas marcadas `[P]` pueden ejecutarse en paralelo (diferentes archivos)
   - Tareas secuenciales ejecutan en orden de dependencia

5. **Marca progreso**:
   - Cambia `- [ ] T001` a `- [X] T001` conforme se completan
   - Reporta errores si algunas tareas fallan

6. **TDD Approach** (si tests están en tasks.md):
   - Escribe tests PRIMERO (deben fallar)
   - Implementa código para hacer pasar los tests
   - Refactoriza si es necesario

**Salida esperada**:
- ✅ Código generado en `src/` (estructura según plan.md)
- ✅ Tests implementados en `src/test/`
- ✅ Migraciones de base de datos en `src/main/resources/db/migration/`
- ✅ `tasks.md` con tareas marcadas `[X]`
- ✅ Commits sugeridos con mensajes descriptivos

**Duración estimada**: Variable (depende del número de tareas)
- MVP típico: 2-4 horas para ~50-100 tareas
- Feature completa: 4-8 horas para ~150-200 tareas

**Checkpoints automáticos**:
- Después de cada fase, pausa y muestra resumen de progreso
- Permite validar incrementalmente antes de continuar
- Cada user story es independiente y completamente testeable

**Ejemplo de progreso**:
```markdown
# Phase 1: Setup ✅ COMPLETE (3/3 tasks)
- [X] T001 Create project structure
- [X] T002 [P] Configure linting
- [X] T003 [P] Setup Testcontainers

# Phase 2: Foundational ⚙️ IN PROGRESS (2/5 tasks)
- [X] T004 Setup database connection
- [X] T005 [P] Setup Redis cache
- [ ] T006 Create base models
- [ ] T007 Create error handling infrastructure
- [ ] T008 Configure logging

# Phase 3: User Story 1 ⏳ PENDING
...
```

---

### FASE 7: GITHUB (OPCIONAL)

#### 9. `/speckit.taskstoissues`

**Propósito**: Convertir las tareas de `tasks.md` en GitHub Issues para facilitar el seguimiento colaborativo del trabajo.

**Cuándo usarlo**: Cuando quieras usar GitHub para gestionar el progreso de las tareas (opcional pero recomendado para equipos).

**Input requerido**:
- `tasks.md` completo
- Repositorio GitHub configurado como `remote origin`

**Output generado**:
- Issues en GitHub representando cada tarea
- Labels automáticos basados en `[P]` (parallelizable), `[US1]` (user story)
- Dependencies entre issues (si tasks.md define dependencias)
- Links que permiten sincronizar progreso

**Ejemplo de uso**:
```bash
/speckit.taskstoissues

Crea GitHub Issues para todas las tareas de implementación.
```

**Validaciones**:
- ✅ Verifica que el remote sea una URL de GitHub válida
- ✅ **NUNCA** crea issues en repos que no coincidan con el remote
- ✅ Mantiene sincronización entre tasks.md y GitHub

**Mapping de tareas a issues**:
```markdown
# tasks.md
- [ ] T001 Create project structure
- [ ] T002 [P] [US1] Create SearchFilter entity in src/models/SearchFilter.kt
- [ ] T003 [US1] Create SearchRepository (depends on T002)

# GitHub Issues creados:
#1 - [T001] Create project structure
     Labels: setup

#2 - [T002] [US1] Create SearchFilter entity
     Labels: parallelizable, user-story-1
     File: src/models/SearchFilter.kt

#3 - [T003] [US1] Create SearchRepository
     Labels: user-story-1
     Depends on: #2
     File: src/repositories/SearchRepository.kt
```

**Salida esperada**:
- ✅ GitHub Issues creados (uno por tarea)
- ✅ Links entre issues para mostrar dependencias
- ✅ Labels basadas en `[Story]`, `[P]` (parallelizable)
- ✅ Descripción de issue incluye file path y context del task

**Duración estimada**: 5-10 minutos

**Sincronización**:
- Actualizar `tasks.md` localmente marca `[X]` pero NO cierra GitHub Issue
- Cerrar GitHub Issue NO actualiza `tasks.md` automáticamente
- Recomendación: Usa `tasks.md` como fuente de verdad

---

## Flujo Completo Recomendado

```
┌─────────────────────────────────────────────────────────────┐
│ 1. /speckit.constitution                                    │
│    └─ Usa una sola vez al inicio del proyecto               │
│       Output: .specify/memory/constitution.md               │
└──────────────┬──────────────────────────────────────────────┘
               │
┌──────────────▼──────────────────────────────────────────────┐
│ 2. /speckit.specify "descripción de característica"        │
│    └─ Crea spec.md + rama git                              │
│       Output: specs/{numero}-{nombre}/spec.md               │
└──────────────┬──────────────────────────────────────────────┘
               │
       ┌───────┴───────────────────────────────────────────┐
       │                                                   │
       │ ¿Hay ambigüedades?        │ ¿Está claro?       │
       │                           │                    │
┌──────▼──────────────────┐  ┌────▼──────────────────┐ │
│ 3. /speckit.clarify      │  │ 4. /speckit.plan     │ │
│    └─ Resuelve preguntas │  │    └─ Plan técnico   │ │
│       (Q&A interactivo)  │  │                      │ │
└──────┬──────────────────┘  └─┬──────────────────────┘ │
       │                       │                        │
       └───────────┬───────────┘                        │
                   │ <─────────────────────────────────┘
                   │
┌──────────────────▼──────────────────────────────────────────┐
│ 5. /speckit.tasks                                           │
│    └─ Desglose en tareas ejecutables                       │
│       Output: specs/{numero}-{nombre}/tasks.md              │
└──────────────┬──────────────────────────────────────────────┘
               │
       ┌───────┴──────────────────────────────────────────┐
       │                                                  │
┌──────▼────────────────┐  ┌─────────────────────────────▼─┐
│ 6. /speckit.checklist │  │ 7. /speckit.analyze           │
│    (opcional)         │  │    (validación pre-impl)      │
│    └─ Valida calidad  │  │    └─ Detecta inconsistencias│
│       de requisitos   │  │       CRÍTICO antes de impl   │
└──────┬────────────────┘  └─────────────────┬──────────────┘
       │                                     │
       └────────────┬──────────────────┬─────┘
                    │                  │
            ✅ Ready?        ✅ No issues CRITICAL?
                    │                  │
        ┌───────────▼──────────────────▼───────────┐
        │                                          │
┌───────▼──────────────────┐  ┌──────────────────▼──┐
│ 8. /speckit.implement    │  │ Refinar spec/plan   │
│    └─ Ejecuta tareas     │  │ └─ Volver a paso 3/4│
│       Genera código      │  │                     │
└───────┬──────────────────┘  └────────────────────┘
        │
        │ (Opcional: Sincronizar con GitHub)
        │
┌───────▼──────────────────┐
│ 9. /speckit.taskstoissues│
│    └─ Crear GitHub Issues│
│       Para gestión       │
│       colaborativa       │
└──────────────────────────┘
```

---

## Tabla Rápida de Referencia

| Comando | Modifica Archivos | Requiere Input Humano | Duración | Fase | Frecuencia |
|---------|-------------------|----------------------|----------|------|------------|
| `constitution` | ✅ | ✅ | 15-30 min | Setup | 1x proyecto |
| `specify` | ✅ | ✅ | 20-40 min | Spec | 1x feature |
| `clarify` | ✅ | ✅ (Q&A) | 10-20 min | Spec | Si hay ambigüedades |
| `plan` | ✅ | ❌ | 30-60 min | Plan | 1x feature |
| `tasks` | ✅ | ❌ | 20-40 min | Tasks | 1x feature |
| `checklist` | ✅ | ✅ (tipo) | 10-20 min | Validation | Opcional |
| `analyze` | ❌ | ❌ | 10-15 min | Validation | **Recomendado** |
| `implement` | ✅ | ⚠️ (opcional) | Variable | Implementation | 1x feature |
| `taskstoissues` | ❌ | ❌ | 5-10 min | GitHub | Opcional |

**Leyenda**:
- ✅ = Sí
- ❌ = No
- ⚠️ = Parcial / Depende

---

## Diferencias Clave Entre Comandos

### `/speckit.checklist` vs `/speckit.analyze`

Estos dos comandos pueden parecer similares pero tienen propósitos muy diferentes:

| Aspecto | `/speckit.checklist` | `/speckit.analyze` |
|---------|---------------------|-------------------|
| **Qué valida** | CALIDAD de requisitos | CONSISTENCIA entre artefactos |
| **Pregunta clave** | ¿Los requisitos son precisos, completos, sin ambigüedades? | ¿Hay gaps, duplicaciones, contradicciones entre spec/plan/tasks? |
| **Output** | Checklist manual (para revisión humana) | Reporte automático de issues |
| **Modifica archivos** | ✅ Sí (crea checklist.md) | ❌ No (solo reporte) |
| **Cuándo** | Opcional, validación de calidad | **Recomendado** antes de implementar |
| **Ejemplo check** | "¿Están los error codes HTTP definidos para todos los endpoints?" | "FR-012 no tiene tareas asignadas en tasks.md" |
| **Interacción** | Puede hacer preguntas para definir scope | Totalmente automático |
| **Target audience** | Revisores humanos (QA, PMs) | Desarrolladores e IAs |

**Cuándo usar cada uno**:
- **Usa `/speckit.checklist`** cuando quieras crear una lista de verificación manual para revisar la calidad de tus requisitos con tu equipo
- **Usa `/speckit.analyze`** SIEMPRE antes de implementar, para detectar automáticamente inconsistencias que causarían retrabajo

---

### `/speckit.clarify` vs `/speckit.analyze`

| Aspecto | `/speckit.clarify` | `/speckit.analyze` |
|---------|-------------------|-------------------|
| **Cuándo en workflow** | Después de `/speckit.specify` | Después de `/speckit.tasks` |
| **Propósito** | Completar detalles faltantes en spec | Detectar inconsistencias entre spec/plan/tasks |
| **Modifica archivos** | ✅ Sí (actualiza spec.md) | ❌ No (solo reporte) |
| **Interacción** | Hace preguntas al usuario | Análisis automático |
| **Ejemplo** | "¿Cuál es el threshold de stock bajo?" → Agrega a spec | "spec.md dice 'fast', plan.md no define métrica" |
| **Salida** | spec.md con sección Clarifications | Tabla de issues con severidad |

**Cuándo usar cada uno**:
- **Usa `/speckit.clarify`** cuando tu spec tenga preguntas sin responder o ambigüedades que necesitas resolver antes de planificar
- **Usa `/speckit.analyze`** cuando ya tengas spec + plan + tasks completos y quieras verificar que todo esté alineado

---

### `/speckit.specify` vs `/speckit.plan`

| Aspecto | `/speckit.specify` | `/speckit.plan` |
|---------|-------------------|----------------|
| **Nivel** | Requisitos funcionales (QUÉ) | Diseño técnico (CÓMO) |
| **Audiencia** | Product Managers, Stakeholders | Desarrolladores, Arquitectos |
| **Input** | Descripción en lenguaje natural | spec.md finalizado |
| **Output** | spec.md (User Stories, FRs, Success Criteria) | plan.md, data-model.md, contracts/ |
| **Ejemplo** | "Los usuarios deben poder buscar productos" | "Usar PostgreSQL GIN index + tsvector para búsqueda" |
| **Decisiones** | Qué funcionalidad entregar | Qué tecnología usar, cómo estructurar datos |

---

## Casos de Uso Reales

### Caso 1: Feature Nueva Completa (Workflow Completo)

**Escenario**: Necesitas agregar autenticación OAuth2 con Google y GitHub.

```bash
# Paso 1: Especificar feature
/speckit.specify
> "Agregar autenticación OAuth2 con Google y GitHub. Los usuarios
   deben poder registrarse, iniciar sesión y vincular múltiples providers."

# Output:
# ✅ specs/002-oauth-auth/spec.md
# ✅ Rama: 002-oauth-auth

# Paso 2: Resolver ambigüedades (si las hay)
/speckit.clarify
> "Tengo dudas sobre refresh tokens y sesiones concurrentes"

# Output:
# ✅ spec.md actualizado con clarificaciones

# Paso 3: Generar plan técnico
/speckit.plan

# Output:
# ✅ specs/002-oauth-auth/plan.md (stack: Spring Security OAuth2)
# ✅ specs/002-oauth-auth/research.md (JWT vs Session, OAuth flows)
# ✅ specs/002-oauth-auth/data-model.md (User, OAuthProvider, RefreshToken)
# ✅ specs/002-oauth-auth/contracts/auth-api.yaml

# Paso 4: Desglosar en tareas
/speckit.tasks

# Output:
# ✅ specs/002-oauth-auth/tasks.md (150 tareas organizadas por user story)

# Paso 5: Validar consistencia
/speckit.analyze

# Output (ejemplo):
# ⚠️ 2 MEDIUM issues detected:
#    - "token expiration" ambiguous in spec.md
#    - FR-015 (multi-provider linking) has no tasks
# ✅ Fix these before implementing

# Paso 6: Implementar
/speckit.implement

# Output:
# ✅ Código generado en src/main/kotlin/com/shopnow/auth/
# ✅ Tests implementados
# ✅ Migraciones de BD
# ✅ tasks.md marcado como [X]
```

**Duración total estimada**: 2-3 horas (especificación + planificación + implementación)

---

### Caso 2: Solo Validación de Requisitos Existentes

**Escenario**: Tienes un `spec.md` creado manualmente, quieres validar su calidad antes de planificar.

```bash
# Paso 1: Crear checklist de calidad
/speckit.checklist
> "API quality checklist"

# Output:
# ✅ specs/002-oauth-auth/checklists/api.md
# ✅ 15 items de verificación manual

# Paso 2: Revisar checklist manualmente
# [Revisar cada item CHK001-CHK015]
# [Marcar [X] los que pasan, [ ] los que fallan]

# Paso 3: Corregir spec.md basado en checklist

# Paso 4: Verificar consistencia con plan (si ya existe)
/speckit.analyze

# Output:
# ✅ No critical issues
# ⚠️ 1 medium issue: "fast response" not quantified
# ✅ Coverage: 100% (all FRs have tasks)
```

**Duración total estimada**: 30-40 minutos

---

### Caso 3: Iniciar Proyecto Completamente Nuevo

**Escenario**: Nuevo proyecto e-commerce desde cero.

```bash
# Paso 1: Definir principios arquitectónicos
/speckit.constitution
> "Principios:
   - Domain-Driven Design (DDD)
   - Hexagonal Architecture
   - Event-Driven Architecture
   - Reactive end-to-end (Spring WebFlux)
   - Schema-per-bounded-context (PostgreSQL)
   - Zero framework dependencies en domain layer"

# Output:
# ✅ .specify/memory/constitution.md creado

# Paso 2: Primera feature (gestión de usuarios)
/speckit.specify
> "Sistema de usuarios con roles y permisos. Los usuarios deben
   poder registrarse, autenticarse, y tener roles asignados (ADMIN, USER)."

# Output:
# ✅ specs/001-user-management/spec.md

# Paso 3-6: Seguir workflow normal
# ... (clarify → plan → tasks → analyze → implement)
```

**Duración total estimada**: 3-4 horas (constitución + primera feature completa)

---

### Caso 4: Sincronización con GitHub para Equipo

**Escenario**: Tienes tasks.md listo, quieres que tu equipo trabaje colaborativamente usando GitHub Issues.

```bash
# Paso 1: Generar tasks.md (si no existe)
/speckit.tasks

# Paso 2: Convertir a GitHub Issues
/speckit.taskstoissues

# Output:
# ✅ 150 GitHub Issues creados
# ✅ Labels: parallelizable, user-story-1, user-story-2, ...
# ✅ Dependencies entre issues

# Paso 3: Equipo trabaja en GitHub
# - Asigna issues a developers
# - Trackea progreso con GitHub Projects
# - Cierra issues conforme se completan

# Paso 4: Sincronizar local
# [Actualizar tasks.md manualmente basado en GitHub]
```

**Duración total estimada**: 15-20 minutos (conversión + setup de proyecto GitHub)

---

## Errores Comunes a Evitar

### ❌ Error 1: Ejecutar `/speckit.implement` sin `/speckit.analyze`

**Problema**: Puedes implementar código con inconsistencias no detectadas que causarán retrabajo.

**Ejemplo**:
```bash
# ❌ MAL
/speckit.tasks
/speckit.implement  # Sin validar antes!

# Resultado: Implementas FR-012 pero spec.md dice "fast search"
# y plan.md no define métricas. Código no cumple expectativas.
```

**Solución**:
```bash
# ✅ BIEN
/speckit.tasks
/speckit.analyze    # Detecta: "fast search" no cuantificado
# [Corregir spec.md: "search < 500ms p95"]
/speckit.implement
```

---

### ❌ Error 2: Confundir `/speckit.checklist` con tests de código

**Problema**: Los checklists validan **requisitos**, NO código implementado.

**Ejemplo**:
```bash
# ❌ MAL - Checklist item que valida código:
- [ ] CHK001 Verifica que el botón "Login" haga click correctamente

# ✅ BIEN - Checklist item que valida requisitos:
- [ ] CHK001 ¿Están especificados los estados del botón (hover, disabled, loading)?
```

**Regla nemotécnica**:
- Checklist pregunta: "¿Está **especificado** X?"
- Test pregunta: "¿**Funciona** X?"

---

### ❌ Error 3: Saltarse `/speckit.clarify` con specs ambiguos

**Problema**: Pasar directamente a `/speckit.plan` con spec ambiguo genera plan técnico incorrecto.

**Ejemplo**:
```bash
# spec.md dice:
# FR-008: El sistema debe tener "búsqueda rápida"

# ❌ MAL
/speckit.specify
/speckit.plan  # Sin clarificar!

# Resultado: plan.md asume "rápida = 1 segundo" pero cliente
# esperaba "< 200ms". Plan técnico incorrecto.
```

**Solución**:
```bash
# ✅ BIEN
/speckit.specify
/speckit.clarify
> "¿Qué significa 'rápida' en FR-008?"
# → Respuesta: "< 200ms percentil 95"

/speckit.plan
# Ahora plan técnico usa métrica correcta
```

---

### ❌ Error 4: No usar constitution en proyectos complejos

**Problema**: Sin constitución, cada feature puede violar principios arquitectónicos sin detección.

**Ejemplo**:
```bash
# ❌ MAL (sin constitution)
/speckit.specify
/speckit.plan
# Resultado: plan.md usa JDBC bloqueante (viola reactive principle)

# ✅ BIEN (con constitution)
/speckit.constitution
> "Principio III: Reactive-First Development (no blocking I/O)"

/speckit.specify
/speckit.plan
# Resultado: Constitution Check detecta: "JDBC es bloqueante,
# usar R2DBC para cumplir Principio III"
```

---

### ❌ Error 5: Ignorar issues CRITICAL de `/speckit.analyze`

**Problema**: Los issues CRITICAL bloquean implementación correcta.

**Ejemplo**:
```bash
/speckit.analyze

# Output:
# 🚨 CRITICAL: plan.md no incluye event sourcing (violates Constitution DDD)
# ⚠️ MEDIUM: "fast" not quantified

# ❌ MAL - Ignorar CRITICAL
/speckit.implement  # Implementa sin events, viola arquitectura

# ✅ BIEN - Resolver CRITICAL primero
# [Actualizar plan.md: agregar event store design]
/speckit.analyze    # Verificar que CRITICAL está resuelto
/speckit.implement
```

**Regla**: NUNCA implementar si hay issues CRITICAL sin resolver.

---

### ❌ Error 6: Usar `/speckit.tasks` sin `data-model.md`

**Problema**: Tasks puede no mapear correctamente entidades a user stories.

**Ejemplo**:
```bash
# ❌ MAL (plan.md sin data-model.md)
/speckit.plan
# plan.md menciona "Product" pero no define estructura

/speckit.tasks
# tasks.md crea tareas genéricas: "Create Product entity"
# pero sin detalles de agregados, value objects, etc.

# ✅ BIEN
/speckit.plan
# Output incluye data-model.md con:
# - Product (aggregate)
# - SKU (value object)
# - ProductStatus (enum)

/speckit.tasks
# tasks.md ahora crea tareas específicas:
# - T005 [P] Create SKU value object
# - T006 [P] Create ProductStatus enum
# - T007 Create Product aggregate with factory method
```

---

## Para Desarrolladores Nuevos

### ¿Por dónde empiezo?

Si eres nuevo en el proyecto y necesitas trabajar en una feature:

1. **Lee la constitución del proyecto**:
   ```bash
   cat .specify/memory/constitution.md
   ```
   Esto te dice los principios arquitectónicos que DEBES seguir.

2. **Revisa el `spec.md` de tu feature asignada**:
   ```bash
   cat specs/001-catalog-reimpl/spec.md
   ```
   Entenderás QUÉ se necesita implementar (requisitos funcionales).

3. **Estudia el `plan.md` para entender arquitectura**:
   ```bash
   cat specs/001-catalog-reimpl/plan.md
   ```
   Verás CÓMO implementar (stack técnico, estructura, decisiones).

4. **Consulta `tasks.md` para ver el trabajo pendiente**:
   ```bash
   cat specs/001-catalog-reimpl/tasks.md
   ```
   Lista ejecutable de tareas con dependencias.

5. **Lee `quickstart.md` para setup rápido**:
   ```bash
   cat specs/001-catalog-reimpl/quickstart.md
   ```
   Instrucciones de setup, testing, y patrones de código.

---

### ¿Cuál es el comando más importante?

Depende de tu rol:

- **Para validación/QA**: `/speckit.analyze` (detecta el 90% de problemas antes de implementar)
- **Para claridad de requisitos**: `/speckit.clarify` (resuelve ambigüedades)
- **Para implementación**: `/speckit.implement` (ejecuta el trabajo)
- **Para arquitectos**: `/speckit.constitution` (define principios del proyecto)

**Recomendación general**: Si solo puedes usar UN comando antes de implementar, usa `/speckit.analyze`.

---

### ¿Necesito ejecutar todos los comandos?

**No**. El flujo es flexible:

**Obligatorios (Path Crítico)**:
1. `/speckit.specify` → Crea especificación funcional
2. `/speckit.plan` → Genera plan técnico
3. `/speckit.tasks` → Desglose en tareas ejecutables
4. `/speckit.implement` → Implementa código

**Muy Recomendados**:
- `/speckit.analyze` antes de `implement` (detecta inconsistencias)

**Opcionales**:
- `/speckit.constitution` (una sola vez al inicio del proyecto)
- `/speckit.clarify` (si hay ambigüedades en spec)
- `/speckit.checklist` (validación manual de calidad de requisitos)
- `/speckit.taskstoissues` (sincronización con GitHub)

---

### ¿Cómo sé si un spec está listo para implementar?

**Checklist mental**:
1. ✅ `/speckit.specify` ejecutado → `spec.md` existe
2. ✅ No hay ambigüedades (o `/speckit.clarify` resolvió todas)
3. ✅ `/speckit.plan` ejecutado → `plan.md`, `data-model.md`, `contracts/` existen
4. ✅ `/speckit.tasks` ejecutado → `tasks.md` existe
5. ✅ `/speckit.analyze` pasó sin issues CRITICAL
6. ✅ (Opcional) Checklists completados

**Si todos pasan → LISTO para `/speckit.implement`**

---

### ¿Qué hago si `/speckit.analyze` reporta errores?

**Proceso de resolución**:

1. **Leer el reporte completo**:
   ```markdown
   | ID | Category | Severity | Location | Summary | Recommendation |
   |----|----------|----------|----------|---------|----------------|
   | D3 | Constitution | CRITICAL | plan.md:L20 | No event store | Add event sourcing |
   ```

2. **Priorizar por severidad**:
   - **CRITICAL**: DEBE resolverse antes de implementar (BLOCKER)
   - **HIGH**: Debería resolverse (causará retrabajo significativo)
   - **MEDIUM**: Recomendado resolver
   - **LOW**: Opcional

3. **Resolver issues CRITICAL primero**:
   - Ejemplo: "No event store design" → Actualizar `plan.md` con patrón de event sourcing

4. **Re-ejecutar `/speckit.analyze`** después de correcciones:
   ```bash
   # Corregir plan.md
   /speckit.analyze  # Verificar que CRITICAL desapareció
   ```

5. **Proceder con implementación** solo cuando no haya CRITICAL:
   ```bash
   /speckit.implement
   ```

---

### ¿Puedo editar spec.md/plan.md/tasks.md manualmente?

**Sí, absolutamente**. Los comandos de speckit generan archivos Markdown editables.

**Workflow recomendado**:
1. Ejecuta comando speckit (ej: `/speckit.specify`)
2. Revisa output generado
3. Edita manualmente si es necesario (agregar detalles, corregir errores)
4. Ejecuta siguiente comando (ej: `/speckit.plan`)

**⚠️ IMPORTANTE**:
- Si editas `spec.md` manualmente, ejecuta `/speckit.analyze` antes de implementar para detectar inconsistencias
- Si editas `tasks.md` manualmente, asegúrate de mantener el formato de checklist: `- [ ] [TaskID] [P?] [Story?] Description`

---

### ¿Qué hacer si un comando falla?

**Pasos de troubleshooting**:

1. **Verificar prerrequisitos**:
   - `/speckit.plan` requiere `spec.md` completo
   - `/speckit.tasks` requiere `plan.md` completo
   - `/speckit.implement` requiere `tasks.md` completo

2. **Revisar archivos de entrada**:
   ```bash
   # Ejemplo: /speckit.plan falla
   cat specs/001-catalog-reimpl/spec.md  # Verificar que existe y está completo
   ```

3. **Verificar formato de archivos**:
   - `spec.md` debe tener secciones: User Stories, Functional Requirements, Success Criteria
   - `plan.md` debe tener: Technical Context, Constitution Check, Project Structure
   - `tasks.md` debe tener formato: `- [ ] [TaskID] Description`

4. **Ejecutar comandos en orden**:
   ```bash
   # ❌ MAL (saltar pasos)
   /speckit.tasks  # Sin plan.md → FALLA

   # ✅ BIEN (orden correcto)
   /speckit.specify
   /speckit.plan
   /speckit.tasks
   ```

5. **Reportar issue** si el problema persiste:
   - GitHub: https://github.com/anthropics/claude-code/issues

---

## Resumen Visual del Workflow

```
📋 ESPECIFICACIÓN
│
├─ /speckit.constitution     (1x proyecto)
│   └─ Define principios arquitectónicos
│
└─ /speckit.specify          (1x feature)
    ├─ Genera spec.md
    ├─ Crea rama git
    │
    └─ ¿Ambigüedades?
        ├─ SÍ → /speckit.clarify
        │       └─ Actualiza spec.md con clarificaciones
        │
        └─ NO → Continuar ↓

🏗️ PLANIFICACIÓN
│
└─ /speckit.plan
    ├─ Genera plan.md (arquitectura técnica)
    ├─ Genera research.md (decisiones técnicas)
    ├─ Genera data-model.md (entidades)
    └─ Genera contracts/ (API contracts)
        │
        └─ Continuar ↓

📝 TAREAS
│
└─ /speckit.tasks
    └─ Genera tasks.md (desglose ejecutable)
        │
        └─ Continuar ↓

✅ VALIDACIÓN
│
├─ /speckit.checklist (opcional)
│   └─ Genera checklist.md (validación manual de requisitos)
│
└─ /speckit.analyze (RECOMENDADO)
    ├─ Reporte de inconsistencias
    ├─ ¿Issues CRITICAL?
    │   ├─ SÍ → Corregir → Re-analizar
    │   └─ NO → Continuar ↓

🚀 IMPLEMENTACIÓN
│
└─ /speckit.implement
    ├─ Genera código
    ├─ Genera tests
    ├─ Marca tasks.md con [X]
    │
    └─ (Opcional) ↓

🐙 GITHUB
│
└─ /speckit.taskstoissues
    └─ Crea GitHub Issues para colaboración
```

---

## Conclusión

Speckit proporciona un **workflow estructurado y validado** para desarrollo de software, desde especificación hasta implementación. Los 9 comandos trabajan juntos para garantizar:

1. **Claridad**: Especificaciones sin ambigüedades (specify, clarify)
2. **Alineación**: Diseño técnico alineado con principios (plan, constitution)
3. **Ejecutabilidad**: Tareas desglosadas y ordenadas (tasks)
4. **Consistencia**: Validación cruzada de artefactos (analyze)
5. **Calidad**: Validación de requisitos (checklist)
6. **Implementación guiada**: Código generado siguiendo plan (implement)
7. **Colaboración**: Sincronización con GitHub (taskstoissues)

**Próximos pasos**:
- Si eres nuevo: Lee constitution.md de tu proyecto
- Si vas a implementar: Ejecuta `/speckit.analyze` primero
- Si tienes dudas: Consulta esta documentación o pide ayuda

---

---

## ANEXO A: Consumo de Tokens y Optimización

### ¿Speckit consume tokens de mi sesión de Claude?

**SÍ**, speckit consume tokens de tu sesión actual de Claude Code.

#### Cómo funciona internamente:

```
Tu conversación con Claude
    │
    ├─ Budget total: 200,000 tokens (ejemplo)
    │
    └─ Ejecutas: /speckit.implement
         │
         └─ Lanza agente especializado (subproceso)
              │
              ├─ Comparte el MISMO budget de tokens
              ├─ Consume tokens mientras trabaja
              ├─ Genera código, tests, migraciones
              └─ Retorna resultados
```

### Consumo estimado de tokens por comando:

| Comando | Consumo Aproximado | Razón |
|---------|-------------------|--------|
| `/speckit.constitution` | 5,000-10,000 tokens | Lee plantillas, genera constitution |
| `/speckit.specify` | 15,000-25,000 tokens | Genera spec completo desde lenguaje natural |
| `/speckit.clarify` | 5,000-10,000 tokens | Preguntas interactivas + actualización spec |
| `/speckit.plan` | 30,000-50,000 tokens | Research + design + contracts + data model |
| `/speckit.tasks` | 20,000-40,000 tokens | Desglose detallado de tareas |
| `/speckit.checklist` | 5,000-10,000 tokens | Generación de checklist específico |
| `/speckit.analyze` | 10,000-20,000 tokens | Análisis cruzado de artefactos |
| `/speckit.implement` | **50,000-150,000+ tokens** | ⚠️ Depende del número de tareas |
| `/speckit.taskstoissues` | 5,000-10,000 tokens | Conversión a GitHub Issues |

### ⚠️ CRÍTICO: `/speckit.implement` puede agotar tu sesión

Para un proyecto grande como la reimplementación del catálogo (200 tareas):

- **MVP (89 tareas)**: ~60,000-80,000 tokens
- **Implementación completa (200 tareas)**: ~120,000-180,000 tokens
- **Feature compleja (300+ tareas)**: Puede exceder los 200,000 tokens de una sesión

**Esto significa que una implementación grande puede agotar completamente el budget de tokens de una sesión.**

---

### Estrategias para optimizar consumo de tokens:

#### 1. Implementación incremental por User Story

En lugar de implementar todas las tareas de una vez, divide por User Stories:

```bash
# ❌ MAL - Intenta hacer todo de una vez (puede agotar tokens)
/speckit.implement

# ✅ BIEN - Divide por fases/user stories

# Sesión 1: Foundation + US1
/speckit.implement
> "Implementa solo Phase 1 (Setup), Phase 2 (Foundational),
   y Phase 3 (User Story 1 - Gestión de Productos)"
# Consumo: ~40-50k tokens

# Sesión 2: US2
/speckit.implement
> "Implementa solo Phase 4 (User Story 2 - Inventario con Reservas)"
# Consumo: ~20-30k tokens

# Sesión 3: US3
/speckit.implement
> "Implementa solo Phase 5 (User Story 3 - Búsqueda Básica)"
# Consumo: ~15-20k tokens

# Sesión 4: P2 Features
/speckit.implement
> "Implementa Phase 6, 7, 8 (User Stories 4, 5, 6)"
# Consumo: ~40-50k tokens

# Sesión 5: P3 Features + Polish
/speckit.implement
> "Implementa Phase 9, 10, 11, 12 (User Stories 7, 8, 9 + Polish)"
# Consumo: ~40-50k tokens
```

**Ventajas**:
- ✅ Control total del consumo de tokens
- ✅ Validación incremental (puedes testear cada user story)
- ✅ Permite ajustar prioridades (MVP primero, features adicionales después)
- ✅ Checkpoints naturales para revisar código generado

---

#### 2. Implementación por capas (alternativa)

Si prefieres organizar por capas arquitectónicas:

```bash
# Sesión 1: Domain Layer completo
/speckit.implement
> "Implementa solo tasks de domain layer (Aggregates, Value Objects,
   Events, Repository ports) para todas las user stories"
# Consumo: ~50-60k tokens

# Sesión 2: Application Layer completo
/speckit.implement
> "Implementa solo tasks de application layer (Use Cases, Commands,
   DTOs) para todas las user stories"
# Consumo: ~40-50k tokens

# Sesión 3: Infrastructure Layer completo
/speckit.implement
> "Implementa solo tasks de infrastructure layer (Repositories,
   Controllers, Migrations) para todas las user stories"
# Consumo: ~50-60k tokens
```

**Ventajas**:
- ✅ Coherencia arquitectónica (toda la lógica de dominio de una vez)
- ✅ Facilita revisión de patrones (todos los aggregates juntos)

**Desventajas**:
- ⚠️ No puedes testear features completas hasta tener todas las capas
- ⚠️ Más difícil validar incrementalmente

---

#### 3. Dividir tasks.md en múltiples archivos

Para proyectos muy grandes, divide `tasks.md`:

```bash
# Crear archivos separados:
specs/001-catalog-reimpl/tasks-mvp.md       # Solo P1 (US1, US2, US3)
specs/001-catalog-reimpl/tasks-p2.md        # Solo P2 (US4, US5, US6)
specs/001-catalog-reimpl/tasks-p3.md        # Solo P3 (US7, US8, US9)

# Implementar MVP primero
/speckit.implement
> "Usa tasks-mvp.md como fuente de tareas"

# Luego P2
/speckit.implement
> "Usa tasks-p2.md como fuente de tareas"

# Finalmente P3
/speckit.implement
> "Usa tasks-p3.md como fuente de tareas"
```

---

#### 4. Monitorear consumo durante implementación

Durante `/speckit.implement`, puedes pausar y verificar:

```bash
# Implementación en progreso
/speckit.implement

# Output típico:
# Phase 1: Setup ✅ COMPLETE (3/3 tasks) - 2,500 tokens
# Phase 2: Foundational ✅ COMPLETE (19/19 tasks) - 15,000 tokens
# Phase 3: User Story 1 ⚙️ IN PROGRESS (12/34 tasks) - 25,000 tokens
#
# Total consumed: 42,500 tokens
# Remaining budget: 157,500 tokens
#
# Continue with remaining tasks? (y/n)
```

Puedes pausar aquí y continuar en una nueva sesión si es necesario.

---

### Recomendación para proyecto Catálogo (200 tareas)

**Estrategia óptima** (5 sesiones, ~40-60k tokens cada una):

```bash
# ========== SESIÓN 1: MVP Foundation ==========
/speckit.implement
> "Implementa Phase 1 (Setup), Phase 2 (Foundational),
   y Phase 3 (User Story 1 - Gestión Completa de Productos)"

# Output esperado:
# - 3 tareas de Setup
# - 19 tareas Foundational (Value Objects, migrations, base)
# - 34 tareas US1 (Product aggregate completo)
# Total: ~56 tareas, ~45-55k tokens
# Validación: Crear producto, consultar, actualizar, eliminar

# ========== SESIÓN 2: MVP Inventory ==========
/speckit.implement
> "Implementa Phase 4 (User Story 2 - Gestión de Inventario con Reservas)"

# Output esperado:
# - 22 tareas US2 (reserveStock, releaseStock, optimistic locking)
# Total: ~22 tareas, ~20-25k tokens
# Validación: Reservar stock, liberar stock, concurrency control

# ========== SESIÓN 3: MVP Search ==========
/speckit.implement
> "Implementa Phase 5 (User Story 3 - Búsqueda Básica de Productos)"

# Output esperado:
# - 11 tareas US3 (Query DSL, search básica)
# Total: ~11 tareas, ~15-20k tokens
# Validación: Buscar productos, filtrar, paginar
# 🎯 MVP COMPLETO AQUÍ - Deploy/Demo posible

# ========== SESIÓN 4: P2 Features ==========
/speckit.implement
> "Implementa Phase 6, 7, 8 (User Stories 4, 5, 6 - Categorías,
   Asignación, Full-Text Search)"

# Output esperado:
# - 29 tareas US4 (Category aggregate, tree structure)
# - 15 tareas US5 (Product-Category assignment)
# - 7 tareas US6 (Full-text search con PostgreSQL)
# Total: ~51 tareas, ~45-55k tokens
# Validación: Crear categorías, asignar productos, buscar con FTS

# ========== SESIÓN 5: P3 Features + Polish ==========
/speckit.implement
> "Implementa Phase 9, 10, 11, 12 (User Stories 7, 8, 9 + Polish)"

# Output esperado:
# - 20 tareas US7 (Product images)
# - 9 tareas US8 (Featured products)
# - 16 tareas US9 (Advanced filters)
# - 15 tareas Polish (Events, Builder DSL, performance)
# Total: ~60 tareas, ~50-60k tokens
# Validación: Todas las features, performance, events
# 🎯 IMPLEMENTACIÓN COMPLETA
```

**Total estimado**: ~200 tareas en 5 sesiones, ~200k tokens totales

---

## ANEXO B: Cómo Speckit Usa Constitution + Spec para Implementar

### Contexto completo cargado por `/speckit.implement`

Cuando ejecutas `/speckit.implement`, el agente especializado lee **TODOS** estos archivos para generar código alineado:

```
┌─────────────────────────────────────────────────────────────┐
│         CONTEXTO CARGADO POR /speckit.implement            │
└─────────────────────────────────────────────────────────────┘

1. .specify/memory/constitution.md
   └─ Principios arquitectónicos que DEBE respetar
      Ejemplo: "Principio IV: Domain Purity (NON-NEGOTIABLE)"
              "Zero framework dependencies en domain layer"

2. specs/{numero}-{nombre}/spec.md
   └─ Requisitos funcionales (FR-001, FR-002, ...)
      Success Criteria (SC-001, SC-002, ...)
      User Stories con prioridades
      Edge Cases

3. specs/{numero}-{nombre}/plan.md
   └─ Stack técnico (Kotlin, Spring Boot, PostgreSQL)
      Constitution Check (validación de principios)
      Estructura del proyecto
      Restricciones técnicas

4. specs/{numero}-{nombre}/research.md
   └─ Decisiones técnicas con rationale
      Ejemplo: "Usar Query DSL en lugar de SQL strings"
              "Usar Specification Pattern para reglas de dominio"
              "PostgreSQL full-text search vs Elasticsearch"

5. specs/{numero}-{nombre}/data-model.md
   └─ Aggregates (Product, Category)
      Value Objects (SKU, Slug, Money)
      Entities (ProductImage)
      Database schema mapping
      Validation rules

6. specs/{numero}-{nombre}/contracts/
   └─ OpenAPI contracts (product-api.yaml, category-api.yaml)
      Endpoints con request/response schemas
      Error responses
      Status codes

7. specs/{numero}-{nombre}/quickstart.md
   └─ Patrones de código establecidos
      Testing approach (TDD)
      Convenciones de naming
      Setup instructions

8. specs/{numero}-{nombre}/tasks.md
   └─ QUÉ implementar y en qué orden
      Dependencias entre tareas
      File paths específicos
      Paralelización ([P] markers)
```

---

### Ejemplo: Generación de código alineado con todo el contexto

Supongamos que `tasks.md` tiene esta tarea:

```markdown
- [ ] T028 [P] [US1] Crear Product aggregate root en
      src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt
      (con private constructor y factory method create())
```

**Cuando `/speckit.implement` ejecuta T028, hace lo siguiente:**

#### Paso 1: Lee constitution.md

```markdown
# .specify/memory/constitution.md

### IV. Domain Purity (NON-NEGOTIABLE)
Zero framework dependencies en domain layer.
No @Service, @Repository, @Component en domain.
Private constructors + Factory methods.

### I. Domain-Driven Design (DDD)
Usar Aggregates con comportamiento rico (no anemic models).
Registrar domain events para cambios de estado.
```

**Reglas extraídas**:
- ✅ No imports de Spring/R2DBC
- ✅ Private constructor + factory method
- ✅ Behavior-rich (no solo getters/setters)
- ✅ Registrar domain events

---

#### Paso 2: Lee spec.md

```markdown
# specs/001-catalog-reimpl/spec.md

## Functional Requirements

- FR-001: El sistema DEBE permitir crear productos con SKU único,
  nombre, descripción, precio (con moneda), stock inicial, categoría
- FR-002: El sistema DEBE validar que el SKU sea único
- FR-003: El sistema DEBE validar que el precio sea mayor a 0
- FR-004: El sistema DEBE crear productos en estado DRAFT por defecto
- FR-006: El sistema DEBE registrar eventos ProductCreated,
  ProductPriceChanged, ProductActivated
- FR-010: El sistema DEBE validar que un producto tenga precio
  válido (> 0) antes de permitir su activación
```

**Reglas extraídas**:
- ✅ Campos: SKU, nombre, descripción, precio (Money), stock, categoría, estado
- ✅ Validación: SKU único, precio > 0
- ✅ Estado inicial: DRAFT
- ✅ Eventos: ProductCreated, ProductPriceChanged, ProductActivated

---

#### Paso 3: Lee plan.md

```markdown
# specs/001-catalog-reimpl/plan.md

**Lenguaje/Versión**: Kotlin 2.1.0 con Java 21
**Restricciones**:
- Zero dependencias de frameworks en domain layer (NON-NEGOTIABLE)
- 100% reactive (no blocking I/O en request path)
- Priorizar patrones declarativos (Principio VIII)

**Behavior-rich models** (no anemic):
- product.reserveStock(quantity) - NOT product.setStock()
- product.changePrice(newPrice) - NOT product.setPrice()
```

**Reglas extraídas**:
- ✅ Lenguaje: Kotlin
- ✅ Métodos con intención de negocio (no setters)
- ✅ Declarativo (factory methods, fluent API)

---

#### Paso 4: Lee data-model.md

```markdown
# specs/001-catalog-reimpl/data-model.md

### Product (Aggregate Root)

**Properties**:
| Property | Type | Description |
|----------|------|-------------|
| id | UUID | Identificador único |
| sku | SKU (Value Object) | Código único |
| name | String | Nombre del producto |
| price | Money (Value Object) | Precio con moneda |
| stock | Int | Stock disponible |
| status | ProductStatus (Enum) | Estado del producto |
| version | Long | Optimistic locking |

**Behavior Methods**:
- create() - Factory method
- changePrice(newPrice)
- reserveStock(quantity)
- activate()
- deactivate()
```

**Reglas extraídas**:
- ✅ Estructura exacta de propiedades
- ✅ Tipos: SKU (VO), Money (VO), ProductStatus (Enum)
- ✅ Métodos específicos que debe tener
- ✅ Optimistic locking con version

---

#### Paso 5: Lee research.md

```markdown
# specs/001-catalog-reimpl/research.md

### 4. Optimistic Locking para Concurrency Control

**Decisión**: Usar optimistic locking (version column)

**Implementation**:
```kotlin
class Product private constructor(
    private var version: Long = 0
) {
    fun reserveStock(quantity: Int) {
        stock -= quantity
        version++ // Optimistic lock
    }
}
```
```

**Reglas extraídas**:
- ✅ Agregar version property
- ✅ Incrementar version en cada cambio de estado

---

#### Paso 6: GENERA CÓDIGO que respeta TODO lo anterior

```kotlin
// src/main/kotlin/com/shopnow/catalog/domain/model/Product.kt

package com.shopnow.catalog.domain.model

import com.shopnow.shared.kernel.domain.AggregateRoot
import com.shopnow.shared.kernel.domain.valueobject.Money
import com.shopnow.catalog.domain.model.events.*
import java.util.UUID
import java.time.Instant
import java.math.BigDecimal

// ✅ NO imports de Spring/R2DBC (respeta Principio IV - Domain Purity)
// ✅ Usa AggregateRoot del shared kernel (respeta Principio I - DDD)

/**
 * Product Aggregate Root
 *
 * Responsabilidad: Gestionar el ciclo de vida completo de un producto,
 * incluyendo precios, inventario, estado y asociaciones.
 *
 * Invariants:
 * - SKU debe ser único en todo el catálogo (FR-002)
 * - Precio debe ser > 0 (FR-003)
 * - Stock no puede ser negativo
 * - Solo productos DRAFT pueden ser activados (FR-010)
 */
class Product private constructor(  // ✅ Private constructor (constitution + research.md)
    id: UUID,
    val sku: SKU,                   // ✅ Value Object (respeta data-model.md)
    private var name: String,
    private var description: String,
    private var price: Money,       // ✅ Shared kernel VO (respeta plan.md)
    private var stock: Int,
    private var status: ProductStatus,
    val categoryId: UUID,
    val slug: String,
    private var featured: Boolean = false,
    private var version: Long = 0   // ✅ Optimistic locking (respeta research.md)
) : AggregateRoot<UUID>(id) {      // ✅ Hereda de AggregateRoot (DDD)

    companion object {
        /**
         * Factory method para crear un nuevo producto.
         *
         * El producto se crea en estado DRAFT (FR-004) y registra
         * un evento ProductCreatedEvent (FR-006).
         *
         * @throws IllegalArgumentException si validaciones fallan
         */
        fun create(
            sku: String,
            name: String,
            description: String,
            price: Money,
            initialStock: Int,
            categoryId: UUID,
            slug: String
        ): Product {
            // ✅ Validaciones de negocio (respeta spec.md FR-002, FR-003)
            require(initialStock >= 0) { "Stock cannot be negative" }
            require(price.amount > BigDecimal.ZERO) {
                "Price must be greater than 0 (FR-003)"
            }

            val product = Product(
                id = UUID.randomUUID(),
                sku = SKU(sku),  // ✅ Value Object (auto-valida formato)
                name = name,
                description = description,
                price = price,
                stock = initialStock,
                status = ProductStatus.DRAFT,  // ✅ FR-004: DRAFT by default
                categoryId = categoryId,
                slug = slug
            )

            // ✅ Registra evento (respeta spec.md FR-006)
            product.registerEvent(
                ProductCreatedEvent(
                    productId = product.id,
                    sku = product.sku,
                    name = name,
                    price = price
                )
            )

            return product
        }
    }

    // ✅ Behavior-rich methods (NO anemic - respeta plan.md + constitution)

    /**
     * Cambia el precio del producto.
     *
     * @throws IllegalArgumentException si el producto está DELETED
     *         o si el nuevo precio es <= 0
     */
    fun changePrice(newPrice: Money) {
        require(status != ProductStatus.DELETED) {
            "Cannot change price of deleted product"
        }
        require(newPrice.amount > BigDecimal.ZERO) {
            "Price must be greater than 0 (FR-003)"
        }

        val oldPrice = price
        price = newPrice
        version++  // ✅ Optimistic locking (respeta research.md)

        // ✅ Registra evento (respeta FR-006)
        registerEvent(ProductPriceChangedEvent(id, oldPrice, newPrice))
    }

    /**
     * Reserva stock del producto de forma atómica.
     *
     * @throws IllegalArgumentException si cantidad es <= 0 o
     *         si stock es insuficiente
     */
    fun reserveStock(quantity: Int) {
        require(quantity > 0) { "Quantity must be positive" }
        require(stock >= quantity) {
            "Insufficient stock. Available: $stock, Requested: $quantity (FR-012)"
        }

        stock -= quantity
        version++  // ✅ Optimistic locking

        // ✅ Registra evento (respeta FR-014)
        registerEvent(StockReservedEvent(id, quantity))

        // ✅ Emite evento si stock llega a 0 (respeta FR-015)
        if (stock == 0) {
            registerEvent(ProductOutOfStockEvent(id, Instant.now()))
        }
    }

    /**
     * Libera stock previamente reservado.
     */
    fun releaseStock(quantity: Int) {
        require(quantity > 0) { "Quantity must be positive" }

        stock += quantity
        version++

        registerEvent(StockReleasedEvent(id, quantity))
    }

    /**
     * Activa el producto (transición DRAFT → ACTIVE).
     *
     * @throws IllegalArgumentException si el producto no está en DRAFT
     *         o si no tiene precio válido
     */
    fun activate() {
        require(status == ProductStatus.DRAFT) {
            "Can only activate products in DRAFT status"
        }
        require(price.amount > BigDecimal.ZERO) {
            "Product must have valid price before activation (FR-010)"
        }

        status = ProductStatus.ACTIVE
        registerEvent(ProductActivatedEvent(id, Instant.now()))
    }

    /**
     * Desactiva el producto (transición ACTIVE → INACTIVE).
     */
    fun deactivate() {
        require(status == ProductStatus.ACTIVE) {
            "Can only deactivate ACTIVE products"
        }

        status = ProductStatus.INACTIVE
        registerEvent(ProductDeactivatedEvent(id, Instant.now()))
    }

    /**
     * Marca el producto como eliminado (soft delete).
     */
    fun markAsDeleted() {
        status = ProductStatus.DELETED
        // No emite evento - soft delete es interno
    }

    /**
     * Marca el producto como destacado.
     */
    fun markAsFeatured() {
        featured = true
        version++
    }

    /**
     * Desmarca el producto como destacado.
     */
    fun unmarkAsFeatured() {
        featured = false
        version++
    }

    // ✅ Getters (read-only access - respeta encapsulation)
    fun getName() = name
    fun getDescription() = description
    fun getPrice() = price
    fun getStock() = stock
    fun getStatus() = status
    fun getVersion() = version
    fun isFeatured() = featured
}
```

---

### 🎯 Resultado: Código 100% Alineado

El código generado automáticamente:

| Fuente | Reglas Aplicadas | ✅ Cumplimiento |
|--------|------------------|----------------|
| **constitution.md** | Zero framework deps, DDD, private constructor | ✅ No imports Spring/R2DBC, private constructor, factory method |
| **spec.md** | FR-001 a FR-010, eventos ProductCreated/PriceChanged | ✅ Todos los FRs implementados con validaciones |
| **plan.md** | Kotlin, behavior-rich, no anemic models | ✅ Métodos de negocio (no setters), Kotlin idioms |
| **research.md** | Optimistic locking, version column | ✅ version++, detecta concurrencia |
| **data-model.md** | Properties, métodos, tipos específicos | ✅ Estructura exacta, SKU (VO), Money (VO) |
| **quickstart.md** | TDD, naming conventions, patterns | ✅ Documentación, require() con mensajes claros |

---

### Validación Multi-Capa durante implementación

```
┌─────────────────────────────────────────────────────────────┐
│           VALIDACIÓN DE CÓDIGO GENERADO                     │
└─────────────────────────────────────────────────────────────┘

1. Pre-Implementation (en /speckit.plan)
   └─ Constitution Check valida que el plan respete los 8 principios
      Si plan viola constitution → ERROR antes de tasks
      Ejemplo: "No event store design" → CRITICAL

2. Pre-Implementation (en /speckit.analyze)
   └─ Valida consistencia spec ↔ plan ↔ tasks
      Si hay gaps o contradicciones → WARNING/CRITICAL
      Ejemplo: "FR-012 no tiene tareas asignadas" → HIGH

3. During Implementation (en cada tarea de /speckit.implement)
   └─ Para cada tarea:
      ├─ Lee TODOS los archivos de contexto
      ├─ Detecta conflictos (ej: task dice JDBC pero plan dice R2DBC)
      ├─ Prioriza: constitution > plan > tasks
      ├─ Genera código alineado con TODO el contexto
      ├─ Si TDD: genera tests PRIMERO (deben fallar)
      ├─ Implementa código para pasar tests
      └─ Verifica que tests pasen

4. Post-Task Validation
   └─ Ejecuta tests generados
      Si fallan → Reporta error, no marca [X]
      Si pasan → Marca tarea como [X], continúa

5. Post-Phase Checkpoint
   └─ Al completar cada fase (Setup, Foundational, User Story)
      ├─ Resume qué se implementó
      ├─ Ejecuta todos los tests de la fase
      ├─ Reporta coverage
      └─ Pregunta si continuar o pausar
```

---

### Ejemplo de detección de conflictos

```bash
# Supongamos que plan.md dice:
# "Usar R2DBC para operaciones reactivas (Principio III: Reactive-First)"

# Pero por error, tasks.md tiene:
# "T055 Implementar ProductRepository con JDBC"

# ¿Qué pasa durante /speckit.implement?

# Paso 1: /speckit.analyze detecta el conflicto
/speckit.analyze
# Output:
# 🚨 CRITICAL: T055 usa JDBC (bloqueante), viola Principio III (Reactive-First)
# Recommendation: Cambiar T055 a usar R2DBC

# Paso 2: Si ignoras y ejecutas /speckit.implement

/speckit.implement

# Durante ejecución de T055:
# 1. Lee constitution.md → "Principio III: Reactive-First (no blocking I/O)"
# 2. Lee plan.md → "R2DBC mandatory para runtime operations"
# 3. Ve que task dice "JDBC"
# 4. ⚠️ DETECTA CONFLICTO
# 5. Prioriza: constitution > plan > tasks
# 6. Genera código con R2DBC (no JDBC)
# 7. Reporta:
#    "⚠️ T055 adjusted: Using R2DBC instead of JDBC per Constitution Principle III"
#    "Original task said JDBC, but constitution requires reactive-first approach"
```

---

### Priorización de reglas en caso de conflicto

Cuando hay contradicciones entre archivos, speckit usa esta jerarquía:

```
1. constitution.md  ← MÁXIMA PRIORIDAD (principios no negociables)
   │
   ├─ "Principio IV: Domain Purity (NON-NEGOTIABLE)"
   └─ Si task viola constitution → Ajustar task, reportar warning

2. spec.md  ← Requisitos funcionales del cliente
   │
   ├─ "FR-012: Sistema DEBE lanzar InsufficientStockException"
   └─ Si código no cumple FR → Error, no pasar tests

3. plan.md  ← Decisiones técnicas validadas
   │
   ├─ "Stack: Kotlin + Spring Boot + R2DBC"
   └─ Si task sugiere alternativa → Usar plan.md, reportar

4. research.md  ← Decisiones de diseño con rationale
   │
   ├─ "Usar Query DSL en lugar de SQL strings"
   └─ Guía implementación específica

5. data-model.md  ← Estructura de datos
   │
   ├─ "Product: sku (SKU), price (Money)"
   └─ Define tipos y relaciones exactas

6. tasks.md  ← MÍNIMA PRIORIDAD (desglose ejecutable)
   │
   └─ Si contradice constitution/spec/plan → Ignorar, ajustar
```

**Regla de oro**: **Constitution es ley absoluta**. Nada puede violar constitution, ni siquiera el spec.

---

### Beneficios de este enfoque

✅ **Consistencia garantizada**: Todo el código respeta los mismos principios
✅ **Calidad arquitectónica**: No se pueden generar violaciones accidentales
✅ **Trazabilidad completa**: Cada línea de código está justificada por un requisito
✅ **Validación automática**: Los tests se generan desde los mismos requisitos
✅ **Documentación viva**: El código refleja exactamente el spec
✅ **Detección temprana de conflictos**: Antes de generar código incorrecto

---

### Casos especiales

#### ¿Qué pasa si constitution.md no existe?

```bash
/speckit.implement
# Output:
# ⚠️ WARNING: No constitution.md found
# ⚠️ Implementing without architectural principles validation
# ⚠️ Recommend running /speckit.constitution first
#
# Continue anyway? (y/n)
```

Speckit puede funcionar sin constitution, pero **NO es recomendado** para proyectos serios.

#### ¿Qué pasa si spec.md tiene requisitos ambiguos?

```bash
# spec.md dice:
# "FR-008: El sistema debe tener búsqueda rápida"

# Durante /speckit.implement:
# ⚠️ WARNING: FR-008 uses ambiguous term "rápida" without quantification
# ⚠️ Assuming default: search response time < 1000ms
# ⚠️ Recommend running /speckit.clarify to specify exact metric
#
# Generated test:
# test("search should respond in less than 1000ms") { ... }
```

Speckit asume defaults razonables pero **recomienda clarificar**.

#### ¿Qué pasa si plan.md y tasks.md divergen?

```bash
# plan.md dice: "Use Specification Pattern for domain rules"
# tasks.md dice: "T070 Implement business rules with if/else"

# Durante /speckit.implement T070:
# ⚠️ CONFLICT DETECTED:
#    - plan.md recommends: Specification Pattern
#    - tasks.md suggests: if/else statements
#
# Resolving: Following plan.md (higher priority)
# Implementing T070 with Specification Pattern
# Recommendation: Update tasks.md to align with plan.md
```

---

## Resumen de Anexos

### Anexo A: Consumo de Tokens
- `/speckit.implement` puede consumir 50k-150k+ tokens
- Estrategias: Implementación incremental, división por User Stories, monitoreo
- Recomendación: 5 sesiones para proyecto catálogo (200 tareas)

### Anexo B: Uso de Constitution + Spec
- Speckit lee 8 archivos de contexto completo
- Genera código 100% alineado con todos los requisitos
- Detección y resolución automática de conflictos
- Priorización: constitution > spec > plan > tasks

**Conclusión**: Speckit no solo ejecuta tareas, **garantiza que el código generado respete arquitectura, principios y requisitos funcionales automáticamente**.

---

**Última actualización**: 2025-12-20
**Versión**: 1.1 (Agregados Anexos A y B)
**Mantenedor**: Equipo ShopNow
