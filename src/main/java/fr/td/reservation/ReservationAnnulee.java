package fr.td.reservation;

import fr.td.inscription.GrimpeurId;

/**
 * Événement : un grimpeur a annulé une réservation de créneau.
 * tardive = annulée moins de 24 h avant le début (G8) : c'est une défection
 * (G9), et le porteur de carte perd les entrées prévues, que Formules et
 * abonnements décompte.
 */
public record ReservationAnnulee(GrimpeurId grimpeur, CreneauId creneau, boolean tardive,
                                 EntreesPrevues entreesPerdues) {
}
