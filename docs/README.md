# Documentación — Descriptor de Parcelas

Sistema que lee el plano digital de una parcela (DXF, y en una versión posterior PDF), detecta su polígono y genera automáticamente la **descripción de la parcela**: el texto que enumera vértices, rumbos, ángulos, medidas, linderos y superficie, y que hoy la oficina redacta a mano.

## Estructura

| # | Documento | Contenido |
|---|-----------|-----------|
| 01 | [Visión y alcance](01-vision-y-alcance.md) | Problema, objetivos, usuarios, alcance, supuestos, restricciones y glosario |
| 02 | [Requerimientos funcionales](02-requerimientos-funcionales.md) | Qué hace el sistema (RF), con prioridad y versión |
| 03 | [Requerimientos no funcionales](03-requerimientos-no-funcionales.md) | Cómo lo hace: precisión, rendimiento, usabilidad, privacidad, etc. (RNF) |
| 04 | [Historias de usuario](04-historias-de-usuario.md) | Épicas e historias con criterios de aceptación (HU) |
| 05 | [Stack tecnológico](05-stack-tecnologico.md) | Tecnologías elegidas, por qué y qué alternativas se descartaron |
| 06 | [Arquitectura](06-arquitectura.md) | Arquitectura hexagonal: capas, paquetes, flujo de datos y API |
| 07 | [Reglas de negocio](07-reglas-de-negocio.md) | Cálculos geométricos, convención de rumbos, plantilla de redacción y tolerancias |
| 08 | [Plan de pruebas](08-plan-de-pruebas.md) | Estrategia de testing y planos de ejemplo |
| 09 | [Roadmap](09-roadmap.md) | Fases, entregables y estado |
| 10 | [Convenciones de código](10-convenciones-de-codigo.md) | Nombres, diseño, errores, tests, Git y controles automáticos |
| — | [Decisiones de arquitectura (ADR)](adr/) | Una decisión importante por archivo, con su contexto y consecuencias |
| — | [Diseño técnico por módulo](diseno/) | Clases, firmas y criterios de aceptación para implementar cada módulo |

## Trazabilidad

```
Visión y alcance ──► Requerimientos (RF / RNF) ──► Historias de usuario (HU)
                                                        │
                       Diseño técnico por módulo ◄──────┘
                                │
                       Tests (criterios de aceptación)
```

Cada HU indica los RF que cubre y cada módulo de diseño indica las HU que implementa.

## Convenciones

- Identificadores: `RF-NN`, `RNF-NN`, `HU-NN`, `ADR-NNNN`. Un identificador nunca se reutiliza: si un requerimiento se descarta, se marca como **Descartado**.
- Prioridad con **MoSCoW**: Must (imprescindible), Should (importante), Could (deseable), Won't (no en esta versión).
- Versiones: **Demo** (primera entrega para revisión de la oficina), **v1**, **v2**.
- Los planos y descripciones mencionados son **ejemplos** del tipo de archivo que se sube. El sistema debe funcionar con cualquier plano que cumpla los supuestos de [Visión y alcance](01-vision-y-alcance.md).
- Los documentos se actualizan en el mismo commit que el código que los cambia.

## Fuentes

- Audios y entrevistas con la oficina (noviembre de 2026).
- 1 plano en papel, 5 planos DXF y 4 descripciones en Word de ejemplo.
