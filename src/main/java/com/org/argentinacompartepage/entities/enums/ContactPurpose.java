package com.org.argentinacompartepage.entities.enums;

/**
 * Why a visitor writes to the foundation. The constant name is what gets stored in the
 * database; {@link #getLabel()} is the text shown to people.
 */
public enum ContactPurpose {
    SERVICIO("Servicios para mi empresa"),
    PROGRAMA_EDIFICA("Programa EDIFICA"),
    SHOWS_CONFERENCIAS("Shows y conferencias");

    private final String label;

    ContactPurpose(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
