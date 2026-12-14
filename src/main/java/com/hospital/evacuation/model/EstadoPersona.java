
package com.hospital.evacuation.model;

/**
 * Estados del proceso de evacuación de una persona.
 */
public enum EstadoPersona {

    EN_ESPERA,
    EVACUANDO,
    EN_ZONA_SEGURA,
    EVACUADO,

    /**
     * Estado heredado para compatibilidad temporal
     * con el motor anterior. La asistencia debe
     * representarse mediante PerfilMovilidad.
     */
    @Deprecated
    REQUIERE_ASISTENCIA
}
