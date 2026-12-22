package com.habilidades.core;

public enum Category {
    COMBATE, RECOLECCION, AGRICULTURA, SUPERVIVENCIA, CONOCIMIENTO, EXPLORACION;

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
}
