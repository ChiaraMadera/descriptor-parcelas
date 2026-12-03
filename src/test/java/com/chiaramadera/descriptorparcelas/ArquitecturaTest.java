package com.chiaramadera.descriptorparcelas;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Reglas de la arquitectura hexagonal (ADR-0006). Si una clase rompe una regla, el build falla.
 *
 * <pre>
 * infraestructura ──► aplicacion ──► dominio
 * </pre>
 */
@AnalyzeClasses(packages = "com.chiaramadera.descriptorparcelas", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaTest {

    private static final String DOMINIO = "..descriptorparcelas.dominio..";
    private static final String APLICACION = "..descriptorparcelas.aplicacion..";
    private static final String INFRAESTRUCTURA = "..descriptorparcelas.infraestructura..";
    private static final String WEB = "..descriptorparcelas.infraestructura.web..";
    private static final String[] FRAMEWORKS_Y_FORMATOS = {
        "org.springframework..", "jakarta..", "org.apache.poi..", "org.apache.pdfbox.."
    };

    @ArchTest
    static final ArchRule elDominioNoDependeDeFrameworksNiFormatos = noClasses()
            .that()
            .resideInAPackage(DOMINIO)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(FRAMEWORKS_Y_FORMATOS)
            .because("el dominio tiene que poder probarse y reutilizarse sin frameworks ni formatos de archivo");

    @ArchTest
    static final ArchRule elDominioNoDependeDeLasOtrasCapas = noClasses()
            .that()
            .resideInAPackage(DOMINIO)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(APLICACION, INFRAESTRUCTURA)
            .because("las dependencias apuntan siempre hacia el dominio");

    @ArchTest
    static final ArchRule laAplicacionNoDependeDeFrameworksNiFormatos = noClasses()
            .that()
            .resideInAPackage(APLICACION)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(FRAMEWORKS_Y_FORMATOS)
            .because("la aplicación orquesta casos de uso en Java puro, sin acoplarse a Spring ni a formatos");

    @ArchTest
    static final ArchRule laAplicacionNoDependeDeLaInfraestructura = noClasses()
            .that()
            .resideInAPackage(APLICACION)
            .should()
            .dependOnClassesThat()
            .resideInAPackage(INFRAESTRUCTURA)
            .because("la aplicación usa la infraestructura solo a través de los puertos");

    @ArchTest
    static final ArchRule laWebNoDependeDeLosAdaptadoresDeArchivo = noClasses()
            .that()
            .resideInAPackage(WEB)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(
                    "..descriptorparcelas.infraestructura.dxf..",
                    "..descriptorparcelas.infraestructura.dwg..",
                    "..descriptorparcelas.infraestructura.docx..")
            .because("la web es un adaptador de entrada y habla con la aplicación, no con otros adaptadores");
}
