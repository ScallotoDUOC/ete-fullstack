package juegaYa.Pedidos.security;

import jakarta.servlet.http.HttpServletRequest;

/** Lee de la petición HTTP la Sesion que dejó JwtFiltro. Es el único punto donde la API toca el atributo. */
public final class SesionRequest {

    private SesionRequest() { }

    public static Sesion de(HttpServletRequest req) {
        Object s = req.getAttribute(JwtFiltro.ATRIBUTO_SESION);
        if (s instanceof Sesion sesion) return sesion;
        throw new SesionAusenteException();
    }
}
