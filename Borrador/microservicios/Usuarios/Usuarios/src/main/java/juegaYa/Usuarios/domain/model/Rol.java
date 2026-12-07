package juegaYa.Usuarios.domain.model;

/**
 * Rol de un usuario dentro de JuegaYa.
 * CLIENTE: arrienda juegos y deja reseñas. ADMINISTRADOR: gestiona el catálogo, las reservas y el resto del panel.
 * El nombre se guarda como texto en la base y viaja dentro del JWT (claim rol): no renombrar sin migrar.
 */
public enum Rol {
    CLIENTE,
    ADMINISTRADOR
}
