package com.chiaramadera.descriptorparcelas.infraestructura.dxf;

import com.chiaramadera.descriptorparcelas.aplicacion.puertos.LectorDePlano;
import com.chiaramadera.descriptorparcelas.aplicacion.puertos.PlanoInvalidoException;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Dibujo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Punto;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Segmento;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Simbolo;
import com.chiaramadera.descriptorparcelas.dominio.dibujo.Texto;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * Lee un DXF ASCII y lo traduce a un {@link Dibujo}.
 *
 * <p>Entidades del espacio modelo que se leen: {@code LINE}, {@code LWPOLYLINE}, {@code POLYLINE} (con sus
 * {@code VERTEX}), {@code TEXT}, {@code MTEXT} e {@code INSERT}. Las demás se ignoran. Lo que está en el espacio papel
 * (las hojas de impresión) también se ignora. Los tramos curvos de las polilíneas se toman como rectos, con un aviso.
 *
 * <p>{@code LINE} y {@code MTEXT} guardan coordenadas globales; las polilíneas 2D, {@code TEXT} e {@code INSERT}
 * guardan coordenadas del objeto, que se convierten con {@link Ocs}.
 */
public class LectorDePlanoDxf implements LectorDePlano {

    /** Tamaño máximo por defecto: el mismo límite que la API pone a la subida de archivos. */
    public static final int TAMANO_MAXIMO_POR_DEFECTO = 20 * 1024 * 1024;

    private static final String EXTENSION = ".dxf";
    private static final String CAPA_POR_DEFECTO = "0";

    // Códigos de grupo del formato DXF
    private static final int TIPO = 0;
    private static final int TEXTO_PRINCIPAL = 1;
    private static final int NOMBRE = 2;
    private static final int TEXTO_ADICIONAL = 3;
    private static final int CAPA = 8;
    private static final int X = 10;
    private static final int X_SECUNDARIA = 11;
    private static final int Y = 20;
    private static final int Y_SECUNDARIA = 21;
    private static final int Z = 30;
    private static final int Z_SECUNDARIA = 31;
    private static final int ELEVACION = 38;
    private static final int ALTURA = 40;
    private static final int CURVATURA = 42;
    private static final int ESPACIO_PAPEL = 67;
    private static final int BANDERAS = 70;
    private static final int ALINEACION_HORIZONTAL = 72;
    private static final int ALINEACION_VERTICAL = 73;
    private static final int EXTRUSION_X = 210;
    private static final int EXTRUSION_Y = 220;
    private static final int EXTRUSION_Z = 230;

    // Banderas de polilínea (código 70)
    private static final int CERRADA = 1;
    private static final int POLILINEA_3D = 8;
    private static final int MALLA = 16 | 64;

    private final int tamanoMaximoBytes;

    public LectorDePlanoDxf() {
        this(TAMANO_MAXIMO_POR_DEFECTO);
    }

    /** @throws IllegalArgumentException si el tamaño máximo no es positivo */
    public LectorDePlanoDxf(int tamanoMaximoBytes) {
        if (tamanoMaximoBytes <= 0) {
            throw new IllegalArgumentException("El tamaño máximo tiene que ser positivo: " + tamanoMaximoBytes);
        }
        this.tamanoMaximoBytes = tamanoMaximoBytes;
    }

    @Override
    public boolean soporta(String nombreArchivo) {
        return nombreArchivo.toLowerCase(Locale.ROOT).endsWith(EXTENSION);
    }

    @Override
    public Dibujo leer(InputStream archivo) {
        List<ParDxf> pares = LectorParesDxf.leer(leerBytes(archivo));
        int inicio = inicioDeEntidades(pares);
        try {
            return new Traductor(pares).traducir(inicio);
        } catch (IllegalArgumentException e) {
            // Red de seguridad: el dominio rechazó un dato (por ejemplo, una coordenada que desbordó al convertirla)
            throw new PlanoInvalidoException("El archivo DXF tiene coordenadas fuera de rango.", e);
        }
    }

