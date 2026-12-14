package fr.td.reservation;

import java.time.LocalDateTime;

/**
 * Identifiant d'un créneau : une salle, un espace, un horaire (G2).
 * C'est par lui seul que l'agrégat Grimpeur connaît l'agrégat Creneau.
 */
public record CreneauId(Salle salle, Espace espace, Horaire horaire) {
    public CreneauId {
        if (salle == null)
            throw new IllegalArgumentException("la salle est obligatoire");
        if (espace == null)
            throw new IllegalArgumentException("l'espace est obligatoire");
        if (horaire == null)
            throw new IllegalArgumentException("l'horaire est obligatoire");
    }

    public static CreneauId de(Salle salle, Espace espace, LocalDateTime debut) {
        return new CreneauId(salle, espace, new Horaire(debut));
    }

    public LocalDateTime debut() {
        return horaire.debut();
    }
}
