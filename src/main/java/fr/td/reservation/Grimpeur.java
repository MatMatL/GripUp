package fr.td.reservation;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.td.inscription.GrimpeurId;

/**
 * AGRÉGAT PRINCIPAL du core (Réservation et fréquentation). Racine : Grimpeur.
 *
 * Le grimpeur vu par la Réservation : ses réservations de créneau, ses
 * défections, et ce que Formules et abonnements lui a dit de sa formule
 * (statut, suspension). Il ne connaît ni son nom ni sa date de naissance :
 * voir fr.td.inscription.Grimpeur (un mot, deux modèles).
 *
 * Invariants protégés :
 *   G3  : un abonné réserve au plus 7 jours à l'avance, un porteur de carte 48 h ;
 *   G4  : au plus 2 réservations de créneau à venir (H8 : « à venir » = pas encore commencé) ;
 *   G9  : un abonné qui cumule 3 défections sur 30 jours ne réserve plus pendant 7 jours ;
 *   G17 : un abonné suspendu ne réserve pas.
 * Les autres agrégats (Creneau) ne sont connus que par leur identifiant ;
 * la date du jour arrive toujours en paramètre.
 */
public class Grimpeur {
    /** G4 */
    public static final int RESERVATIONS_A_VENIR_MAXIMUM = 2;
    /** G3 */
    public static final Duration AVANCE_MAXIMALE_ABONNE = Duration.ofDays(7);
    /** G3 */
    public static final Duration AVANCE_MAXIMALE_PORTEUR_DE_CARTE = Duration.ofHours(48);
    /** G8 */
    public static final Duration DELAI_D_ANNULATION_TARDIVE = Duration.ofHours(24);
    /** G7 */
    public static final Duration DELAI_AVANT_ABSENCE = Duration.ofMinutes(30);
    /** G9 */
    public static final int DEFECTIONS_AVANT_BLOCAGE = 3;
    /** G9 */
    public static final Duration FENETRE_DES_DEFECTIONS = Duration.ofDays(30);
    /** G9 */
    public static final Duration DUREE_DU_BLOCAGE = Duration.ofDays(7);

    private static final CalculDesEntreesPrevues CALCUL_DES_ENTREES = new CalculDesEntreesPrevues();

    private final GrimpeurId id;
    private final Statut statut;
    private final List<Reservation> reservations = new ArrayList<>();
    private final List<Defection> defections = new ArrayList<>();
    private boolean suspendu;

    public Grimpeur(GrimpeurId id, Statut statut) {
        if (id == null)
            throw new IllegalArgumentException("l'identifiant du grimpeur est obligatoire");
        if (statut == null)
            throw new IllegalArgumentException("le statut du grimpeur est obligatoire");
        this.id = id;
        this.statut = statut;
    }

    public GrimpeurId id() {
        return id;
    }

    public Statut statut() {
        return statut;
    }

    /** Les créneaux réservés (copie : on ne modifie pas l'agrégat par là). */
    public List<CreneauId> reservations() {
        return reservations.stream().map(Reservation::creneau).toList();
    }

    public boolean estSuspendu() {
        return suspendu;
    }

    // ----------------------------------------------------------------- commandes

    /** Commande « Réserver un créneau » : produit CreneauReserve, ou refuse sans rien changer. */
    public CreneauReserve reserver(CreneauId creneau, LocalDateTime maintenant) {
        exiger(creneau, maintenant);
        if (suspendu)
            throw new ReservationRefusee("G17 : un abonnement suspendu ne peut pas reserver");
        Optional<LocalDateTime> finDuBlocage = bloqueJusquAu(maintenant);
        if (finDuBlocage.isPresent())
            throw new ReservationRefusee("G9 : 3 defections sur 30 jours, pas de reservation avant le "
                    + finDuBlocage.get());
        if (creneau.horaire().estCommence(maintenant))
            throw new ReservationRefusee("on ne reserve pas un creneau deja commence");
        if (trouver(creneau).isPresent())
            throw new ReservationRefusee("ce creneau est deja reserve par ce grimpeur");
        if (reservationsAVenir(maintenant) >= RESERVATIONS_A_VENIR_MAXIMUM)
            throw new ReservationRefusee("G4 : au plus 2 reservations de creneau a venir");
        Duration avance = Duration.between(maintenant, creneau.debut());
        if (avance.compareTo(avanceMaximale()) > 0)
            throw new ReservationRefusee(statut == Statut.ABONNE
                    ? "G3 : un abonne reserve au plus 7 jours a l'avance"
                    : "G3 : un porteur de carte reserve au plus 48 heures a l'avance");

        reservations.add(new Reservation(creneau));
        return new CreneauReserve(id, creneau);
    }

