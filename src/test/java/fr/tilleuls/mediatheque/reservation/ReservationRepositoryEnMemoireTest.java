package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Reservation;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReservationRepositoryEnMemoireTest {

    @Test
    void deLAdherent_ne_retourne_que_ses_reservations() {
        ReservationRepositoryEnMemoire repository = new ReservationRepositoryEnMemoire();
        Adherent premier = new Adherent("A-0042", "Jeanne Martin", Categorie.ADULTE);
        Adherent second = new Adherent("A-0051", "Paul Durand", Categorie.ADULTE);
        LocalDate aujourdHui = LocalDate.of(2026, 11, 10);

        repository.enregistrer(new Reservation(premier, livre("L-0001"), aujourdHui));
        repository.enregistrer(new Reservation(second, livre("L-0002"), aujourdHui));
        repository.enregistrer(new Reservation(premier, livre("L-0003"), aujourdHui));

        List<Reservation> reservations = repository.deLAdherent(premier.numero());

        assertEquals(2, reservations.size());
        assertEquals("L-0001", reservations.get(0).document().code());
        assertEquals("L-0003", reservations.get(1).document().code());
    }

    private static Document livre(String code) {
        return new Document(code, "Livre " + code, TypeDocument.LIVRE);
    }
}
