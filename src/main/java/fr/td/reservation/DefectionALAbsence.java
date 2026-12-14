package fr.td.reservation;

/**
 * POLICY : « Quand une absence est constatée sur un créneau, alors la compter
 * comme défection du grimpeur » (G7 → G9).
 *
 * Elle relie l'agrégat Creneau (qui constate) à l'agrégat Grimpeur (qui décide
 * du blocage). Elle ne vérifie aucune règle : c'est Grimpeur qui décide.
 */
public class DefectionALAbsence {
    public DefectionConstatee quand(AbsenceConstatee evenement, Grimpeur grimpeur) {
        return grimpeur.constaterAbsence(evenement.creneau(), evenement.constateeLe());
    }
}
