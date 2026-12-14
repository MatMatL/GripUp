package fr.td.reservation;

import fr.td.inscription.GrimpeurId;

/** Événement : une place retenue est rendue au créneau (annulation, suspension). */
public record PlaceLiberee(CreneauId creneau, GrimpeurId grimpeur) {
}
