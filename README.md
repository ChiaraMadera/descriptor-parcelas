# Sura — Descriptor de Parcelas

**Sura** es una aplicación web que genera automáticamente la descripción técnica de una parcela a partir de su plano de AutoCAD (DWG o DXF).

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![Estado](https://img.shields.io/badge/estado-en%20desarrollo-yellow)

## Tabla de contenidos

- [Descripción](#descripción)
- [Características](#características)
- [Tecnologías](#tecnologías)
- [Requisitos previos](#requisitos-previos)
- [Instalación](#instalación)
- [Instalación en la oficina](#instalación-en-la-oficina)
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

Sura lee el plano exportado de AutoCAD, detecta el polígono de la parcela, calcula sus datos geométricos y genera la descripción con el formato habitual, lista para copiar o descargar en Word.

## Características

- Carga de planos de AutoCAD en formato DWG o DXF.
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
- Para subir planos DWG: [ODA File Converter](https://www.opendesign.com/guestfiles/oda_file_converter) (gratuito). Sin él, se pueden subir planos DXF.

## Instalación

```bash
git clone https://github.com/<usuario>/descriptor-parcelas.git
cd descriptor-parcelas
./mvnw clean install
```

## Instalación en la oficina

SURA se instala en Windows sin permisos de administrador y sin instalar Java aparte ([ADR-0009](docs/adr/0009-paquete-zip-con-java-firmado.md)).

1. Descargar `SURA-<versión>.zip` de la página de [Releases](../../releases) del repositorio.
2. Clic derecho en el `.zip` → *Extraer todo*.
3. En la carpeta extraída, doble clic en **`Instalar SURA.cmd`**. Copia el programa a `%LOCALAPPDATA%\SURA` y crea los accesos directos "SURA" en el escritorio y en el menú Inicio.
4. Para leer planos DWG, instalar también el [ODA File Converter](https://www.opendesign.com/guestfiles/oda_file_converter) (gratuito). Sin él, SURA lee planos DXF.
5. Abrir **SURA** desde el acceso directo: aparece una ventana "Abriendo…" y después se abre el navegador con el programa.

Para actualizar, se hace lo mismo con el `.zip` de la versión nueva. Para quitarlo, `Desinstalar SURA.cmd`. El programa queda abierto en segundo plano aunque se cierre la pestaña; un doble clic en el acceso directo vuelve a abrir la página. El registro está en `C:\Users\<usuario>\.descriptor-parcelas\sura.log`.

El paquete trae el Java oficial de Eclipse Temurin, firmado digitalmente, para que el antivirus de Windows no bloquee el programa (con el instalador `.msi` de `jpackage` lo bloqueaba).

### Publicar una versión nueva

```bash
git checkout main
git pull
git tag v0.1.0
git push origin v0.1.0
```

GitHub Actions arma el `.zip` y lo publica en Releases (workflow `Instalador`). Para probarlo sin publicar una versión: *Actions → Instalador → Run workflow*; el `.zip` queda como artefacto de esa ejecución.

## Uso

1. Iniciar la aplicación:

   ```bash
   ./mvnw spring-boot:run
   ```

2. Abrir [http://localhost:8080](http://localhost:8080) en el navegador.
3. Subir el plano en DWG o en DXF.
4. Revisar los datos detectados y completar el encabezado y los linderos.
5. Generar la descripción y copiarla o descargarla en Word.

### Planos DWG

Los DWG se convierten a DXF con el ODA File Converter ([ADR-0007](docs/adr/0007-dwg-con-oda-file-converter.md)). El sistema lo busca solo:

- **Windows:** la versión más nueva en `C:\Program Files\ODA\ODAFileConverter <versión>\`.
- **Linux:** `/usr/bin/ODAFileConverter`.

Si está en otro lugar, o en Linux sin pantalla, se configura al iniciar (o con `descriptor.oda.ejecutable` y `descriptor.oda.prefijo` en `application.properties`):

```bash
DESCRIPTOR_ODA_EJECUTABLE=/ruta/al/ODAFileConverter DESCRIPTOR_ODA_PREFIJO="xvfb-run -a" ./mvnw spring-boot:run
```

## Tests

```bash
./mvnw test
```

El test con el ODA File Converter real corre solo si está instalado. En Linux sin pantalla: `ODA_PREFIJO="xvfb-run -a" ./mvnw test`.

## Estructura del proyecto

```
descriptor-parcelas/
├── docs/                   Documentación del proyecto
├── src/
│   ├── main/
│   │   ├── java/           Código fuente (arquitectura hexagonal)
│   │   │   ├── dominio/          Modelo y reglas de negocio, sin frameworks
│   │   │   ├── aplicacion/       Casos de uso y puertos
│   │   │   └── infraestructura/  Adaptadores: web, DXF, DWG, Word
│   │   └── resources/      Configuración y frontend
│   └── test/               Tests y planos de ejemplo
├── pom.xml
└── README.md
```

## Documentación

La documentación completa está en la carpeta [`docs/`](docs/README.md): visión y alcance, requerimientos, historias de usuario, arquitectura, reglas de negocio, decisiones de arquitectura y plan de pruebas.

## Roadmap

- [x] **Demo:** lectura de DXF, generación de la descripción y exportación a Word
- [ ] **v1:** planos DWG, validaciones automáticas, planos con varios lotes e instalador para Windows
- [ ] **v2:** verificación de descripciones existentes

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
