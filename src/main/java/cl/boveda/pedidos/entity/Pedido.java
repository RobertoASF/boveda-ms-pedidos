package cl.boveda.pedidos.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "pedidos")
@Getter
@Setter
@NoArgsConstructor
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "nombre_usuario", nullable = false, length = 30)
    private String nombreUsuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPedido estado = EstadoPedido.PENDIENTE;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_envio", nullable = false, length = 20)
    private MetodoEnvio metodoEnvio;

    @Column(nullable = false, length = 120)
    private String destinatario;

    @Column(nullable = false, length = 20)
    private String telefono;

    @Column(length = 200)
    private String direccion;

    @Column(length = 60)
    private String comuna;

    @Column(length = 60)
    private String region;

    @Column(length = 300)
    private String notas;

    @Column(nullable = false)
    private Integer subtotal;

    @Column(name = "costo_envio", nullable = false)
    private Integer costoEnvio;

    @Column(nullable = false)
    private Integer total;

    @Column(name = "codigo_pago", length = 30)
    private String codigoPago;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_pago")
    private LocalDateTime fechaPago;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<DetallePedido> detalles = new ArrayList<>();

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<HistorialEstado> historial = new ArrayList<>();

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    public void agregarDetalle(DetallePedido detalle) {
        detalle.setPedido(this);
        detalles.add(detalle);
    }

    public void registrarEstado(EstadoPedido nuevo, String autor, String comentario) {
        estado = nuevo;
        HistorialEstado registro = new HistorialEstado();
        registro.setPedido(this);
        registro.setEstado(nuevo);
        registro.setAutor(autor);
        registro.setComentario(comentario);
        registro.setFecha(LocalDateTime.now());
        historial.add(registro);
    }
}