    /**
     * Lee hasta el límite y, si lo alcanzó justo, prueba leer un byte más para saber si el archivo sigue. No carga en
     * memoria más que el límite, y no suma 1 al límite (con {@code Integer.MAX_VALUE} desbordaría).
     */
    private byte[] leerBytes(InputStream archivo) {
        try {
            byte[] contenido = archivo.readNBytes(tamanoMaximoBytes);
            if (contenido.length == tamanoMaximoBytes && archivo.read() != -1) {
                throw new PlanoInvalidoException(
                        "El archivo supera el tamaño máximo de %d MB.".formatted(tamanoMaximoBytes / (1024 * 1024)));
            }
            return contenido;
        } catch (IOException e) {
            throw new PlanoInvalidoException("No se pudo leer el archivo.", e);
        }
    }

    /** Posición del primer par dentro de la sección ENTITIES. */
    private static int inicioDeEntidades(List<ParDxf> pares) {
        for (int i = 0; i + 1 < pares.size(); i++) {
            if (pares.get(i).es(TIPO, "SECTION") && pares.get(i + 1).es(NOMBRE, "ENTITIES")) {
                return i + 2;
            }
        }
        throw new PlanoInvalidoException("El archivo no es un DXF válido: no tiene la sección de entidades.");
    }

    /** Recorre la sección ENTITIES una vez y acumula lo que encuentra. */
    private static final class Traductor {

        private final List<ParDxf> pares;
        private final List<Segmento> segmentos = new ArrayList<>();
        private final List<Texto> textos = new ArrayList<>();
        private final List<Simbolo> simbolos = new ArrayList<>();
        private int polilineasConCurvas;

        Traductor(List<ParDxf> pares) {
            this.pares = pares;
        }

        Dibujo traducir(int inicio) {
            int i = inicio;
            while (i < pares.size() && !pares.get(i).es(TIPO, "ENDSEC")) {
                int fin = finDeEntidad(i);
                List<ParDxf> entidad = pares.subList(i, fin);
                if (enEspacioModelo(entidad)) {
                    i = procesar(entidad, fin);
                } else {
                    i = fin;
                }
            }
            return new Dibujo(segmentos, textos, simbolos, avisos());
        }

        /** Procesa una entidad y devuelve dónde sigue la próxima (una POLYLINE consume sus VERTEX). */
        private int procesar(List<ParDxf> entidad, int fin) {
            switch (entidad.getFirst().valor()) {
                case "LINE" -> leerLinea(entidad);
                case "LWPOLYLINE" -> leerPolilineaLigera(entidad);
                case "POLYLINE" -> {
                    return leerPolilineaClasica(entidad, fin);
                }
                case "TEXT" -> leerTexto(entidad);
                case "MTEXT" -> leerMtext(entidad);
                case "INSERT" -> leerInsercion(entidad);
                default -> {
                    // entidad que el sistema no necesita
                }
            }
            return fin;
        }

        private void leerLinea(List<ParDxf> entidad) {
            Punto inicio = new Punto(numero(entidad, X), numero(entidad, Y));
            Punto fin = new Punto(numero(entidad, X_SECUNDARIA), numero(entidad, Y_SECUNDARIA));
            segmentos.add(new Segmento(inicio, fin, capa(entidad)));
        }

        /**
         * LWPOLYLINE: los vértices son pares 10/20 repetidos dentro de la misma entidad, en coordenadas del objeto y
         * a la altura de la elevación (38).
         */
        private void leerPolilineaLigera(List<ParDxf> entidad) {
            Ocs ocs = ocs(entidad);
            double elevacion = numeroOpcional(entidad, ELEVACION, 0);
            List<Punto> vertices = new ArrayList<>();
            @Nullable Double xPendiente = null;
            boolean tieneCurvas = false;
            for (ParDxf par : entidad) {
                switch (par.codigo()) {
                    case X -> {
                        if (xPendiente != null) {
                            throw entidadIncompleta(entidad);
                        }
                        xPendiente = par.comoNumero();
                    }
                    case Y -> {
                        if (xPendiente == null) {
                            throw entidadIncompleta(entidad);
                        }
                        vertices.add(ocs.aGlobal(xPendiente, par.comoNumero(), elevacion));
                        xPendiente = null;
                    }
                    case CURVATURA -> tieneCurvas |= par.comoNumero() != 0;
                    default -> {
                        // otros datos de la polilínea (ancho, elevación)
                    }
                }
            }
            if (xPendiente != null) {
                throw entidadIncompleta(entidad);
            }
            if (tieneCurvas) {
                polilineasConCurvas++;
            }
            agregarPolilinea(vertices, (banderas(entidad) & CERRADA) != 0, capa(entidad));
        }

