# Sura 

Aplicación web local que genera automáticamente la descripción técnica de una parcela a partir de su plano de AutoCAD (DWG o DXF), lista para copiar o descargar en Word.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![Estado](https://img.shields.io/badge/estado-en%20desarrollo-yellow)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-blue)](LICENSE)

<!-- TODO: agregar captura de la interfaz o ejemplo entrada -> salida -->

## Qué hace

En agrimensura, cada plano de una parcela se acompaña de una descripción que la recorre vértice por vértice (rumbo, ángulo, medida, lindero y superficie total), redactada normalmente a mano. Sura automatiza ese proceso:

- Lee planos de AutoCAD en formato **DWG** o **DXF**.
- Detecta el contorno de la parcela y los nombres de sus vértices.
- Calcula medidas, ángulos interiores, rumbos y superficie.
- Permite revisar y editar encabezado y linderos antes de generar el texto.
- Exporta la descripción en **Word (`.docx`)** con el formato de la oficina.
- Funciona **sin conexión a internet**; los planos no se almacenan.

## Uso en la oficina (Windows)

Se instala sin permisos de administrador y sin instalar Java aparte ([ADR-0009](docs/adr/0009-paquete-zip-con-java-firmado.md)).

1. Descargar `SURA-<versión>.zip` desde [Releases](https://github.com/ChiaraMadera/descriptor-parcelas/releases).
2. Clic derecho en el `.zip` → *Extraer todo*.
3. Ejecutar **`Instalar SURA.cmd`** (instala en `%LOCALAPPDATA%\SURA` y crea los accesos directos en el escritorio y el menú Inicio).
4. *(Opcional, solo para DWG)* Instalar [ODA File Converter](https://www.opendesign.com/guestfiles/oda_file_converter) (gratuito). Sin él, Sura lee planos DXF.
5. Abrir **SURA** desde el acceso directo: se inicia en segundo plano y abre la aplicación en el navegador.

- **Actualizar:** repetir la instalación con el `.zip` de la nueva versión.
- **Desinstalar:** ejecutar `Desinstalar SURA.cmd`.
- **Logs:** `C:\Users\<usuario>\.descriptor-parcelas\sura.log`.

## Desarrollo local

### Requisitos previos

- Java 21 o superior y Git.
- *(Opcional, para DWG)* [ODA File Converter](https://www.opendesign.com/guestfiles/oda_file_converter).

### Arranque rápido

```bash
git clone https://github.com/ChiaraMadera/descriptor-parcelas.git
cd descriptor-parcelas
./mvnw spring-boot:run
```

Abrir [http://localhost:8080](http://localhost:8080), subir un plano DWG o DXF, revisar los datos detectados y exportar la descripción.

### Planos DWG

La conversión DWG → DXF usa ODA File Converter ([ADR-0007](docs/adr/0007-dwg-con-oda-file-converter.md)). El sistema lo detecta automáticamente en `C:\Program Files\ODA\ODAFileConverter <versión>\` (Windows) o `/usr/bin/ODAFileConverter` (Linux).

Si está en otra ruta o en Linux sin entorno gráfico (también configurable vía `descriptor.oda.ejecutable` y `descriptor.oda.prefijo` en `application.properties`):

```bash
DESCRIPTOR_ODA_EJECUTABLE=/ruta/al/ODAFileConverter DESCRIPTOR_ODA_PREFIJO="xvfb-run -a" ./mvnw spring-boot:run
```

### Tests y calidad

```bash
./mvnw test            # Tests unitarios e integración (ODA real solo si está instalado)
./mvnw verify          # Tests + ArchUnit + cobertura JaCoCo (mín. 80%) + chequeo de formato
./mvnw spotless:apply  # Formatea el código con palantir-java-format
```

En Linux sin pantalla, para correr el test con ODA real: `ODA_PREFIJO="xvfb-run -a" ./mvnw test`.

## Publicar una versión

```bash
git checkout main && git pull
git tag v0.1.0
git push origin v0.1.0
```

GitHub Actions ejecuta el workflow `Instalador`, arma el `.zip` para Windows y lo publica en Releases. Para probarlo sin publicar versión: *Actions → Instalador → Run workflow*.

## Arquitectura y documentación

- **Stack:** Java 21, Spring Boot 4.2, Apache POI, HTML/CSS/JS, JUnit 5, AssertJ, MockMvc, ArchUnit y Maven ([justificación](docs/05-stack-tecnologico.md)).
- **Documentación completa:** [`docs/`](docs/README.md) (visión, requerimientos, historias de usuario, arquitectura, reglas de negocio, ADRs, convenciones y plan de pruebas).

```text
descriptor-parcelas/
├── docs/                   Documentación y ADRs
├── instalador/             Scripts y recursos del paquete para Windows
├── src/
│   ├── main/
│   │   ├── java/           Arquitectura hexagonal (dominio, aplicacion, infraestructura)
│   │   └── resources/      Configuración y frontend
│   └── test/               Tests y planos de ejemplo
├── pom.xml
├── LICENSE
└── README.md
```

## Roadmap

- [x] **Demo:** lectura de DXF, generación de la descripción y exportación a Word
- [x] **Planos DWG:** conversión automática vía ODA File Converter
- [ ] **v1:** validaciones automáticas, planos con varios lotes e instalador para Windows (en curso)
- [ ] **v2:** verificación de descripciones existentes

Detalle completo en [docs/09-roadmap.md](docs/09-roadmap.md).

## Licencia

Distribuido bajo licencia [MIT](LICENSE).

## Autora

**Chiara Madera**
