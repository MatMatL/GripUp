package fr.td.reservation;

import java.time.LocalDateTime;

import fr.td.inscription.GrimpeurId;

/**
 * Événement : une absence a été comptée comme défection du grimpeur (G7, G9).
 * Les entrées perdues (G7) sont décomptées par Formules et abonnements.
 */
public record DefectionConstatee(GrimpeurId grimpeur, CreneauId creneau, MotifDeDefection motif,
                                 LocalDateTime date, EntreesPrevues entreesPerdues) {
}