        /** POLYLINE: los vértices son entidades VERTEX que la siguen, hasta SEQEND. */
        private int leerPolilineaClasica(List<ParDxf> cabecera, int finCabecera) {
            int banderas = banderas(cabecera);
            if ((banderas & MALLA) != 0) {
                return saltearVertices(finCabecera); // las mallas se ignoran sin interpretar sus vértices
            }
            // Las polilíneas 3D están en coordenadas globales; las 2D, en las del objeto, a la altura de la cabecera
            boolean es3d = (banderas & POLILINEA_3D) != 0;
            Ocs ocs = es3d ? Ocs.GLOBAL : ocs(cabecera);
            double elevacion = es3d ? 0 : numeroOpcional(cabecera, Z, 0);
            List<Punto> vertices = new ArrayList<>();
            boolean tieneCurvas = false;
            int i = finCabecera;
            while (i < pares.size() && pares.get(i).es(TIPO, "VERTEX")) {
                int fin = finDeEntidad(i);
                List<ParDxf> vertice = pares.subList(i, fin);
                vertices.add(ocs.aGlobal(numero(vertice, X), numero(vertice, Y), elevacion));
                tieneCurvas |= numeroOpcional(vertice, CURVATURA, 0) != 0;
                i = fin;
            }
            if (i < pares.size() && pares.get(i).es(TIPO, "SEQEND")) {
                i = finDeEntidad(i);
            }
            if (tieneCurvas) {
                polilineasConCurvas++;
            }
            agregarPolilinea(vertices, (banderas & CERRADA) != 0, capa(cabecera));
            return i;
        }

        /** Avanza sobre los VERTEX y el SEQEND de una polilínea sin leerlos. */
        private int saltearVertices(int desde) {
            int i = desde;
            while (i < pares.size() && pares.get(i).es(TIPO, "VERTEX")) {
                i = finDeEntidad(i);
            }
            if (i < pares.size() && pares.get(i).es(TIPO, "SEQEND")) {
                i = finDeEntidad(i);
            }
            return i;
        }

        private void agregarPolilinea(List<Punto> vertices, boolean cerrada, String capa) {
            for (int i = 0; i + 1 < vertices.size(); i++) {
                segmentos.add(new Segmento(vertices.get(i), vertices.get(i + 1), capa));
            }
            if (cerrada && vertices.size() > 2) {
                segmentos.add(new Segmento(vertices.getLast(), vertices.getFirst(), capa));
            }
        }

        /** TEXT: si está alineado (72 o 73 distintos de 0), la posición real es el punto de alineación 11/21. */
        private void leerTexto(List<ParDxf> entidad) {
            String contenido = TextoDxf.limpiarTexto(texto(entidad, TEXTO_PRINCIPAL));
            boolean alineado = numeroOpcional(entidad, ALINEACION_HORIZONTAL, 0) != 0
                    || numeroOpcional(entidad, ALINEACION_VERTICAL, 0) != 0;
            Ocs ocs = ocs(entidad);
            Punto posicion = alineado && tiene(entidad, X_SECUNDARIA)
                    ? ocs.aGlobal(
                            numero(entidad, X_SECUNDARIA),
                            numero(entidad, Y_SECUNDARIA),
                            numeroOpcional(entidad, Z_SECUNDARIA, 0))
                    : ocs.aGlobal(numero(entidad, X), numero(entidad, Y), numeroOpcional(entidad, Z, 0));
            agregarTexto(contenido, posicion, numeroOpcional(entidad, ALTURA, 1), capa(entidad));
        }

