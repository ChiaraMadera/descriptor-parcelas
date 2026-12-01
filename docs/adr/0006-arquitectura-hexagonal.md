# ADR-0006 — Arquitectura hexagonal (puertos y adaptadores)

**Estado:** Aceptado · **Fecha:** 2026-12-01

## Contexto

El núcleo del sistema es geometría y redacción: calcular medidas, ángulos y superficie, y armar el texto de la descripción. Lo que cambia con el tiempo son los formatos que rodean ese núcleo:

- **Entrada:** DXF en la demo, PDF en v2 y, más adelante, quizás fotos.
- **Salida:** texto en pantalla y Word; en el futuro, tal vez PDF.
- **Interfaz:** hoy una API REST con una pantalla web; podría ser una aplicación de escritorio.

Con una arquitectura en capas clásica (controller → service → modelo), los lectores de formatos y el exportador terminan mezclados con los services, y el dominio queda expuesto a detalles de Spring y de cada librería. Hasta ahora el proyecto se organizaba por paquetes técnicos (`modelo`, `geometria`, `dxf`, `api`) con una regla informal: el dominio no depende de Spring.

## Decisión

Adoptar una **arquitectura hexagonal** con tres capas, y que las dependencias apunten siempre hacia el dominio:

```
infraestructura ──► aplicacion ──► dominio
```

| Capa | Paquete | Contiene | Puede depender de |
|------|---------|----------|-------------------|
| Dominio | `dominio` | Modelo (`Parcela`, `Angulo`…), cálculos geométricos, generación del texto, validaciones | Solo Java estándar y JSpecify |
| Aplicación | `aplicacion` | Casos de uso (`AnalizarPlano`, `GenerarDescripcion`, `ExportarDescripcion`) y puertos (`LectorDePlano`, `ExportadorDeDescripcion`) | Dominio |
| Infraestructura | `infraestructura` | Adaptadores: `web` (REST), `dxf`, `pdf`, `docx` | Aplicación y dominio, Spring, POI, PDFBox |

Las reglas se verifican automáticamente con **ArchUnit** (`ArquitecturaTest`): si una clase del dominio importa Spring, POI, PDFBox o algo de las otras capas, el build falla.

## Alternativas consideradas

- **Capas clásicas de Spring (controller → service → repository):** más simple y más conocida, pero sin una frontera clara para los formatos de archivo, que son justamente lo que más va a cambiar.
- **Arquitectura limpia completa (entidades, casos de uso, adaptadores de interfaz, frameworks):** demasiadas capas para el tamaño del proyecto.
- **Paquetes por funcionalidad (`analisis/`, `descripcion/`):** útil en sistemas grandes con muchas funcionalidades; acá hay pocas y comparten el mismo modelo.

## Consecuencias

- Agregar un formato de entrada o salida es escribir un adaptador nuevo que implementa un puerto: no se toca el dominio ni los casos de uso (RNF-13).
- El dominio se prueba con JUnit puro, sin levantar Spring: los tests son rápidos.
- Hay más interfaces y paquetes que en una aplicación en capas. Para no sobrediseñar, los puertos se crean recién cuando una historia los necesita (YAGNI).
- Los casos de uso son clases simples; Spring las conecta desde la infraestructura (configuración de beans), así la capa de aplicación tampoco depende de Spring.
- Los paquetes existentes se movieron: `modelo` → `dominio.modelo`, `geometria` → `dominio.geometria`.
