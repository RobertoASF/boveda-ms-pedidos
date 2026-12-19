package cl.boveda.pedidos.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cl.boveda.pedidos.entity.EstadoPedido;
import cl.boveda.pedidos.entity.Pedido;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findByUsuarioIdOrderByIdDesc(Long usuarioId);

    List<Pedido> findAllByOrderByIdDesc();

    List<Pedido> findByEstadoOrderByIdDesc(EstadoPedido estado);

    @Query("select p.estado as estado, count(p) as cantidad, coalesce(sum(p.total), 0) as monto "
        + "from Pedido p group by p.estado")
    List<ResumenEstado> resumenPorEstado();

    interface ResumenEstado {
        EstadoPedido getEstado();

        Long getCantidad();

        Long getMonto();
    }
}
