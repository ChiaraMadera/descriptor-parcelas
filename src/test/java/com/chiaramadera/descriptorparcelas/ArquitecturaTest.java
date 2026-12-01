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

    @ArchTest
    static final ArchRule elDominioNoDependeDeFrameworksNiFormatos = noClasses()
            .that()
            .resideInAPackage(DOMINIO)
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage("org.springframework..", "jakarta..", "org.apache.poi..", "org.apache.pdfbox..")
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
    static final ArchRule laAplicacionNoDependeDeLaInfraestructura = noClasses()
            .that()
            .resideInAPackage(APLICACION)
            .should()
            .dependOnClassesThat()
            .resideInAPackage(INFRAESTRUCTURA)
            .allowEmptyShould(true)
            .because("la aplicación usa la infraestructura solo a través de los puertos");
}
