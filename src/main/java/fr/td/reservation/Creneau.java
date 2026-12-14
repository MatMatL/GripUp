package fr.td.reservation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import fr.td.inscription.GrimpeurId;

/**
 * SECOND AGRÉGAT du core (Réservation et fréquentation). Racine : Creneau.
 *
 * Un créneau de 2 heures dans un espace d'une salle (G2), vu par le comptoir :
 * les places retenues, les grimpeurs entrés.
 *
 * Invariants protégés :
 *   G2 : au plus 60 grimpeurs par espace et par créneau, participants aux cours compris ;
 *   G5 : on entre sans réservation seulement s'il reste de la place ;
 *   G7 : un grimpeur qui a réservé et n'est pas passé 30 minutes après le début est absent,
 *        une seule fois, et pas avant.
 * H7 : « complet » se compte en places occupées = places des cours + réservations non
 *      absentes + entrées sans réservation. Avant le constat des absences, la place d'un
 *      grimpeur qui a réservé lui reste due ; après, elle est rendue à l'espace.
 */
public class Creneau {
    /** G2 */
    public static final int CAPACITE = 60;

    private final CreneauId id;
    private final int placesDesCours;
    private final Set<GrimpeurId> reservations = new LinkedHashSet<>();
    private final Set<GrimpeurId> presents = new LinkedHashSet<>();
    private boolean absencesConstatees;

    /**
     * @param placesDesCours les places des cours programmés sur ce créneau et cet espace
     *                       (G2 : elles comptent dans les 60), publiées par Cours collectifs
     */
    public Creneau(CreneauId id, int placesDesCours) {
        if (id == null)
            throw new IllegalArgumentException("l'identifiant du creneau est obligatoire");
        if (placesDesCours < 0 || placesDesCours > CAPACITE)
            throw new IllegalArgumentException("G2 : les places des cours sont comprises entre 0 et 60");
        this.id = id;
        this.placesDesCours = placesDesCours;
    }

    public CreneauId id() {
        return id;
    }

    public int placesLibres() {
        Set<GrimpeurId> occupants = new LinkedHashSet<>(reservations);
        occupants.addAll(presents);
        return CAPACITE - placesDesCours - occupants.size();
    }

    public int presents() {
        return presents.size();
    }

    // ----------------------------------------------------------------- commandes

    /** Commande « Retenir une place » (G2) : produit PlaceRetenue, ou refuse si l'espace est complet. */
    public PlaceRetenue retenirPlace(GrimpeurId grimpeur, LocalDateTime maintenant) {
        exiger(grimpeur, maintenant);
        if (id.horaire().estCommence(maintenant))
            throw new ReservationRefusee("on ne retient pas de place sur un creneau deja commence");
        if (reservations.contains(grimpeur))
            throw new ReservationRefusee("ce grimpeur a deja une place sur ce creneau");
        if (placesLibres() <= 0)
            throw new ReservationRefusee("G2 : l'espace accueille au plus 60 grimpeurs par creneau");
        reservations.add(grimpeur);
        return new PlaceRetenue(id, grimpeur, placesLibres());
    }

    /** Commande « Libérer une place » : après une annulation ou une suspension. */
    public PlaceLiberee libererPlace(GrimpeurId grimpeur, LocalDateTime maintenant) {
        exiger(grimpeur, maintenant);
        if (id.horaire().estCommence(maintenant))
            throw new ReservationRefusee("on ne libere pas une place d'un creneau deja commence");
        if (!reservations.remove(grimpeur))
            throw new ReservationRefusee("ce grimpeur n'a pas de place sur ce creneau");
        return new PlaceLiberee(id, grimpeur);
    }

    /**
     * Commande « Enregistrer le passage au comptoir » : le badge est scanné.
     * Avec une place retenue, le grimpeur entre. Sans (ou après avoir été noté
     * absent, H1), il entre seulement s'il reste de la place (G5).
     */
    public GrimpeurEntre enregistrerPassage(GrimpeurId grimpeur, LocalDateTime maintenant) {
        exiger(grimpeur, maintenant);
        if (id.horaire().estTermine(maintenant))
            throw new EntreeRefusee("le creneau est termine");
        if (presents.contains(grimpeur))
            throw new EntreeRefusee("ce grimpeur est deja entre");
        boolean avecReservation = reservations.contains(grimpeur);
        if (!avecReservation && placesLibres() <= 0)
            throw new EntreeRefusee("G5 : l'espace est complet, pas d'entree sans reservation");
        presents.add(grimpeur);
        return new GrimpeurEntre(id, grimpeur, avecReservation);
    }

    /**
     * Commande « Constater les absences » (G7), 30 minutes après le début :
     * une AbsenceConstatee par grimpeur qui a réservé et n'est pas passé.
     * Leurs places sont rendues à l'espace.
     */
    public List<AbsenceConstatee> constaterAbsences(LocalDateTime maintenant) {
        if (maintenant == null)
            throw new IllegalArgumentException("la date est obligatoire");
        if (maintenant.isBefore(id.debut().plus(Grimpeur.DELAI_AVANT_ABSENCE)))
            throw new ReservationRefusee("G7 : on ne constate les absences que 30 minutes apres le debut");
        if (absencesConstatees)
            throw new ReservationRefusee("les absences de ce creneau sont deja constatees");

        List<AbsenceConstatee> absences = new ArrayList<>();
        for (GrimpeurId grimpeur : reservations)
            if (!presents.contains(grimpeur))
                absences.add(new AbsenceConstatee(id, grimpeur, maintenant));
        absences.forEach(absence -> reservations.remove(absence.grimpeur()));
        absencesConstatees = true;
        return List.copyOf(absences);
    }

    private static void exiger(GrimpeurId grimpeur, LocalDateTime maintenant) {
        if (grimpeur == null)
            throw new IllegalArgumentException("le grimpeur est obligatoire");
        if (maintenant == null)
            throw new IllegalArgumentException("la date est obligatoire");
    }

    @Override
    public boolean equals(Object autre) {
        if (this == autre)
            return true;
        if (!(autre instanceof Creneau creneau))
            return false;
        return Objects.equals(id, creneau.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
