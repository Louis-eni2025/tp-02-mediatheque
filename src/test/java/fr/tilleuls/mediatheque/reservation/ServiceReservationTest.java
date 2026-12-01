package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepositoryEnMemoire;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.StatutReservation;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceReservationTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private final ReservationRepositoryEnMemoire reservations = new ReservationRepositoryEnMemoire();
    private final EmpruntRepositoryEnMemoire emprunts = new EmpruntRepositoryEnMemoire();

    @Test
    void R1_un_document_emprunte_peut_etre_reserve() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 10);
        Adherent adulte = adulte("A-0042");
        Document livre = livre("L-0001");
        emprunts.enregistrer(emprunt(adulte, livre, aujourdHui));
        ServiceReservation service = serviceAu(aujourdHui);

        Reservation reservation = service.reserver(adulte, livre);

        assertEquals(adulte, reservation.adherent());
        assertEquals(livre, reservation.document());
        assertEquals(aujourdHui, reservation.dateReservation());
        assertEquals(StatutReservation.EN_ATTENTE, reservation.statut());
        assertEquals(1, reservations.toutes().size());
    }

    @Test
    void R1_un_document_disponible_ne_peut_pas_etre_reserve() {
        Adherent adulte = adulte("A-0042");
        Document livre = livre("L-0001");
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));

        ReservationRefuseeException refus = assertThrows(
                ReservationRefuseeException.class,
                () -> service.reserver(adulte, livre));

        assertTrue(refus.getMessage().contains(livre.code()));
        assertTrue(refus.getMessage().toLowerCase().contains("emprunt"));
        assertTrue(reservations.toutes().isEmpty());
    }

    @Test
    void R2_un_adherent_ne_peut_pas_reserver_deux_fois_le_meme_document_en_attente() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 10);
        Adherent adulte = adulte("A-0042");
        Document livre = livre("L-0001");
        emprunts.enregistrer(emprunt(adulte, livre, aujourdHui));
        ServiceReservation service = serviceAu(aujourdHui);
        service.reserver(adulte, livre);

        ReservationRefuseeException refus = assertThrows(
                ReservationRefuseeException.class,
                () -> service.reserver(adulte, livre));

        assertTrue(refus.getMessage().contains(livre.code()));
        assertEquals(1, reservations.deLAdherent(adulte.numero()).size());
    }

    @Test
    void R2_un_adherent_ne_peut_pas_reserver_de_nouveau_un_document_deja_disponible() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 19);
        Adherent adulte = adulte("A-0042");
        Document livre = livre("L-0001");
        emprunts.enregistrer(emprunt(adulte, livre, aujourdHui.minusDays(10)));
        ServiceReservation service = serviceAu(aujourdHui);
        Reservation reservation = service.reserver(adulte, livre);
        service.documentRendu(livre);

        ReservationRefuseeException refus = assertThrows(
                ReservationRefuseeException.class,
                () -> service.reserver(adulte, livre));

        assertEquals(StatutReservation.DISPONIBLE, reservation.statut());
        assertTrue(refus.getMessage().contains(livre.code()));
    }

    @Test
    void R2_une_reservation_expiree_ne_fait_plus_obstacle_a_une_nouvelle_reservation() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 19);
        Adherent adulte = adulte("A-0042");
        Document livre = livre("L-0001");
        emprunts.enregistrer(emprunt(adulte, livre, aujourdHui.minusDays(10)));
        ServiceReservation service = serviceAu(aujourdHui);
        Reservation ancienne = service.reserver(adulte, livre);
        ancienne.expirer();

        Reservation nouvelle = service.reserver(adulte, livre);

        assertEquals(StatutReservation.EN_ATTENTE, nouvelle.statut());
        assertEquals(2, reservations.deLAdherent(adulte.numero()).size());
    }

    @Test
    void R3_un_adulte_peut_avoir_trois_reservations_en_cours() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 10);
        Adherent adulte = adulte("A-0042");
        ServiceReservation service = serviceAu(aujourdHui);

        for (int i = 1; i <= 3; i++) {
            Document livre = livre("L-000" + i);
            emprunts.enregistrer(emprunt(adulte, livre, aujourdHui));
            service.reserver(adulte, livre);
        }

        Document quatrième = livre("L-0004");
        emprunts.enregistrer(emprunt(adulte, quatrième, aujourdHui));
        ReservationRefuseeException refus = assertThrows(
                ReservationRefuseeException.class,
                () -> service.reserver(adulte, quatrième));

        assertTrue(refus.getMessage().contains("A-0042"));
        assertTrue(refus.getMessage().contains("3"));
    }

    @Test
    void R3_un_enfant_a_un_maximum_dune_reservation_en_cours() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 10);
        Adherent enfant = new Adherent("E-0007", "Léo Martin", Categorie.ENFANT);
        ServiceReservation service = serviceAu(aujourdHui);
        Document premier = livre("L-0101");
        emprunts.enregistrer(emprunt(enfant, premier, aujourdHui));
        service.reserver(enfant, premier);

        Document second = livre("L-0102");
        emprunts.enregistrer(emprunt(enfant, second, aujourdHui));
        ReservationRefuseeException refus = assertThrows(
                ReservationRefuseeException.class,
                () -> service.reserver(enfant, second));

        assertTrue(refus.getMessage().contains("E-0007"));
        assertTrue(refus.getMessage().contains("1"));
    }

    @Test
    void R3_les_reservations_expirees_ne_sont_plus_comptees_dans_le_quota() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 10);
        Adherent adulte = adulte("A-0042");
        ServiceReservation service = serviceAu(aujourdHui);

        for (int i = 1; i <= 3; i++) {
            Document livre = livre("L-020" + i);
            emprunts.enregistrer(emprunt(adulte, livre, aujourdHui));
            service.reserver(adulte, livre).expirer();
        }

        Document nouveauLivre = livre("L-0204");
        emprunts.enregistrer(emprunt(adulte, nouveauLivre, aujourdHui));

        Reservation nouvelle = service.reserver(adulte, nouveauLivre);

        assertEquals(StatutReservation.EN_ATTENTE, nouvelle.statut());
        assertEquals(4, reservations.deLAdherent(adulte.numero()).size());
    }

    @Test
    void R4_une_reservation_acceptee_est_en_attente() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 10);
        Adherent adulte = adulte("A-0042");
        Document livre = livre("L-0001");
        emprunts.enregistrer(emprunt(adulte, livre, aujourdHui));

        Reservation reservation = serviceAu(aujourdHui).reserver(adulte, livre);

        assertEquals(StatutReservation.EN_ATTENTE, reservation.statut());
    }

    @Test
    void R5_le_retour_met_la_reservation_la_plus_ancienne_a_disposition() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 19);
        Document livre = livre("L-0001");
        Adherent premier = adulte("A-0042");
        Adherent second = adulte("A-0051");
        emprunts.enregistrer(emprunt(premier, livre, aujourdHui.minusDays(10)));
        emprunts.enregistrer(emprunt(second, livre, aujourdHui.minusDays(10)));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        Reservation premiere = service.reserver(premier, livre);
        Reservation seconde = service.reserver(second, livre);

        Optional<Reservation> miseADisposition = serviceAu(aujourdHui).documentRendu(livre);

        assertTrue(miseADisposition.isPresent());
        assertEquals(premiere, miseADisposition.orElseThrow());
        assertEquals(StatutReservation.DISPONIBLE, premiere.statut());
        assertEquals(StatutReservation.EN_ATTENTE, seconde.statut());
    }

    @Test
    void R5_et_R7_aucune_reservation_en_attente_ne_produit_aucune_disposition() {
        Document livre = livre("L-0001");

        Optional<Reservation> miseADisposition =
                serviceAu(LocalDate.of(2026, 11, 19)).documentRendu(livre);

        assertTrue(miseADisposition.isEmpty());
    }

    @Test
    void R5_une_reservation_deja_disponible_ne_repasse_pas_en_tete_de_la_file() {
        LocalDate aujourdHui = LocalDate.of(2026, 11, 19);
        Document livre = livre("L-0001");
        Adherent premiere = adulte("A-0042");
        Adherent suivante = adulte("A-0051");
        emprunts.enregistrer(emprunt(premiere, livre, aujourdHui.minusDays(10)));
        emprunts.enregistrer(emprunt(suivante, livre, aujourdHui.minusDays(10)));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        Reservation disponible = service.reserver(premiere, livre);
        disponible.mettreADisposition(LocalDate.of(2026, 11, 24));
        Reservation enAttente = service.reserver(suivante, livre);

        Optional<Reservation> miseADisposition =
                serviceAu(aujourdHui).documentRendu(livre);

        assertTrue(miseADisposition.isPresent());
        assertEquals(enAttente, miseADisposition.orElseThrow());
        assertEquals(StatutReservation.DISPONIBLE, enAttente.statut());
        assertEquals(StatutReservation.DISPONIBLE, disponible.statut());
    }

    @Test
    void R6_la_date_limite_est_le_jour_du_retour_plus_trois_jours() {
        LocalDate jeudi = LocalDate.of(2026, 11, 19);
        Document livre = livre("L-0001");
        Adherent adulte = adulte("A-0042");
        emprunts.enregistrer(emprunt(adulte, livre, jeudi.minusDays(10)));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adulte, livre);

        Reservation miseADisposition =
                serviceAu(jeudi).documentRendu(livre).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 24), miseADisposition.dateLimiteRetrait());
    }

    @Test
    void R6_une_date_limite_tombant_le_dimanche_est_reporte_le_mardi() {
        LocalDate retour = LocalDate.of(2026, 11, 19);
        Document livre = livre("L-0001");
        Adherent adulte = adulte("A-0042");
        emprunts.enregistrer(emprunt(adulte, livre, retour.minusDays(10)));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adulte, livre);

        Reservation miseADisposition =
                serviceAu(retour).documentRendu(livre).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 24), miseADisposition.dateLimiteRetrait());
    }

    @Test
    void R6_une_date_limite_tombant_le_lundi_est_reporte_le_mardi() {
        LocalDate retour = LocalDate.of(2026, 11, 20);
        Document livre = livre("L-0001");
        Adherent adulte = adulte("A-0042");
        emprunts.enregistrer(emprunt(adulte, livre, retour.minusDays(10)));
        ServiceReservation service = serviceAu(LocalDate.of(2026, 11, 10));
        service.reserver(adulte, livre);

        Reservation miseADisposition =
                serviceAu(retour).documentRendu(livre).orElseThrow();

        assertEquals(LocalDate.of(2026, 11, 24), miseADisposition.dateLimiteRetrait());
    }

    @Test
    void R8_une_reservation_disponible_reste_valable_a_sa_date_limite_incluse() {
        LocalDate mardi = LocalDate.of(2026, 11, 24);
        Document livre = livre("L-0001");
        Adherent adulte = adulte("A-0042");
        emprunts.enregistrer(emprunt(adulte, livre, mardi.minusDays(15)));
        ServiceReservation enAttente = serviceAu(LocalDate.of(2026, 11, 10));
        Reservation disponible = enAttente.reserver(adulte, livre);
        disponible.mettreADisposition(LocalDate.of(2026, 11, 24));

        var expendees = serviceAu(mardi).expirerReservations();

        assertTrue(expendees.isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, disponible.statut());
    }

    @Test
    void R8_et_R9_le_lendemain_expires_la_reservation_et_sert_la_suivante() {
        LocalDate jeudiRetour = LocalDate.of(2026, 11, 19);
        LocalDate mercrediExpiration = LocalDate.of(2026, 11, 25);
        Document livre = livre("L-0001");
        Adherent petit = adulte("A-0042");
        Adherent leroy = adulte("A-0051");
        emprunts.enregistrer(emprunt(petit, livre, jeudiRetour.minusDays(10)));
        emprunts.enregistrer(emprunt(leroy, livre, jeudiRetour.minusDays(10)));
        ServiceReservation avantRetour = serviceAu(LocalDate.of(2026, 11, 10));
        Reservation reservationPetit = avantRetour.reserver(petit, livre);
        Reservation reservationLeroy = avantRetour.reserver(leroy, livre);

        ServiceReservation auRetour = serviceAu(jeudiRetour);
        auRetour.documentRendu(livre);
        assertEquals(LocalDate.of(2026, 11, 24), reservationPetit.dateLimiteRetrait());

        var expendees = serviceAu(mercrediExpiration).expirerReservations();

        assertEquals(1, expendees.size());
        assertEquals(reservationPetit, expendees.getFirst());
        assertEquals(StatutReservation.EXPIREE, reservationPetit.statut());
        assertEquals(StatutReservation.DISPONIBLE, reservationLeroy.statut());
        assertEquals(LocalDate.of(2026, 11, 28), reservationLeroy.dateLimiteRetrait());
    }

    @Test
    void R1_a_R9_exemple_complet_des_miserables() {
        Document livresMisérables = livre("L-0001");
        Adherent petit = adulte("A-0042");
        Adherent leroy = adulte("A-0051");
        Adherent dupont = adulte("A-0063");
        emprunts.enregistrer(emprunt(dupont, livresMisérables, LocalDate.of(2026, 11, 1)));

        ServiceReservation mardi10 = serviceAu(LocalDate.of(2026, 11, 10));
        Reservation reservationPetit = mardi10.reserver(petit, livresMisérables);

        ServiceReservation jeudi12 = serviceAu(LocalDate.of(2026, 11, 12));
        Reservation reservationLeroy = jeudi12.reserver(leroy, livresMisérables);

        assertEquals(StatutReservation.EN_ATTENTE, reservationPetit.statut());
        assertEquals(StatutReservation.EN_ATTENTE, reservationLeroy.statut());

        ServiceReservation jeudi19 = serviceAu(LocalDate.of(2026, 11, 19));
        Reservation miseADisposition =
                jeudi19.documentRendu(livresMisérables).orElseThrow();

        assertEquals(reservationPetit, miseADisposition);
        assertEquals(LocalDate.of(2026, 11, 24), reservationPetit.dateLimiteRetrait());

        var expendees = serviceAu(LocalDate.of(2026, 11, 25)).expirerReservations();

        assertEquals(1, expendees.size());
        assertEquals(reservationPetit, expendees.getFirst());
        assertEquals(StatutReservation.EXPIREE, reservationPetit.statut());
        assertEquals(StatutReservation.DISPONIBLE, reservationLeroy.statut());
        assertEquals(LocalDate.of(2026, 11, 28), reservationLeroy.dateLimiteRetrait());
    }

    private ServiceReservation serviceAu(LocalDate jour) {
        return new ServiceReservation(reservations, emprunts, horlogeAu(jour));
    }

    private static Clock horlogeAu(LocalDate jour) {
        return Clock.fixed(jour.atStartOfDay(PARIS).toInstant(), PARIS);
    }

    private static Adherent adulte(String numero) {
        return new Adherent(numero, "Adhérent " + numero, Categorie.ADULTE);
    }

    private static Document livre(String code) {
        return new Document(code, "Livre " + code, TypeDocument.LIVRE);
    }

    private static Emprunt emprunt(Adherent adherent, Document document, LocalDate date) {
        return new Emprunt(adherent, document, date,
                date.plusDays(document.type().dureeEmpruntJours()));
    }
}
