package juegaYa.Catalogo.security;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Optional;

/** Lee de la petición HTTP la Sesion que dejó JwtFiltro. Es el único punto donde la API toca ese atributo. */
public final class SesionRequest {

    private SesionRequest() { }

    /** La sesión de la petición, o vacío si es una lectura pública sin token (o con un token que no sirvió). */
    public static Optional<Sesion> opcional(HttpServletRequest req) {
        Object s = req.getAttribute(JwtFiltro.ATRIBUTO_SESION);
        return (s instanceof Sesion sesion) ? Optional.of(sesion) : Optional.empty();
    }

    /** Para las rutas que exigen sesión: si no hay, es un 401. */
    public static Sesion de(HttpServletRequest req) {
        return opcional(req).orElseThrow(SesionAusenteException::new);
    }
}