    /** Commande « Annuler une réservation » : produit ReservationAnnulee, tardive selon G8. */
    public ReservationAnnulee annuler(CreneauId creneau, LocalDateTime maintenant) {
        exiger(creneau, maintenant);
        Reservation reservation = trouver(creneau)
                .orElseThrow(() -> new ReservationRefusee("ce creneau n'est pas reserve par ce grimpeur"));
        if (creneau.horaire().estCommence(maintenant))
            throw new ReservationRefusee("on n'annule pas un creneau deja commence");

        boolean tardive = Duration.between(maintenant, creneau.debut()).compareTo(DELAI_D_ANNULATION_TARDIVE) < 0;
        EntreesPrevues entreesPerdues = EntreesPrevues.AUCUNE;
        if (tardive) {
            defections.add(new Defection(maintenant, MotifDeDefection.ANNULATION_TARDIVE));
            entreesPerdues = CALCUL_DES_ENTREES.entreesPrevues(statut, TypeDeSeance.CRENEAU);
        }
        reservations.remove(reservation);
        return new ReservationAnnulee(id, creneau, tardive, entreesPerdues);
    }

    /**
     * Commande « Constater une absence » (G7), envoyée par la policy
     * DefectionALAbsence : l'absence devient une défection (G9).
     */
    public DefectionConstatee constaterAbsence(CreneauId creneau, LocalDateTime constateeLe) {
        exiger(creneau, constateeLe);
        Reservation reservation = trouver(creneau)
                .orElseThrow(() -> new ReservationRefusee("pas de reservation de ce grimpeur sur ce creneau"));
        if (reservation.absenceConstatee())
            throw new ReservationRefusee("l'absence est deja constatee");
        if (constateeLe.isBefore(creneau.debut().plus(DELAI_AVANT_ABSENCE)))
            throw new ReservationRefusee("G7 : on ne constate une absence que 30 minutes apres le debut");

        reservation.constaterAbsence();
        defections.add(new Defection(constateeLe, MotifDeDefection.ABSENCE));
        return new DefectionConstatee(id, creneau, MotifDeDefection.ABSENCE, constateeLe,
                CALCUL_DES_ENTREES.entreesPrevues(statut, TypeDeSeance.CRENEAU));
    }

    /**
     * Commande « Suspendre » (G17), après un prélèvement refusé.
     * H4 : les réservations à venir sont annulées, sans compter pour G9.
     */
    public GrimpeurSuspendu suspendre(LocalDateTime maintenant) {
        if (maintenant == null)
            throw new IllegalArgumentException("la date est obligatoire");
        if (statut != Statut.ABONNE)
            throw new ReservationRefusee("G17 : seul un abonnement mensuel peut etre suspendu");
        if (suspendu)
            throw new ReservationRefusee("l'abonnement est deja suspendu");

        List<Reservation> aVenir = reservations.stream()
                .filter(reservation -> !reservation.creneau().horaire().estCommence(maintenant))
                .toList();
        reservations.removeAll(aVenir);
        suspendu = true;
        return new GrimpeurSuspendu(id, aVenir.stream().map(Reservation::creneau).toList());
    }

    /** Commande « Régulariser » (G17) : l'abonné peut de nouveau réserver. */
    public SuspensionLevee regulariser() {
        if (!suspendu)
            throw new ReservationRefusee("l'abonnement n'est pas suspendu");
        suspendu = false;
        return new SuspensionLevee(id);
    }

    // ------------------------------------------------------------------ G9

    /**
     * G9 : un abonné qui a cumulé 3 défections sur 30 jours est bloqué 7 jours,
     * à compter de la défection qui atteint le seuil. Un porteur de carte n'est
     * jamais bloqué : il perd ses entrées (G7, G8).
     */
    public Optional<LocalDateTime> bloqueJusquAu(LocalDateTime maintenant) {
        if (statut != Statut.ABONNE)
            return Optional.empty();
        return defections.stream()
                .filter(defection -> defectionsSur30JoursAu(defection.date()) >= DEFECTIONS_AVANT_BLOCAGE)
                .map(defection -> defection.date().plus(DUREE_DU_BLOCAGE))
                .filter(fin -> fin.isAfter(maintenant))
                .max(LocalDateTime::compareTo);
    }

    private long defectionsSur30JoursAu(LocalDateTime date) {
        LocalDateTime debutDeLaFenetre = date.minus(FENETRE_DES_DEFECTIONS);
        return defections.stream()
                .filter(defection -> defection.date().isAfter(debutDeLaFenetre) && !defection.date().isAfter(date))
                .count();
    }

    // -------------------------------------------------------------- interne

    private Duration avanceMaximale() {
        return statut == Statut.ABONNE ? AVANCE_MAXIMALE_ABONNE : AVANCE_MAXIMALE_PORTEUR_DE_CARTE;
    }

    private long reservationsAVenir(LocalDateTime maintenant) {
        return reservations.stream()
                .filter(reservation -> !reservation.creneau().horaire().estCommence(maintenant))
                .count();
    }

    private Optional<Reservation> trouver(CreneauId creneau) {
        return reservations.stream().filter(reservation -> reservation.creneau().equals(creneau)).findFirst();
    }

    private static void exiger(CreneauId creneau, LocalDateTime date) {
        if (creneau == null)
            throw new IllegalArgumentException("le creneau est obligatoire");
        if (date == null)
            throw new IllegalArgumentException("la date est obligatoire");
    }

    @Override
    public boolean equals(Object autre) {
        if (this == autre)
            return true;
        if (!(autre instanceof Grimpeur grimpeur))
            return false;
        return Objects.equals(id, grimpeur.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
