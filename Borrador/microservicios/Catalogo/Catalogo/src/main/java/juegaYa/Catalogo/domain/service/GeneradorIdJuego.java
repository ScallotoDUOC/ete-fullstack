package juegaYa.Catalogo.domain.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/** Genera el id de un juego a partir de su nombre ("Castillo Aventura" -> "castillo-aventura"). */
public final class GeneradorIdJuego {

    private static final Pattern NO_ALFANUMERICO = Pattern.compile("[^a-z0-9]+");
    private static final Pattern GUION_EN_BORDE = Pattern.compile("(^-+|-+$)");
    private static final Pattern MARCAS_DE_ACENTO = Pattern.compile("\\p{M}");

    /**
     * Quita acentos, deja minúsculas y guiones; si el resultado quedó vacío usa "juego". Si el id ya existe agrega
     * un sufijo numérico (-2, -3...) hasta encontrar uno libre.
     * @param yaExiste dice si un id ya está en uso (lo aporta la capa de aplicación consultando la base)
     */
    public String generar(String nombre, Predicate<String> yaExiste) {
        String base = MARCAS_DE_ACENTO.matcher(Normalizer.normalize(nombre == null ? "" : nombre, Normalizer.Form.NFD)).replaceAll("");
        base = NO_ALFANUMERICO.matcher(base.toLowerCase(Locale.ROOT)).replaceAll("-");
        base = GUION_EN_BORDE.matcher(base).replaceAll("");
        if (base.isBlank()) base = "juego";
        String id = base;
        for (int sufijo = 2; yaExiste.test(id); sufijo++) {
            id = base + "-" + sufijo;
        }
        return id;
    }
}
