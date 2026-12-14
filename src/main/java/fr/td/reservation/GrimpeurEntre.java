package fr.td.reservation;

import fr.td.inscription.GrimpeurId;

/**
 * Événement : le badge du grimpeur a été scanné au comptoir, il est entré.
 * avecReservation = false : entrée sans réservation (G5). Formules et
 * abonnements en déduit l'entrée à décompter d'une carte (G6).
 */
public record GrimpeurEntre(CreneauId creneau, GrimpeurId grimpeur, boolean avecReservation) {
}
