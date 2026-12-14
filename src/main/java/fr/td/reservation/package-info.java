/**
 * Contexte « Réservation et fréquentation » : le CORE de GripUp.
 *
 * Réserver un créneau, annuler, enregistrer les passages au comptoir, constater
 * absences et annulations tardives, bloquer 7 jours (G2 à G9, G17). Ne vend rien
 * et ne gère pas les cours.
 *
 * Deux agrégats, reliés seulement par identifiant :
 *   - Grimpeur (principal) : G3, G4, G9, G17 — réservations et défections d'un grimpeur ;
 *   - Creneau : G2, G5, G7 — les places d'un espace sur un créneau, vues du comptoir.
 * Une policy : DefectionALAbsence (Creneau → Grimpeur).
 * Un domain service : CalculDesEntreesPrevues (tarifs, G6).
 *
 * Réserver = deux commandes : Creneau.retenirPlace (la place, ressource rare) puis
 * Grimpeur.reserver ; si la seconde refuse, la place est libérée (H9).
 */
package fr.td.reservation;
