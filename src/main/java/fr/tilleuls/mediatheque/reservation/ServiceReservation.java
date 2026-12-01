package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepository;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.StatutReservation;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Réservations de documents. Règles métier : docs/SPEC_RESERVATION.md
 */
public class ServiceReservation {

    private final ReservationRepository reservations;
    private final EmpruntRepository emprunts;
    private final Clock horloge;

    public ServiceReservation(ReservationRepository reservations, EmpruntRepository emprunts, Clock horloge) {
        this.reservations = reservations;
        this.emprunts = emprunts;
        this.horloge = horloge;
    }

    /**
     * US 1 : un adhérent réserve un document.
     *
     * @throws ReservationRefuseeException si la réservation n'est pas possible
     */
    public Reservation reserver(Adherent adherent, Document document) {
        if (!emprunts.estEmprunte(document.code())) {
            throw new ReservationRefuseeException(
                    "Le document " + document.code() + " n'est pas actuellement emprunté");
        }

        boolean dejaReserve = reservations.duDocument(document.code()).stream()
                .anyMatch(reservation -> reservation.adherent().numero().equals(adherent.numero())
                        && reservationEstEnCours(reservation));
        if (dejaReserve) {
            throw new ReservationRefuseeException(
                    "L'adhérent " + adherent.numero()
                            + " a déjà une réservation en cours sur le document " + document.code());
        }

        int quota = adherent.categorie() == fr.tilleuls.mediatheque.model.Categorie.ENFANT ? 1 : 3;
        long reservationsEnCours = reservations.deLAdherent(adherent.numero()).stream()
                .filter(this::reservationEstEnCours)
                .count();
        if (reservationsEnCours >= quota) {
            throw new ReservationRefuseeException(
                    "Quota atteint pour l'adhérent " + adherent.numero()
                            + " (" + quota + " réservations en cours maximum)");
        }

        Reservation reservation = new Reservation(adherent, document, LocalDate.now(horloge));
        reservations.enregistrer(reservation);
        return reservation;
    }

    /**
     * US 2 : le document vient d'être rendu à l'accueil.
     *
     * @return la réservation mise à disposition, ou vide si personne n'attendait ce document
     */
    public Optional<Reservation> documentRendu(Document document) {
        Optional<Reservation> plusAncienne = reservations.duDocument(document.code()).stream()
                .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                .findFirst();

        if (plusAncienne.isEmpty()) {
            return Optional.empty();
        }

        Reservation reservation = plusAncienne.orElseThrow();
        LocalDate retour = LocalDate.now(horloge);
        reservation.mettreADisposition(premierJourDOuverture(retour.plusDays(3)));
        return Optional.of(reservation);
    }

    /**
     * US 3 : traitement lancé chaque matin par l'accueil.
     *
     * @return les réservations qui viennent d'expirer
     */
    public List<Reservation> expirerReservations() {
        LocalDate aujourdHui = LocalDate.now(horloge);
        List<Reservation> expirees = reservations.toutes().stream()
                .filter(reservation -> reservation.statut() == StatutReservation.DISPONIBLE)
                .filter(reservation -> reservation.dateLimiteRetrait().isBefore(aujourdHui))
                .toList();

        for (Reservation expiree : expirees) {
            expiree.expirer();

            reservations.duDocument(expiree.document().code()).stream()
                    .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                    .findFirst()
                    .ifPresent(reservation -> reservation.mettreADisposition(
                            premierJourDOuverture(aujourdHui.plusDays(3))));
        }

        return expirees;
    }

    private boolean reservationEstEnCours(Reservation reservation) {
        return reservation.statut() == StatutReservation.EN_ATTENTE
                || reservation.statut() == StatutReservation.DISPONIBLE;
    }

    public static LocalDate premierJourDOuverture(LocalDate date) {
        LocalDate jour = date;
        while (jour.getDayOfWeek() == DayOfWeek.SUNDAY
                || jour.getDayOfWeek() == DayOfWeek.MONDAY) {
            jour = jour.plusDays(1);
        }
        return jour;
    }
}
