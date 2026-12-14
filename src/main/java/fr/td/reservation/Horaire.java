package fr.td.reservation;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

/** Value object. G2 : un créneau dure 2 heures et commence à une heure fixe. */
public record Horaire(LocalDateTime debut) {
    public static final Duration DUREE = Duration.ofHours(2);
    private static final Set<Integer> HEURES_FIXES = Set.of(10, 12, 14, 16, 18, 20);

    public Horaire {
        if (debut == null)
            throw new IllegalArgumentException("le debut du creneau est obligatoire");
        if (!HEURES_FIXES.contains(debut.getHour())
                || debut.getMinute() != 0
                || debut.getSecond() != 0
                || debut.getNano() != 0)
            throw new IllegalArgumentException("G2 : le creneau doit commencer a une heure fixe");
    }

    public LocalDateTime fin() {
        return debut.plus(DUREE);
    }

    public boolean estCommence(LocalDateTime maintenant) {
        return !maintenant.isBefore(debut);
    }

    public boolean estTermine(LocalDateTime maintenant) {
        return !maintenant.isBefore(fin());
    }
}
