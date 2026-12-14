package fr.td.reservation;

import java.time.LocalDateTime;

/** Value object interne à l'agrégat Grimpeur : une défection, datée (G9). */
record Defection(LocalDateTime date, MotifDeDefection motif) {
    Defection {
        if (date == null || motif == null)
            throw new IllegalArgumentException("une defection a une date et un motif");
    }
}
