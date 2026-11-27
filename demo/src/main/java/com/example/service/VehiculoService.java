package com.example.service;

import com.example.dao.VehiculoDAO;
import com.example.model.Vehiculo;

import java.util.List;

/**
 * VehiculoService - Capa de servicio para la entidad Vehículo.
 * Orquesta la lógica de negocio entre el Controller y el DAO.
 */
public class VehiculoService {

    private VehiculoDAO dao = new VehiculoDAO();

    /**
     * Registra un nuevo vehículo.
     *
     * @param vehiculo Vehículo a registrar
     * @return true si la operación fue exitosa
     */
    public boolean registrar(Vehiculo vehiculo) { com.example.security.Sesion.exigir();
        validar(vehiculo,true);
        return dao.insertar(vehiculo);
    }

    /**
     * Lista todos los vehículos.
     *
     * @return Lista de vehículos
     */
    public List<Vehiculo> listar() { com.example.security.Sesion.exigir();
        return dao.listar();
    }

    /**
     * Actualiza un vehículo existente.
     *
     * @param vehiculo Vehículo con datos actualizados
     * @return true si la operación fue exitosa
     */
    public boolean actualizar(Vehiculo vehiculo) { com.example.security.Sesion.exigir();
        validar(vehiculo,false);
        return dao.actualizar(vehiculo);
    }

    /**
     * Elimina un vehículo.
     *
     * @param idVehiculo ID del vehículo a eliminar
     * @return true si la operación fue exitosa
     */
    public boolean eliminar(int idVehiculo) { com.example.security.Sesion.exigir();
        return dao.eliminar(idVehiculo);
    }

    private void validar(Vehiculo v,boolean creando) {
        v.setPlaca(Validacion.texto(v.getPlaca(),"Placa",10,true).toUpperCase(java.util.Locale.ROOT));
        v.setOtraMarca(Validacion.texto(v.getOtraMarca(),"Otra marca",50,false));
        v.setOtroColor(Validacion.texto(v.getOtroColor(),"Otro color",50,false));
        if(v.getIdCliente()<1 || v.getIdTipo()<1 || v.getIdMarca()<1 || v.getIdColor()<1 || (!creando && v.getIdEstado()<1))
            throw new IllegalArgumentException("Selecciona cliente, tipo, marca, color y estado.");
    }
}
