package fr.td.reservation;

import java.util.List;

import fr.td.inscription.GrimpeurId;

/**
 * Événement : l'abonnement du grimpeur est suspendu (G17). Ses réservations à
 * venir sont annulées, sans compter comme défection (H4) : les créneaux
 * concernés doivent libérer leur place.
 */
public record GrimpeurSuspendu(GrimpeurId grimpeur, List<CreneauId> reservationsAnnulees) {
    public GrimpeurSuspendu {
        reservationsAnnulees = List.copyOf(reservationsAnnulees);
    }
}
