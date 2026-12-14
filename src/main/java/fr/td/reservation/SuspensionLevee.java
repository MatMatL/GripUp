package fr.td.reservation;

import fr.td.inscription.GrimpeurId;

/** Événement : l'abonné a régularisé son prélèvement, il peut de nouveau réserver (G17). */
public record SuspensionLevee(GrimpeurId grimpeur) {
}
