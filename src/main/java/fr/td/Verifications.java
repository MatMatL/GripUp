package fr.td;

import static fr.td.Verificateur.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import fr.td.cours.Cours;
import fr.td.cours.CoursId;
import fr.td.formules.Abonnement;
import fr.td.formules.Entrees;
import fr.td.formules.Montant;
import fr.td.formules.MotifDeRefus;
import fr.td.formules.ResultatDePaiement.PaiementAccepte;
import fr.td.formules.ResultatDePaiement.PaiementRefuse;
import fr.td.formules.paysur.ReponsePaySur;
import fr.td.formules.paysur.TraducteurPaySur;
import fr.td.inscription.GrimpeurId;
import fr.td.reservation.AbsenceConstatee;
import fr.td.reservation.CalculDesEntreesPrevues;
import fr.td.reservation.Creneau;
import fr.td.reservation.CreneauId;
import fr.td.reservation.CreneauReserve;
import fr.td.reservation.DefectionALAbsence;
import fr.td.reservation.DefectionConstatee;
import fr.td.reservation.EntreesPrevues;
import fr.td.reservation.Espace;
import fr.td.reservation.Grimpeur;
import fr.td.reservation.GrimpeurEntre;
import fr.td.reservation.GrimpeurSuspendu;
import fr.td.reservation.Horaire;
import fr.td.reservation.MotifDeDefection;
import fr.td.reservation.PlaceLiberee;
import fr.td.reservation.PlaceRetenue;
import fr.td.reservation.ReservationAnnulee;
import fr.td.reservation.Salle;
import fr.td.reservation.Statut;
import fr.td.reservation.SuspensionLevee;
import fr.td.reservation.TypeDeSeance;

/**
 * VOS vérifications. Lancez ce programme (clic droit > Run 'Verifications.main()').
 *
 * Deux vérifications par invariant : la commande acceptée produit le bon
 * événement, la commande qui le violerait est refusée et ne change rien.
 * Mars 2026 : le dimanche 1er, le samedi 7.
 */
public class Verifications {

    private static final LocalDateTime LE_1ER_MARS_10H = LocalDateTime.of(2026, 3, 1, 10, 0);
    private static final LocalDate LE_1ER_MARS = LE_1ER_MARS_10H.toLocalDate();

    public static void main(String[] args) {
        valueObjects();
        domainService();
        grimpeur();
        creneau();
        policy();
        scenarios();
        acl();
        autresContextes();
        bilan();
    }

    // =====================================================================
    private static void valueObjects() {
        titre("Value objects");
        verifier("G2", "un créneau commence à une heure fixe",
                () -> attendu(LocalDateTime.of(2026, 3, 7, 16, 0),
                        new Horaire(LocalDateTime.of(2026, 3, 7, 14, 0)).fin()));
        verifier("G2", "un créneau refuse une heure qui n'est pas fixe",
                () -> refuse(() -> new Horaire(LocalDateTime.of(2026, 3, 1, 11, 0))));
        verifier("VO", "un créneau sans salle est refusé",
                () -> refuse(() -> new CreneauId(null, Espace.BLOC, new Horaire(LE_1ER_MARS_10H))));
        verifier("VO", "des entrées prévues négatives sont refusées",
                () -> refuse(() -> new EntreesPrevues(-1)));
        verifier("VO", "Entrees refuse un nombre négatif",
                () -> refuse(() -> new Entrees(-1)));
        verifier("VO", "un identifiant de grimpeur vide est refusé",
                () -> refuse(() -> new GrimpeurId("")));
        verifier("VO", "un montant négatif est refusé",
                () -> refuse(() -> Montant.euros("-1")));
    }

    // =====================================================================
    private static void domainService() {
        titre("Domain service : CalculDesEntreesPrevues (tarifs, G6)");
        CalculDesEntreesPrevues calcul = new CalculDesEntreesPrevues();
        verifier("G6", "un créneau coûte 1 entrée à un porteur de carte",
                () -> attendu(new EntreesPrevues(1), calcul.entreesPrevues(Statut.PORTEUR_DE_CARTE, TypeDeSeance.CRENEAU)));
        verifier("G6", "un cours coûte 2 entrées à un porteur de carte",
                () -> attendu(new EntreesPrevues(2), calcul.entreesPrevues(Statut.PORTEUR_DE_CARTE, TypeDeSeance.COURS)));
        verifier("G6", "cas limite : un cours est inclus pour un abonné (0 entrée)",
                () -> attendu(EntreesPrevues.AUCUNE, calcul.entreesPrevues(Statut.ABONNE, TypeDeSeance.COURS)));
    }

