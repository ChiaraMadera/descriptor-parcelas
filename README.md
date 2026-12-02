# Descriptor de Parcelas

Aplicación web que genera automáticamente la descripción técnica de una parcela a partir de su plano en formato DXF.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![Estado](https://img.shields.io/badge/estado-en%20desarrollo-yellow)

## Tabla de contenidos

- [Descripción](#descripción)
- [Características](#características)
- [Tecnologías](#tecnologías)
- [Requisitos previos](#requisitos-previos)
- [Instalación](#instalación)
- [Uso](#uso)
- [Tests](#tests)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Documentación](#documentación)
- [Roadmap](#roadmap)
- [Contribuir](#contribuir)
- [Licencia](#licencia)
- [Autora](#autora)

## Descripción

En agrimensura, cada plano de una parcela se acompaña de una descripción que la recorre vértice por vértice, indicando rumbo, ángulo, medida y lindero de cada lado, y la superficie total. Hoy ese texto se redacta a mano.

Descriptor de Parcelas lee el plano exportado de AutoCAD, detecta el polígono de la parcela, calcula sus datos geométricos y genera la descripción con el formato habitual, lista para copiar o descargar en Word.

## Características

- Carga de planos en formato DXF.
- Detección automática del contorno de la parcela y de los nombres de sus vértices.
- Cálculo de medidas, ángulos interiores, rumbos y superficie.
- Revisión y edición de encabezado y linderos.
- Generación de la descripción con el formato de la oficina.
- Exportación a Word (.docx).
- Funciona sin conexión a internet; los planos no se almacenan.

## Tecnologías

- [Java 21](https://openjdk.org/projects/jdk/21/)
- [Spring Boot 4.2](https://spring.io/projects/spring-boot)
- [Apache POI](https://poi.apache.org/)
- HTML, CSS y JavaScript
- [JUnit](https://junit.org/), [AssertJ](https://assertj.github.io/doc/) y MockMvc
- [Maven](https://maven.apache.org/)

La justificación de cada elección está en [docs/05-stack-tecnologico.md](docs/05-stack-tecnologico.md).

## Requisitos previos

- Java 21 o superior
- Git

## Instalación

```bash
git clone https://github.com/<usuario>/descriptor-parcelas.git
cd descriptor-parcelas
./mvnw clean install
```

## Uso

1. Iniciar la aplicación:

   ```bash
   ./mvnw spring-boot:run
   ```

2. Abrir [http://localhost:8080](http://localhost:8080) en el navegador.
3. Subir el plano en formato DXF. Desde AutoCAD: *Guardar como → AutoCAD DXF*.
4. Revisar los datos detectados y completar el encabezado y los linderos.
5. Generar la descripción y copiarla o descargarla en Word.

## Tests

```bash
./mvnw test
```

## Estructura del proyecto

```
descriptor-parcelas/
├── docs/                   Documentación del proyecto
├── src/
│   ├── main/
│   │   ├── java/           Código fuente (arquitectura hexagonal)
│   │   │   ├── dominio/          Modelo y reglas de negocio, sin frameworks
│   │   │   ├── aplicacion/       Casos de uso y puertos
│   │   │   └── infraestructura/  Adaptadores: web, DXF, Word
│   │   └── resources/      Configuración y frontend
│   └── test/               Tests y planos de ejemplo
├── pom.xml
└── README.md
```

## Documentación

La documentación completa está en la carpeta [`docs/`](docs/README.md): visión y alcance, requerimientos, historias de usuario, arquitectura, reglas de negocio, decisiones de arquitectura y plan de pruebas.

## Roadmap

- [ ] **Demo:** lectura de DXF, generación de la descripción y exportación a Word
- [ ] **v1:** validaciones automáticas, planos con varios lotes e instalador para Windows
- [ ] **v2:** lectura de planos en PDF y verificación de descripciones existentes

Detalle en [docs/09-roadmap.md](docs/09-roadmap.md).

## Contribuir

1. Hacer un fork del repositorio.
2. Crear una rama: `git checkout -b feature/nueva-funcionalidad`.
3. Hacer commit de los cambios: `git commit -m "Agrega nueva funcionalidad"`.
4. Subir la rama: `git push origin feature/nueva-funcionalidad`.
5. Abrir un Pull Request.

## Licencia

Por definir.

## Autora

**Chiara Madera**

- GitHub: [@<usuario>](https://github.com/<usuario>)
- LinkedIn: [<perfil>](https://www.linkedin.com/in/<perfil>)
