# 03 — Requerimientos no funcionales

Organizados según las características de calidad de ISO/IEC 25010.

| ID | Característica | Requerimiento | Cómo se verifica |
|----|----------------|---------------|------------------|
| RNF-01 | Exactitud funcional | Las medidas se muestran con 2 decimales y los ángulos al segundo. Los ángulos se guardan como segundos enteros, para que sumar muchos no acumule error | Tests unitarios con planos de ejemplo |
| RNF-02 | Exactitud funcional | Con un plano bien dibujado, las medidas calculadas coinciden con las escritas en el plano (± 0.01 m) y los ángulos (± 1”) | Tests de integración |
| RNF-03 | Eficiencia | Un plano de hasta 100 vértices y 10 MB se analiza en menos de 3 segundos en una PC de oficina | Test de rendimiento |
| RNF-04 | Usabilidad | Interfaz en español, una sola pantalla, sin términos técnicos. Una persona sin capacitación genera su primera descripción en menos de 5 minutos | Prueba con la secretaria |
| RNF-05 | Usabilidad | Los mensajes de error dicen qué pasó y qué hacer (por ejemplo, cómo exportar a DXF) | Revisión de mensajes |
| RNF-06 | Seguridad / Privacidad | Los planos se procesan en memoria y no se guardan en disco ni se envían a terceros | Revisión de código |
| RNF-07 | Portabilidad | Funciona sin internet y se instala con un instalador que incluye Java (la oficina no instala nada aparte) | Instalación en una PC limpia |
| RNF-08 | Portabilidad | Funciona en Windows 10/11; el desarrollo se hace en Linux | Pruebas en ambos sistemas |
| RNF-09 | Compatibilidad | Lee DXF ASCII de AutoCAD 2000 a 2018 | Tests con archivos de distintas versiones |
| RNF-10 | Compatibilidad | El .docx generado abre correctamente en Microsoft Word y LibreOffice | Prueba manual |
| RNF-11 | Fiabilidad | Un archivo dañado o inesperado nunca cierra la aplicación: devuelve un mensaje de error | Tests con archivos inválidos |
| RNF-12 | Mantenibilidad | Cobertura de tests de al menos 80 % en los módulos de cálculo, lectura de DXF y generación | Reporte de JaCoCo |
| RNF-13 | Mantenibilidad | Agregar un formato de entrada nuevo no requiere modificar los módulos existentes | Arquitectura hexagonal: un adaptador nuevo que implementa el puerto `LectorDePlano` (ADR-0006) |
| RNF-14 | Mantenibilidad | La plantilla de redacción y las tolerancias se configuran sin recompilar | Archivos de configuración |
| RNF-15 | Documentación | El repositorio tiene README con instalación, uso y capturas; esta carpeta `docs/` se mantiene actualizada | Revisión en cada entrega |
| RNF-16 | Privacidad (repositorio) | El repositorio público no contiene planos ni datos de clientes: los archivos de prueba están anonimizados | Revisión antes de publicar |
