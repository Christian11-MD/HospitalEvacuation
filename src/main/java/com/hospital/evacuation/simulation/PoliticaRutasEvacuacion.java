package com.hospital.evacuation.simulation;

import com.hospital.evacuation.model.PerfilMovilidad;
import com.hospital.evacuation.model.Persona;
import com.hospital.evacuation.model.TipoConexion;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Define qué conexiones puede utilizar una persona según su movilidad
 * y los recursos materiales y humanos disponibles en el escenario.
 */
public final class PoliticaRutasEvacuacion {
    private PoliticaRutasEvacuacion() {}

    public static Set<TipoConexion> conexionesPermitidas(
            Persona persona,
            ConfiguracionEscenario configuracion,
            int personalMedicoTotal) {
        Objects.requireNonNull(persona, "La persona es obligatoria.");
        Objects.requireNonNull(configuracion, "La configuración es obligatoria.");
        if (personalMedicoTotal < 0) {
            throw new IllegalArgumentException("El personal médico no puede ser negativo.");
        }

        if (persona.getPerfilMovilidad() == PerfilMovilidad.AUTONOMO) {
            return Set.copyOf(EnumSet.allOf(TipoConexion.class));
        }

        EnumSet<TipoConexion> permitidas = EnumSet.noneOf(TipoConexion.class);
        if (configuracion.ascensorHabilitado()) {
            permitidas.add(TipoConexion.ASCENSOR_EVACUACION);
        }

        int personalNecesario;
        boolean equipoDisponible;
        if (persona.getPerfilMovilidad() == PerfilMovilidad.SILLA_RUEDAS) {
            personalNecesario = configuracion.personalPorSilla();
            equipoDisponible = configuracion.cantidadSillasEvacuacion() > 0;
        } else {
            personalNecesario = configuracion.personalPorCamilla();
            equipoDisponible = configuracion.cantidadEquiposCamilla() > 0;
        }

        if (equipoDisponible && personalMedicoTotal >= personalNecesario) {
            permitidas.add(TipoConexion.ESCALERA);
        }

        return Set.copyOf(permitidas);
    }

    /**
     * Si una persona asistida del segundo piso no dispone de ninguna conexión
     * compatible, su destino es la zona segura interna.
     */
    public static boolean debeIrAZonaSegura(
            Persona persona,
            ConfiguracionEscenario configuracion,
            int personalMedicoTotal) {
        Objects.requireNonNull(persona, "La persona es obligatoria.");
        return persona.getPerfilMovilidad().requiereAsistencia()
                && persona.getUbicacion().piso() == 2
                && conexionesPermitidas(persona, configuracion, personalMedicoTotal).isEmpty();
    }
}
