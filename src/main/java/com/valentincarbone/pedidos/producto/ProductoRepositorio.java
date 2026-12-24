package com.valentincarbone.pedidos.producto;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ProductoRepositorio {

    private final JdbcClient jdbc;

    public ProductoRepositorio(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Producto> listar() {
        return jdbc.sql("SELECT id, codigo, nombre, precio, stock FROM productos ORDER BY nombre, id")
                .query(Producto.class).list();
    }

    public Optional<Producto> buscar(long id) {
        return jdbc.sql("SELECT id, codigo, nombre, precio, stock FROM productos WHERE id = :id")
                .param("id", id).query(Producto.class).optional();
    }

    public long insertar(ProductoNuevo p) {
        var clave = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO productos (codigo, nombre, precio, stock)
                VALUES (:codigo, :nombre, :precio, :stock)
                """)
                .param("codigo", p.codigo())
                .param("nombre", p.nombre())
                .param("precio", p.precio())
                .param("stock", p.stock())
                .update(clave, "id");
        return clave.getKeyAs(Long.class);
    }

    /**
     * Descuenta solo si alcanza, en una única sentencia. Así, dos pedidos simultáneos
     * no pueden vender la misma unidad. Devuelve false si no había stock suficiente.
     */
    public boolean descontarStock(long id, int cantidad) {
        return jdbc.sql("UPDATE productos SET stock = stock - :cantidad WHERE id = :id AND stock >= :cantidad")
                .param("id", id).param("cantidad", cantidad).update() == 1;
    }

    public boolean sumarStock(long id, int cantidad) {
        return jdbc.sql("UPDATE productos SET stock = stock + :cantidad WHERE id = :id")
                .param("id", id).param("cantidad", cantidad).update() == 1;
    }
}
