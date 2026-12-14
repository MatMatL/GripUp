package fr.td.reservation;

/**
 * Domain service (tarifs en vigueur, section 8 ; G6).
 *
 * Combien d'entrées une séance coûte-t-elle ? Inclus pour un abonné ; pour un
 * porteur de carte, 1 entrée pour un créneau et 2 pour un cours collectif.
 *
 * Le calcul a besoin du statut du grimpeur ET du type de séance : il
 * n'appartient ni au Grimpeur (qui ne connaît pas les cours) ni au Creneau
 * (qui ne connaît pas les formules). Sans état.
 */
public class CalculDesEntreesPrevues {
    static final int ENTREES_D_UN_CRENEAU = 1;
    static final int ENTREES_D_UN_COURS = 2;

    public EntreesPrevues entreesPrevues(Statut statut, TypeDeSeance seance) {
        if (statut == null || seance == null)
            throw new IllegalArgumentException("le statut et le type de seance sont obligatoires");
        if (statut == Statut.ABONNE)
            return EntreesPrevues.AUCUNE;
        return switch (seance) {
            case CRENEAU -> new EntreesPrevues(ENTREES_D_UN_CRENEAU);
            case COURS -> new EntreesPrevues(ENTREES_D_UN_COURS);
        };
    }
}
