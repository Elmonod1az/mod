package com.habilidades.core;

import static com.habilidades.core.Category.*;

public enum Skill {
    ESPADAS(COMBATE), HACHAS(COMBATE), ARQUERIA(COMBATE), DEFENSA(COMBATE), CUERPO_A_CUERPO(COMBATE),
    MINERIA(RECOLECCION), EXCAVACION(RECOLECCION), TALA(RECOLECCION), RECOLECCION_NATURAL(RECOLECCION),
    AGRICULTURA_CULTIVOS(AGRICULTURA), GANADERIA(AGRICULTURA), PESCA(AGRICULTURA), HERBORISTERIA(AGRICULTURA),
    RESISTENCIA(SUPERVIVENCIA), VITALIDAD(SUPERVIVENCIA), AGILIDAD(SUPERVIVENCIA),
    FABRICACION(CONOCIMIENTO), ALQUIMIA(CONOCIMIENTO), ENCANTAMIENTO(CONOCIMIENTO),
    EXPLORAR(EXPLORACION);

    public final Category category;

    Skill(Category category) { this.category = category; }

    /** Clave estable usada en guardado, comandos, config e idioma. No renombrar. */
    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    public static Skill byId(String id) {
        for (Skill s : values()) if (s.id().equals(id)) return s;
        return null;
    }
}
