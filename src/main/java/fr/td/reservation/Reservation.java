package fr.td.reservation;

import java.util.Objects;

/**
 * Entité interne à l'agrégat Grimpeur : une réservation de créneau.
 * Identifiée, dans son agrégat, par le créneau réservé. Jamais exposée hors
 * du package : on ne la modifie qu'en passant par la racine Grimpeur.
 */
class Reservation {
    private final CreneauId creneau;
    private boolean absenceConstatee;

    Reservation(CreneauId creneau) {
        this.creneau = Objects.requireNonNull(creneau);
    }

    CreneauId creneau() {
        return creneau;
    }

    boolean absenceConstatee() {
        return absenceConstatee;
    }

    void constaterAbsence() {
        absenceConstatee = true;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof Reservation reservation && creneau.equals(reservation.creneau);
    }

    @Override
    public int hashCode() {
        return creneau.hashCode();
    }
}
