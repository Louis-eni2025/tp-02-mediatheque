package fr.tilleuls.mediatheque.emprunt;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmpruntRepositoryEnMemoireTest {

    @Test
    void compte_uniquement_les_emprunts_de_l_adherent_demande() {
        EmpruntRepositoryEnMemoire repository = new EmpruntRepositoryEnMemoire();
        Adherent adherent = new Adherent("A-0042", "Jeanne Martin", Categorie.ADULTE);
        Adherent autreAdherent = new Adherent("A-0051", "Paul Durand", Categorie.ADULTE);
        LocalDate aujourdHui = LocalDate.of(2026, 12, 1);

        repository.enregistrer(emprunt(adherent, "L-0001", aujourdHui));
        repository.enregistrer(emprunt(adherent, "L-0002", aujourdHui));
        repository.enregistrer(emprunt(autreAdherent, "L-0003", aujourdHui));

        assertEquals(2, repository.nombreEmpruntsEnCours(adherent.numero()));
    }

    private static Emprunt emprunt(Adherent adherent, String codeDocument, LocalDate date) {
        Document document = new Document(codeDocument, "Livre " + codeDocument, TypeDocument.LIVRE);
        return new Emprunt(adherent, document, date, date.plusDays(TypeDocument.LIVRE.dureeEmpruntJours()));
    }
}
