package fr.td.reservation;

import java.time.LocalDateTime;

import fr.td.inscription.GrimpeurId;

/**
 * Événement : un grimpeur qui avait réservé n'est pas passé au comptoir 30
 * minutes après le début du créneau (G7). Sa place est rendue à l'espace.
 * La policy DefectionALAbsence le transmet à l'agrégat Grimpeur (G9).
 */
public record AbsenceConstatee(CreneauId creneau, GrimpeurId grimpeur, LocalDateTime constateeLe) {
}
