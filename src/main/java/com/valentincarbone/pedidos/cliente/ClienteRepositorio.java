package com.valentincarbone.pedidos.cliente;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteRepositorio {

    private final JdbcClient jdbc;

    public ClienteRepositorio(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Cliente> listar() {
        return jdbc.sql("SELECT id, nombre, telefono, direccion, localidad FROM clientes ORDER BY nombre, id")
                .query(Cliente.class).list();
    }

    public Optional<Cliente> buscar(long id) {
        return jdbc.sql("SELECT id, nombre, telefono, direccion, localidad FROM clientes WHERE id = :id")
                .param("id", id).query(Cliente.class).optional();
    }

    public long insertar(ClienteNuevo c) {
        var clave = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO clientes (nombre, telefono, direccion, localidad)
                VALUES (:nombre, :telefono, :direccion, :localidad)
                """)
                .param("nombre", c.nombre())
                .param("telefono", c.telefono())
                .param("direccion", c.direccion())
                .param("localidad", c.localidad())
                .update(clave, "id");
        return clave.getKeyAs(Long.class);
    }
}
