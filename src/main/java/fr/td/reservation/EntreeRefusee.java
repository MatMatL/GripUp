package fr.td.reservation;

/** Levée quand le comptoir ne peut pas faire entrer un grimpeur (G5 : espace complet). */
public class EntreeRefusee extends RuntimeException {
    public EntreeRefusee(String message) {
        super(message);
    }
}
