package fr.td.reservation;

import fr.td.inscription.GrimpeurId;

/** Événement : une place du créneau est retenue pour un grimpeur (G2 respectée). */
public record PlaceRetenue(CreneauId creneau, GrimpeurId grimpeur, int placesRestantes) {
}
