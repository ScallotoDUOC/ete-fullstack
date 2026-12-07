package juegaYa.Usuarios.application.comando;

/** Datos que el dueño de la cuenta puede cambiar. El RUT solo se fija si la cuenta aún no tiene uno. */
public record CambioPerfil(String nombre, String telefono, String direccion, String rut) { }
