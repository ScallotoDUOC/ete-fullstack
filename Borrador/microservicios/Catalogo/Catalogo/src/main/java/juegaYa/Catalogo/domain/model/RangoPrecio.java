package juegaYa.Catalogo.domain.model;

/** Filtro de precio de jornada. Los dos límites son opcionales: null significa "sin límite por ese lado". */
public record RangoPrecio(Integer minimo, Integer maximo) {

    public boolean contiene(int precio) {
        if (minimo != null && precio < minimo) return false;
        return maximo == null || precio <= maximo;
    }
}
