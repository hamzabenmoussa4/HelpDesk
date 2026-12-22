package com.isga.backend_helpdesk.shared.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

/**
 * Étape modèle : énumère les rôles autorisés dans le diagramme de classes.
 * Une valeur contrôlée évite d'enregistrer des rôles écrits différemment.
 */
public enum RoleUtilisateur {
    DEMANDEUR,
    TECHNICIEN,
    ADMINISTRATEUR;

    /** Conserve la valeur historique en base et expose le nouveau nom dans l’API. */
    @JsonValue
    public String libelleApi() {
        return this == DEMANDEUR ? "UTILISATEUR" : name();
    }

    @JsonCreator
    public static RoleUtilisateur depuis(String valeur) {
        if (valeur == null) return null;
        String role = valeur.trim().toUpperCase(Locale.ROOT);
        return valueOf(role.equals("UTILISATEUR") ? "DEMANDEUR" : role);
    }
}
