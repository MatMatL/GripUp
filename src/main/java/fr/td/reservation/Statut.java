package fr.td.reservation;

/**
 * Ce que la Réservation sait de la formule d'un grimpeur, publié par
 * Formules et abonnements : abonné (mensuel ou annuel) ou porteur de carte.
 * Ce n'est pas la Formule elle-même, qui reste dans son contexte.
 */
public enum Statut {
    ABONNE,
    PORTEUR_DE_CARTE
}
