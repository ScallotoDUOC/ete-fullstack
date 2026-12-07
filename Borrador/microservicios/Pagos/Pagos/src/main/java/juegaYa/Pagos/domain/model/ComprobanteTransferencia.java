package juegaYa.Pagos.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Comprobante de una transferencia (tabla comprobante_transferencia). Solo datos; ver CicloVidaPago para las reglas. */
@Entity
@Table(name = "comprobante_transferencia")
public class ComprobanteTransferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pago_id")
    private int pagoId;

    @Column(length = 80)
    private String banco;

    @Column(name = "numero_operacion", length = 80)
    private String numeroOperacion;

    @Column(name = "archivo_url", length = 500)
    private String archivoUrl;

    private boolean verificado;

    protected ComprobanteTransferencia() {
        // requerido por JPA
    }

    public ComprobanteTransferencia(String banco, String numeroOperacion, String archivoUrl) {
        this.banco = banco;
        this.numeroOperacion = numeroOperacion;
        this.archivoUrl = archivoUrl;
    }

    public Long getId() { return id; }
    public int getPagoId() { return pagoId; }
    public void setPagoId(int pagoId) { this.pagoId = pagoId; }
    public String getBanco() { return banco; }
    public void setBanco(String banco) { this.banco = banco; }
    public String getNumeroOperacion() { return numeroOperacion; }
    public void setNumeroOperacion(String numeroOperacion) { this.numeroOperacion = numeroOperacion; }
    public String getArchivoUrl() { return archivoUrl; }
    public void setArchivoUrl(String archivoUrl) { this.archivoUrl = archivoUrl; }
    public boolean isVerificado() { return verificado; }
    public void setVerificado(boolean verificado) { this.verificado = verificado; }
}
