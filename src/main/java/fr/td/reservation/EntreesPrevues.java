package fr.td.reservation;

/**
 * Value object. Les entrées qu'une séance coûtera à un porteur de carte, et
 * qu'il perd s'il est absent (G7) ou s'il annule tardivement (G8).
 */
public record EntreesPrevues(int nombre) {
    public static final EntreesPrevues AUCUNE = new EntreesPrevues(0);

    public EntreesPrevues {
        if (nombre < 0)
            throw new IllegalArgumentException("le nombre d'entrees prevues ne peut pas etre negatif");
    }
}
