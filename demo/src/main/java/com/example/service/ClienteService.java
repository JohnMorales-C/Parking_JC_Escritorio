package com.example.service;

import com.example.dao.ClienteDAO;
import com.example.model.Cliente;

import java.util.List;

/**
 * ClienteService - Capa de servicio para la entidad Cliente.
 * Orquesta la lógica de negocio entre el Controller y el DAO.
 */
public class ClienteService {

    private ClienteDAO dao = new ClienteDAO();

    /**
     * Registra un nuevo cliente.
     *
     * @param cliente Cliente a registrar
     * @return true si la operación fue exitosa
     */
    public boolean registrar(Cliente cliente) { com.example.security.Sesion.exigir();
        validar(cliente);
        return dao.insertar(cliente);
    }

    /**
     * Lista todos los clientes.
     *
     * @return Lista de clientes
     */
    public List<Cliente> listar() { com.example.security.Sesion.exigir();
        return dao.listar();
    }

    /**
     * Actualiza un cliente existente.
     *
     * @param cliente Cliente con datos actualizados
     * @return true si la operación fue exitosa
     */
    public boolean actualizar(Cliente cliente) { com.example.security.Sesion.exigir();
        validar(cliente);
        return dao.actualizar(cliente);
    }

    /**
     * Elimina un cliente.
     *
     * @param idCliente ID del cliente a eliminar
     * @return true si la operación fue exitosa
     */
    public boolean eliminar(int idCliente) { com.example.security.Sesion.exigir();
        return dao.eliminar(idCliente);
    }

    private void validar(Cliente c) {
        c.setNombre(Validacion.texto(c.getNombre(),"Nombre",80,true));
        c.setDocumento(Validacion.texto(c.getDocumento(),"Documento",20,true));
        c.setTelefono(Validacion.texto(c.getTelefono(),"Teléfono",20,false));
        c.setCorreo(Validacion.texto(c.getCorreo(),"Correo",80,false));
        if(!c.getCorreo().isEmpty() && !c.getCorreo().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
            throw new IllegalArgumentException("Escribe un correo válido o deja el campo vacío.");
    }

    /**
     * Obtiene un cliente por ID.
     *
     * @param idCliente ID del cliente
     * @return Cliente encontrado o null
     */
    public Cliente obtener(int idCliente) { com.example.security.Sesion.exigir();
        List<Cliente> clientes = dao.listar();
        return clientes.stream()
                .filter(c -> c.getIdCliente() == idCliente)
                .findFirst()
                .orElse(null);
    }
}
