// Llamadas a la API de Java. En la demo se usa memoria.js, que tiene las mismas funciones.
async function pedir(metodo, ruta, cuerpo) {
  let respuesta;
  try {
    respuesta = await fetch('api/' + ruta, {
      method: metodo,
      headers: cuerpo ? { 'Content-Type': 'application/json' } : {},
      body: cuerpo ? JSON.stringify(cuerpo) : undefined
    });
  } catch {
    throw new Error('No se pudo conectar con el servidor');
  }
  const datos = await respuesta.json().catch(() => null);
  if (!respuesta.ok) throw new Error(datos?.detail || 'Error ' + respuesta.status);
  return datos;
}

export const api = {
  clientes: () => pedir('GET', 'clientes'),
  crearCliente: c => pedir('POST', 'clientes', c),
  productos: () => pedir('GET', 'productos'),
  crearProducto: p => pedir('POST', 'productos', p),
  ingresarStock: (id, cantidad) => pedir('POST', `productos/${id}/ingresos`, { cantidad }),
  pedidos: estado => pedir('GET', 'pedidos' + (estado ? '?estado=' + estado : '')),
  pedido: id => pedir('GET', 'pedidos/' + id),
  crearPedido: p => pedir('POST', 'pedidos', p),
  cambiarEstado: (id, estado) => pedir('POST', `pedidos/${id}/estado`, { estado }),
  repartos: () => pedir('GET', 'repartos'),
  crearReparto: r => pedir('POST', 'repartos', r),
  reporte: nombre => pedir('GET', 'reportes/' + nombre)
};