    // =====================================================================
    private static void grimpeur() {
        titre("Réservation (core) : agrégat Grimpeur — G3");
        verifier("G3", "un abonné réserve 7 jours à l'avance : CreneauReserve",
                () -> {
                    Grimpeur lea = abonne("LEA");
                    CreneauId dans7Jours = creneau(Salle.CENTRE, Espace.BLOC, LE_1ER_MARS_10H.plusDays(7));
                    attendu(new CreneauReserve(lea.id(), dans7Jours), lea.reserver(dans7Jours, LE_1ER_MARS_10H));
                });
        verifier("G3", "un abonné ne réserve pas plus de 7 jours à l'avance",
                () -> {
                    Grimpeur lea = abonne("LEA");
                    refuse(() -> lea.reserver(creneau(Salle.CENTRE, Espace.BLOC, LE_1ER_MARS_10H.plusDays(7).plusHours(2)),
                            LE_1ER_MARS_10H));
                    attendu(List.of(), lea.reservations());
                });
        verifier("G3", "un porteur de carte réserve 48 h à l'avance : CreneauReserve",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    CreneauId dans48h = creneau(Salle.EURALILLE, Espace.VOIES, LE_1ER_MARS_10H.plusHours(48));
                    attendu(new CreneauReserve(nadia.id(), dans48h), nadia.reserver(dans48h, LE_1ER_MARS_10H));
                });
        verifier("G3", "un porteur de carte ne réserve pas plus de 48 h à l'avance",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    refuse(() -> nadia.reserver(creneau(Salle.EURALILLE, Espace.VOIES, LE_1ER_MARS_10H.plusHours(50)),
                            LE_1ER_MARS_10H));
                    attendu(List.of(), nadia.reservations());
                });

        titre("Réservation (core) : agrégat Grimpeur — G4");
        verifier("G4", "une 2e réservation à venir est acceptée",
                () -> {
                    Grimpeur lea = abonne("LEA");
                    lea.reserver(LUNDI_10H, LE_1ER_MARS_10H);
                    attendu(new CreneauReserve(lea.id(), MARDI_12H), lea.reserver(MARDI_12H, LE_1ER_MARS_10H));
                });
        verifier("G4", "une 3e réservation à venir est refusée, rien ne change",
                () -> {
                    Grimpeur lea = abonneAvecDeuxReservations();
                    refuse(() -> lea.reserver(creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 6, 20, 0)),
                            LE_1ER_MARS_10H));
                    attendu(2, lea.reservations().size());
                });
        verifier("H8", "une réservation commencée n'est plus « à venir » : on peut en prendre une autre",
                () -> {
                    Grimpeur lea = abonneAvecDeuxReservations();
                    LocalDateTime lundi10h30 = LocalDateTime.of(2026, 3, 2, 10, 30);
                    CreneauId mercredi = creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 4, 18, 0));
                    attendu(new CreneauReserve(lea.id(), mercredi), lea.reserver(mercredi, lundi10h30));
                });

        titre("Réservation (core) : agrégat Grimpeur — G8, G7");
        verifier("G8", "une annulation plus de 24 h avant n'est pas tardive",
                () -> {
                    Grimpeur lea = abonneAvecDeuxReservations();
                    attendu(new ReservationAnnulee(lea.id(), LUNDI_10H, false, EntreesPrevues.AUCUNE),
                            lea.annuler(LUNDI_10H, LocalDateTime.of(2026, 3, 1, 9, 0)));
                    attendu(1, lea.reservations().size());
                });
        verifier("G8", "un porteur de carte qui annule moins de 24 h avant perd l'entrée prévue",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    nadia.reserver(LUNDI_10H, LE_1ER_MARS_10H);
                    attendu(new ReservationAnnulee(nadia.id(), LUNDI_10H, true, new EntreesPrevues(1)),
                            nadia.annuler(LUNDI_10H, LocalDateTime.of(2026, 3, 1, 20, 0)));
                });
        verifier("G8", "annuler un créneau non réservé est refusé, rien ne change",
                () -> {
                    Grimpeur lea = abonneAvecDeuxReservations();
                    refuse(() -> lea.annuler(creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 5, 18, 0)),
                            LE_1ER_MARS_10H));
                    attendu(2, lea.reservations().size());
                });
        verifier("G7", "30 minutes après le début, l'absence devient une défection",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    nadia.reserver(LUNDI_10H, LE_1ER_MARS_10H);
                    LocalDateTime lundi10h30 = LocalDateTime.of(2026, 3, 2, 10, 30);
                    attendu(new DefectionConstatee(nadia.id(), LUNDI_10H, MotifDeDefection.ABSENCE, lundi10h30,
                                    new EntreesPrevues(1)),
                            nadia.constaterAbsence(LUNDI_10H, lundi10h30));
                });
        verifier("G7", "une absence n'est pas constatée avant 30 minutes, ni deux fois",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    nadia.reserver(LUNDI_10H, LE_1ER_MARS_10H);
                    refuse(() -> nadia.constaterAbsence(LUNDI_10H, LocalDateTime.of(2026, 3, 2, 10, 29)));
                    nadia.constaterAbsence(LUNDI_10H, LocalDateTime.of(2026, 3, 2, 10, 30));
                    refuse(() -> nadia.constaterAbsence(LUNDI_10H, LocalDateTime.of(2026, 3, 2, 10, 31)));
                });

        titre("Réservation (core) : agrégat Grimpeur — G9");
        verifier("G9", "après 3 défections en 30 jours, un abonné ne réserve plus pendant 7 jours",
                () -> {
                    Grimpeur lea = abonneAvecTroisDefections();
                    LocalDateTime le7Mars = LocalDateTime.of(2026, 3, 7, 9, 0);
                    attendu(Optional.of(LocalDateTime.of(2026, 3, 13, 10, 30)), lea.bloqueJusquAu(le7Mars));
                    refuse(() -> lea.reserver(creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 8, 10, 0)), le7Mars));
                    attendu(3, lea.reservations().size());
                });
        verifier("G9", "7 jours plus tard, l'abonné réserve de nouveau",
                () -> {
                    Grimpeur lea = abonneAvecTroisDefections();
                    LocalDateTime le13Mars = LocalDateTime.of(2026, 3, 13, 10, 30);
                    CreneauId samedi = creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 14, 10, 0));
                    attendu(new CreneauReserve(lea.id(), samedi), lea.reserver(samedi, le13Mars));
                });
        verifier("G9", "deux défections seulement : pas de blocage",
                () -> {
                    Grimpeur lea = abonne("LEA");
                    absent(lea, LocalDateTime.of(2026, 3, 2, 10, 0));
                    absent(lea, LocalDateTime.of(2026, 3, 4, 10, 0));
                    attendu(Optional.empty(), lea.bloqueJusquAu(LocalDateTime.of(2026, 3, 5, 9, 0)));
                });
        verifier("G9", "3 défections étalées sur plus de 30 jours ne bloquent pas",
                () -> {
                    Grimpeur lea = abonne("LEA");
                    absent(lea, LocalDateTime.of(2026, 3, 2, 10, 0));
                    absent(lea, LocalDateTime.of(2026, 3, 20, 10, 0));
                    absent(lea, LocalDateTime.of(2026, 4, 2, 10, 0));
                    attendu(Optional.empty(), lea.bloqueJusquAu(LocalDateTime.of(2026, 4, 3, 9, 0)));
                });
        verifier("G9", "une annulation tardive compte comme défection",
                () -> {
                    Grimpeur lea = abonne("LEA");
                    absent(lea, LocalDateTime.of(2026, 3, 2, 10, 0));
                    absent(lea, LocalDateTime.of(2026, 3, 3, 10, 0));
                    CreneauId jeudi = creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 5, 18, 0));
                    LocalDateTime jeudi9h = LocalDateTime.of(2026, 3, 5, 9, 0);
                    lea.reserver(jeudi, LocalDateTime.of(2026, 3, 4, 9, 0));
                    lea.annuler(jeudi, jeudi9h);
                    attendu(Optional.of(jeudi9h.plusDays(7)), lea.bloqueJusquAu(jeudi9h));
                });
        verifier("G9", "un porteur de carte n'est jamais bloqué : il perd ses entrées",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    absent(nadia, LocalDateTime.of(2026, 3, 2, 10, 0));
                    absent(nadia, LocalDateTime.of(2026, 3, 3, 10, 0));
                    absent(nadia, LocalDateTime.of(2026, 3, 4, 10, 0));
                    attendu(Optional.empty(), nadia.bloqueJusquAu(LocalDateTime.of(2026, 3, 5, 9, 0)));
                });

        titre("Réservation (core) : agrégat Grimpeur — G17");
        verifier("G17", "un abonné suspendu ne peut plus réserver",
                () -> {
                    Grimpeur hugo = abonne("HUGO");
                    hugo.suspendre(LE_1ER_MARS_10H);
                    refuse(() -> hugo.reserver(LUNDI_10H, LE_1ER_MARS_10H));
                    attendu(List.of(), hugo.reservations());
                });
        verifier("G17", "la régularisation produit SuspensionLevee et rend la réservation possible",
                () -> {
                    Grimpeur hugo = abonne("HUGO");
                    hugo.suspendre(LE_1ER_MARS_10H);
                    attendu(new SuspensionLevee(hugo.id()), hugo.regulariser());
                    attendu(new CreneauReserve(hugo.id(), LUNDI_10H), hugo.reserver(LUNDI_10H, LE_1ER_MARS_10H));
                });
        verifier("G17", "un porteur de carte n'a pas de prélèvement : il n'est pas suspendu",
                () -> refuse(() -> porteurDeCarte("NADIA").suspendre(LE_1ER_MARS_10H)));
        verifier("H4", "la suspension annule les réservations à venir, sans défection",
                () -> {
                    Grimpeur lea = abonneAvecDeuxReservations();
                    attendu(new GrimpeurSuspendu(lea.id(), List.of(LUNDI_10H, MARDI_12H)), lea.suspendre(LE_1ER_MARS_10H));
                    attendu(List.of(), lea.reservations());
                    attendu(Optional.empty(), lea.bloqueJusquAu(LE_1ER_MARS_10H));
                });
    }

    // =====================================================================
    private static void creneau() {
        titre("Réservation (core) : agrégat Creneau — G2, G5, G7");
        verifier("G2", "la 60e place est retenue : PlaceRetenue, plus aucune place libre",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(59, 0);
                    attendu(new PlaceRetenue(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("G60"), 0),
                            creneau.retenirPlace(new GrimpeurId("G60"), LE_1ER_MARS_10H));
                });
        verifier("G2", "la 61e place est refusée, rien ne change",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(60, 0);
                    refuse(() -> creneau.retenirPlace(new GrimpeurId("G61"), LE_1ER_MARS_10H));
                    attendu(0, creneau.placesLibres());
                });
        verifier("G2", "les participants d'un cours comptent dans les 60 places",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(52, 8);
                    refuse(() -> creneau.retenirPlace(new GrimpeurId("G53"), LE_1ER_MARS_10H));
                });
        verifier("G5", "s'il reste de la place, un grimpeur entre sans réservation",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(10, 0);
                    attendu(new GrimpeurEntre(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("NADIA"), false),
                            creneau.enregistrerPassage(new GrimpeurId("NADIA"), SAMEDI_14H));
                });
        verifier("G5", "espace complet : pas d'entrée sans réservation, rien ne change",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(60, 0);
                    refuse(() -> creneau.enregistrerPassage(new GrimpeurId("NADIA"), SAMEDI_14H));
                    attendu(0, creneau.presents());
                });
        verifier("G5", "un grimpeur qui a réservé entre, même si l'espace est complet",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(60, 0);
                    attendu(new GrimpeurEntre(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("G1"), true),
                            creneau.enregistrerPassage(new GrimpeurId("G1"), SAMEDI_14H));
                });
        verifier("G7", "à 14 h 30, les grimpeurs qui ont réservé et ne sont pas passés sont absents",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(2, 0);
                    creneau.enregistrerPassage(new GrimpeurId("G1"), SAMEDI_14H);
                    attendu(List.of(new AbsenceConstatee(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("G2"), SAMEDI_14H30)),
                            creneau.constaterAbsences(SAMEDI_14H30));
                });
        verifier("G7", "à 14 h 29, on ne constate pas encore d'absence, et jamais deux fois",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(2, 0);
                    refuse(() -> creneau.constaterAbsences(SAMEDI_14H30.minusMinutes(1)));
                    creneau.constaterAbsences(SAMEDI_14H30);
                    refuse(() -> creneau.constaterAbsences(SAMEDI_14H30.plusMinutes(5)));
                });
        verifier("H1", "le retardataire noté absent entre s'il reste de la place, sans réservation",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(60, 0);
                    creneau.constaterAbsences(SAMEDI_14H30);
                    attendu(new GrimpeurEntre(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("G7"), false),
                            creneau.enregistrerPassage(new GrimpeurId("G7"), SAMEDI_14H30.plusMinutes(10)));
                });
        verifier("H9", "une place libérée avant le début redevient disponible",
                () -> {
                    Creneau creneau = creneauAvecPlacesRetenues(60, 0);
                    attendu(new PlaceLiberee(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("G1")),
                            creneau.libererPlace(new GrimpeurId("G1"), LE_1ER_MARS_10H));
                    attendu(1, creneau.placesLibres());
                });
    }

    // =====================================================================
    private static void policy() {
        titre("Policy : DefectionALAbsence (Creneau → Grimpeur)");
        verifier("POL", "quand une absence est constatée, le grimpeur reçoit DefectionConstatee",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    nadia.reserver(SAMEDI_14H_EURALILLE_BLOC, SAMEDI_14H.minusHours(24));
                    AbsenceConstatee absence = new AbsenceConstatee(SAMEDI_14H_EURALILLE_BLOC, nadia.id(), SAMEDI_14H30);
                    attendu(new DefectionConstatee(nadia.id(), SAMEDI_14H_EURALILLE_BLOC, MotifDeDefection.ABSENCE,
                                    SAMEDI_14H30, new EntreesPrevues(1)),
                            new DefectionALAbsence().quand(absence, nadia));
                });
        verifier("POL", "la policy ne décide rien : sans réservation, le grimpeur refuse",
                () -> {
                    Grimpeur nadia = porteurDeCarte("NADIA");
                    AbsenceConstatee absence = new AbsenceConstatee(SAMEDI_14H_EURALILLE_BLOC, nadia.id(), SAMEDI_14H30);
                    refuse(() -> new DefectionALAbsence().quand(absence, nadia));
                });
    }

    // =====================================================================
    private static void scenarios() {
        titre("Scénarios (section 10 du sujet)");
        verifier("SC1", "Samedi 14 h, Euralille : 60 réservations, 21 absents à 14 h 30, Inès fait entrer les 12 du comptoir", () -> {
            Creneau bloc = new Creneau(SAMEDI_14H_EURALILLE_BLOC, 0);
            for (int i = 1; i <= 60; i++)
                bloc.retenirPlace(new GrimpeurId("R" + i), JEUDI_5_MARS_10H);
            refuse(() -> bloc.enregistrerPassage(new GrimpeurId("SANS-RESA-1"), SAMEDI_14H));   // G5 : complet
            for (int i = 1; i <= 39; i++)
                attendu(new GrimpeurEntre(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("R" + i), true),
                        bloc.enregistrerPassage(new GrimpeurId("R" + i), SAMEDI_14H.plusMinutes(i % 25)));
            attendu(21, bloc.constaterAbsences(SAMEDI_14H30).size());                            // G7
            for (int i = 1; i <= 12; i++)
                attendu(new GrimpeurEntre(SAMEDI_14H_EURALILLE_BLOC, new GrimpeurId("SANS-RESA-" + i), false),
                        bloc.enregistrerPassage(new GrimpeurId("SANS-RESA-" + i), SAMEDI_14H30.plusMinutes(i)));
            attendu(51, bloc.presents());
            attendu(9, bloc.placesLibres());
        });

        verifier("SC2", "Le prélèvement de Hugo : refusé le 5, ses 2 réservations de samedi tombent, il ne réserve plus jusqu'au mardi", () -> {
            TraducteurPaySur paySur = new TraducteurPaySur();
            Abonnement abonnementDeHugo = new Abonnement(new GrimpeurId("HUGO"));
            Grimpeur hugo = abonne("HUGO");
            CreneauId samedi10h = creneau(Salle.CENTRE, Espace.VOIES, LocalDateTime.of(2026, 3, 7, 10, 0));
            CreneauId samedi14h = creneau(Salle.CENTRE, Espace.VOIES, LocalDateTime.of(2026, 3, 7, 14, 0));
            hugo.reserver(samedi10h, LocalDateTime.of(2026, 3, 2, 9, 0));
            hugo.reserver(samedi14h, LocalDateTime.of(2026, 3, 2, 9, 0));

            abonnementDeHugo.prendreEnCompte(paySur.traduire(new ReponsePaySur("FAILED_NSF", 5900, "TX-HUGO-1")));
            attendu(true, abonnementDeHugo.estSuspendu());                                         // G17
            attendu(new GrimpeurSuspendu(hugo.id(), List.of(samedi10h, samedi14h)),                 // H4
                    hugo.suspendre(JEUDI_5_MARS_10H));
            refuse(() -> hugo.reserver(samedi14h, LocalDateTime.of(2026, 3, 6, 9, 0)));              // G17
            attendu(Optional.empty(), hugo.bloqueJusquAu(LocalDateTime.of(2026, 3, 6, 9, 0)));     // H4 : pas G9

            abonnementDeHugo.prendreEnCompte(paySur.traduire(new ReponsePaySur("PAID", 5900, "TX-HUGO-2")));
            attendu(false, abonnementDeHugo.estSuspendu());
            attendu(new SuspensionLevee(hugo.id()), hugo.regulariser());
            CreneauId samediSuivant = creneau(Salle.CENTRE, Espace.VOIES, LocalDateTime.of(2026, 3, 14, 14, 0));
            attendu(new CreneauReserve(hugo.id(), samediSuivant),
                    hugo.reserver(samediSuivant, LocalDateTime.of(2026, 3, 10, 18, 0)));
        });

        verifier("SC3", "Samedi 14 h, Euralille : Léa (3e absence du mois) est bloquée, Nadia (carte) perd son entrée", () -> {
            Grimpeur lea = abonne("LEA");
            absent(lea, LocalDateTime.of(2026, 3, 2, 10, 0));
            absent(lea, LocalDateTime.of(2026, 3, 4, 18, 0));
            Grimpeur nadia = porteurDeCarte("NADIA");
            Creneau bloc = new Creneau(SAMEDI_14H_EURALILLE_BLOC, 0);
            for (Grimpeur grimpeur : List.of(lea, nadia)) {
                bloc.retenirPlace(grimpeur.id(), SAMEDI_14H.minusHours(24));
                grimpeur.reserver(SAMEDI_14H_EURALILLE_BLOC, SAMEDI_14H.minusHours(24));
            }

            List<AbsenceConstatee> absences = bloc.constaterAbsences(SAMEDI_14H30);             // Creneau, G7
            DefectionALAbsence policy = new DefectionALAbsence();
            attendu(new DefectionConstatee(lea.id(), SAMEDI_14H_EURALILLE_BLOC, MotifDeDefection.ABSENCE,
                            SAMEDI_14H30, EntreesPrevues.AUCUNE),
                    policy.quand(absences.get(0), lea));                                          // policy → Grimpeur
            attendu(new DefectionConstatee(nadia.id(), SAMEDI_14H_EURALILLE_BLOC, MotifDeDefection.ABSENCE,
                            SAMEDI_14H30, new EntreesPrevues(1)),
                    policy.quand(absences.get(1), nadia));                                        // G7 : 1 entrée perdue

            attendu(Optional.of(SAMEDI_14H30.plusDays(7)), lea.bloqueJusquAu(SAMEDI_14H30));      // G9
            refuse(() -> lea.reserver(creneau(Salle.EURALILLE, Espace.BLOC, LocalDateTime.of(2026, 3, 8, 10, 0)),
                    SAMEDI_14H30.plusHours(2)));
            attendu(Optional.empty(), nadia.bloqueJusquAu(SAMEDI_14H30));
        });
    }

    // =====================================================================
    private static void acl() {
        titre("ACL PaySûr → Formules et abonnements");
        TraducteurPaySur traducteur = new TraducteurPaySur();
        verifier("ACL", "PAID et 5900 centimes deviennent un PaiementAccepte de 59,00 €",
                () -> attendu(new PaiementAccepte("TX-1", Montant.euros("59.00")),
                        traducteur.traduire(new ReponsePaySur("PAID", 5900, "TX-1"))));
        verifier("ACL", "FAILED_NSF devient un PaiementRefuse pour provision insuffisante",
                () -> attendu(new PaiementRefuse("TX-2", MotifDeRefus.PROVISION_INSUFFISANTE),
                        traducteur.traduire(new ReponsePaySur("FAILED_NSF", 5900, "TX-2"))));
        verifier("ACL", "un code PaySûr inconnu ne passe pas en silence",
                () -> refuse(() -> traducteur.traduire(new ReponsePaySur("CHARGEBACK", 5900, "TX-3"))));
        verifier("ACL", "un code absent ne passe pas en silence",
                () -> refuse(() -> traducteur.traduire(new ReponsePaySur(null, 0, "TX-4"))));
        verifier("G17", "le prélèvement de Hugo refusé par PaySûr suspend son abonnement",
                () -> {
                    Abonnement hugo = new Abonnement(new GrimpeurId("HUGO"));
                    hugo.prendreEnCompte(traducteur.traduire(new ReponsePaySur("FAILED_NSF", 5900, "TX-5")));
                    attendu(true, hugo.estSuspendu());
                });
        verifier("G17", "Hugo régularise : le paiement accepté lève la suspension",
                () -> {
                    Abonnement hugo = new Abonnement(new GrimpeurId("HUGO"));
                    hugo.prendreEnCompte(traducteur.traduire(new ReponsePaySur("FAILED_NSF", 5900, "TX-5")));
                    hugo.prendreEnCompte(traducteur.traduire(new ReponsePaySur("PAID", 5900, "TX-6")));
                    attendu(false, hugo.estSuspendu());
                });
    }

    // =====================================================================
    private static void autresContextes() {
        titre("Cours collectifs : Cours");
        verifier("G10", "un cours complet refuse un neuvième grimpeur",
                () -> {
                    Cours cours = coursAvecHuitGrimpeurs();
                    refuse(() -> cours.inscrire(new GrimpeurId("G9")));
                });
        verifier("G10", "une place libérée peut être redonnée",
                () -> {
                    Cours cours = coursAvecHuitGrimpeurs();
                    GrimpeurId premier = cours.participants().iterator().next();
                    cours.desinscrire(premier);
                    cours.inscrire(new GrimpeurId("G10"));
                    attendu(8, cours.participants().size());
                });

        titre("Inscription et badges : un mot, deux modèles");
        verifier("G15", "un mineur sans accompagnateur n'est pas inscrit",
                () -> refuse(() -> fr.td.inscription.Grimpeur.inscrire(
                        new GrimpeurId("JADE"), "Jade", LocalDate.of(2014, 1, 1), LE_1ER_MARS)));
        verifier("G15", "un mineur est inscrit avec l'adulte qui l'accompagne",
                () -> {
                    fr.td.inscription.Grimpeur nadia = fr.td.inscription.Grimpeur.inscrire(
                            new GrimpeurId("NADIA"), "Nadia", LocalDate.of(1990, 5, 12), LE_1ER_MARS);
                    fr.td.inscription.Grimpeur jade = fr.td.inscription.Grimpeur.inscrireMineur(
                            new GrimpeurId("JADE"), "Jade", LocalDate.of(2014, 1, 1), nadia, LE_1ER_MARS);
                    attendu(nadia.id(), jade.accompagnateur().orElseThrow());
                });
        verifier("BC", "Grimpeur d'Inscription et Grimpeur de Réservation partagent un identifiant, pas un objet",
                () -> {
                    GrimpeurId id = new GrimpeurId("NADIA");
                    fr.td.inscription.Grimpeur alAccueil = fr.td.inscription.Grimpeur.inscrire(
                            id, "Nadia", LocalDate.of(1990, 5, 12), LE_1ER_MARS);
                    Grimpeur enReservation = new Grimpeur(id, Statut.PORTEUR_DE_CARTE);
                    attendu(alAccueil.id(), enReservation.id());
                    differents(alAccueil, enReservation);
                });
        verifier("H14", "un grimpeur de 15 ans ne peut pas accompagner un mineur",
                () -> {
                    fr.td.inscription.Grimpeur lou = fr.td.inscription.Grimpeur.inscrire(
                            new GrimpeurId("LOU"), "Lou", LocalDate.of(2011, 1, 1), LE_1ER_MARS);
                    refuse(() -> fr.td.inscription.Grimpeur.inscrireMineur(
                            new GrimpeurId("JADE"), "Jade", LocalDate.of(2014, 1, 1), lou, LE_1ER_MARS));
                });
        verifier("H14", "un adulte de 18 ans tout juste peut accompagner un mineur",
                () -> {
                    fr.td.inscription.Grimpeur sam = fr.td.inscription.Grimpeur.inscrire(
                            new GrimpeurId("SAM"), "Sam", LocalDate.of(2008, 3, 1), LE_1ER_MARS);
                    attendu(sam.id(), fr.td.inscription.Grimpeur.inscrireMineur(
                            new GrimpeurId("JADE"), "Jade", LocalDate.of(2014, 1, 1), sam, LE_1ER_MARS)
                            .accompagnateur().orElseThrow());
                });
    }

    // ---------------------------------------------------------------------
    private static final CreneauId LUNDI_10H = creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 2, 10, 0));
    private static final CreneauId MARDI_12H = creneau(Salle.CENTRE, Espace.BLOC, LocalDateTime.of(2026, 3, 3, 12, 0));

    private static final LocalDateTime JEUDI_5_MARS_10H = LocalDateTime.of(2026, 3, 5, 10, 0);
    private static final LocalDateTime SAMEDI_14H = LocalDateTime.of(2026, 3, 7, 14, 0);
    private static final LocalDateTime SAMEDI_14H30 = SAMEDI_14H.plusMinutes(30);
    private static final CreneauId SAMEDI_14H_EURALILLE_BLOC = creneau(Salle.EURALILLE, Espace.BLOC, SAMEDI_14H);

    /** Le samedi 7 mars, 14 h, espace bloc d'Euralille, avec des places retenues par R1, R2… */
    private static Creneau creneauAvecPlacesRetenues(int places, int placesDesCours) {
        Creneau creneau = new Creneau(SAMEDI_14H_EURALILLE_BLOC, placesDesCours);
        for (int i = 1; i <= places; i++)
            creneau.retenirPlace(new GrimpeurId("G" + i), LE_1ER_MARS_10H);
        return creneau;
    }

    private static CreneauId creneau(Salle salle, Espace espace, LocalDateTime debut) {
        return CreneauId.de(salle, espace, debut);
    }

    private static Grimpeur abonne(String id) {
        return new Grimpeur(new GrimpeurId(id), Statut.ABONNE);
    }

    private static Grimpeur porteurDeCarte(String id) {
        return new Grimpeur(new GrimpeurId(id), Statut.PORTEUR_DE_CARTE);
    }

    private static Grimpeur abonneAvecDeuxReservations() {
        Grimpeur lea = abonne("LEA");
        lea.reserver(LUNDI_10H, LE_1ER_MARS_10H);
        lea.reserver(MARDI_12H, LE_1ER_MARS_10H);
        return lea;
    }

    /** Réserve la veille, puis ne vient pas : l'absence est constatée 30 minutes après le début. */
    private static void absent(Grimpeur grimpeur, LocalDateTime debut) {
        CreneauId creneau = creneau(Salle.CENTRE, Espace.BLOC, debut);
        grimpeur.reserver(creneau, debut.minusDays(1));
        grimpeur.constaterAbsence(creneau, debut.plusMinutes(30));
    }

    /** Absente les 2, 4 et 6 mars à 10 h : bloquée du 6 mars 10 h 30 au 13 mars 10 h 30. */
    private static Grimpeur abonneAvecTroisDefections() {
        Grimpeur lea = abonne("LEA");
        absent(lea, LocalDateTime.of(2026, 3, 2, 10, 0));
        absent(lea, LocalDateTime.of(2026, 3, 4, 10, 0));
        absent(lea, LocalDateTime.of(2026, 3, 6, 10, 0));
        return lea;
    }

    private static Cours coursAvecHuitGrimpeurs() {
        Cours cours = new Cours(new CoursId("C1"));
        for (int i = 1; i <= 8; i++)
            cours.inscrire(new GrimpeurId("G" + i));
        return cours;
    }
}