        /**
         * MTEXT: el contenido largo viene partido en varios códigos 3 y termina en el código 1. Su posición ya está en
         * coordenadas globales.
         */
        private void leerMtext(List<ParDxf> entidad) {
            StringBuilder crudo = new StringBuilder();
            for (ParDxf par : entidad) {
                if (par.codigo() == TEXTO_ADICIONAL) {
                    crudo.append(par.valor());
                }
            }
            crudo.append(texto(entidad, TEXTO_PRINCIPAL));
            Punto posicion = new Punto(numero(entidad, X), numero(entidad, Y));
            agregarTexto(
                    TextoDxf.limpiarMtext(crudo.toString()),
                    posicion,
                    numeroOpcional(entidad, ALTURA, 1),
                    capa(entidad));
        }

        private void agregarTexto(String contenido, Punto posicion, double altura, String capa) {
            if (!contenido.isBlank()) {
                textos.add(new Texto(contenido.strip(), posicion, altura, capa));
            }
        }

        private void leerInsercion(List<ParDxf> entidad) {
            Punto posicion =
                    ocs(entidad).aGlobal(numero(entidad, X), numero(entidad, Y), numeroOpcional(entidad, Z, 0));
            simbolos.add(new Simbolo(texto(entidad, NOMBRE), posicion, capa(entidad)));
        }

        private List<String> avisos() {
            if (polilineasConCurvas == 0) {
                return List.of();
            }
            return List.of("Hay %d polilíneas con tramos curvos: se tomaron como tramos rectos."
                    .formatted(polilineasConCurvas));
        }

        private int finDeEntidad(int inicio) {
            int i = inicio + 1;
            while (i < pares.size() && pares.get(i).codigo() != TIPO) {
                i++;
            }
            return i;
        }

        private static boolean enEspacioModelo(List<ParDxf> entidad) {
            return numeroOpcional(entidad, ESPACIO_PAPEL, 0) == 0;
        }

        private static Ocs ocs(List<ParDxf> entidad) {
            return Ocs.deExtrusion(
                    numeroOpcional(entidad, EXTRUSION_X, 0),
                    numeroOpcional(entidad, EXTRUSION_Y, 0),
                    numeroOpcional(entidad, EXTRUSION_Z, 1));
        }

        private static PlanoInvalidoException entidadIncompleta(List<ParDxf> entidad) {
            return new PlanoInvalidoException("El archivo DXF tiene una entidad %s incompleta."
                    .formatted(entidad.getFirst().valor()));
        }

        private static String capa(List<ParDxf> entidad) {
            String capa = textoOpcional(entidad, CAPA);
            return capa == null ? CAPA_POR_DEFECTO : capa;
        }

        private static int banderas(List<ParDxf> entidad) {
            return (int) numeroOpcional(entidad, BANDERAS, 0);
        }

        private static boolean tiene(List<ParDxf> entidad, int codigo) {
            return textoOpcional(entidad, codigo) != null;
        }

        private static String texto(List<ParDxf> entidad, int codigo) {
            String valor = textoOpcional(entidad, codigo);
            return valor == null ? "" : valor;
        }

        private static double numero(List<ParDxf> entidad, int codigo) {
            String valor = textoOpcional(entidad, codigo);
            if (valor == null) {
                throw entidadIncompleta(entidad);
            }
            return ParDxf.numero(valor);
        }

        private static double numeroOpcional(List<ParDxf> entidad, int codigo, double siFalta) {
            String valor = textoOpcional(entidad, codigo);
            return valor == null ? siFalta : ParDxf.numero(valor);
        }

        private static @Nullable String textoOpcional(List<ParDxf> entidad, int codigo) {
            for (ParDxf par : entidad) {
                if (par.codigo() == codigo) {
                    return par.valor();
                }
            }
            return null;
        }
    }
}
