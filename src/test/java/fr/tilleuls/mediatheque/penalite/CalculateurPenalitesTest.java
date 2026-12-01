package fr.tilleuls.mediatheque.penalite;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculateurPenalitesTest {

    private static final LocalDate RETOUR_PREVU = LocalDate.of(2026, 3, 10);

    private final GrilleTarifaire grille = new GrilleTarifaire(
            Map.of(TypeDocument.LIVRE, new BigDecimal("0.20"),
                   TypeDocument.DVD, new BigDecimal("0.30")),
            new BigDecimal("5.00"),
            3);

    private final CalculateurPenalites calculateur = new CalculateurPenalites(grille);

    private final Adherent adulte = new Adherent("A-0042", "Jeanne Martin", Categorie.ADULTE);

    private Emprunt empruntDe(TypeDocument type) {
        Document document = new Document("D-0001", "Un document", type);
        return new Emprunt(adulte, document, RETOUR_PREVU.minusDays(type.dureeEmpruntJours()), RETOUR_PREVU);
    }

    @Test
    void pas_de_penalite_si_le_document_est_rendu_a_temps() {
        assertEquals(new BigDecimal("0.00"), calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU));
    }

    @Test
    void pas_de_penalite_si_le_document_est_rendu_en_avance() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.minusDays(4)));
    }

    @Test
    void pas_de_penalite_a_la_limite_des_jours_de_tolerance() {
        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.plusDays(2)));
    }

    @Test
    void pas_de_penalite_au_seuil_exact_meme_si_le_tarif_est_absent() {
        GrilleTarifaire grilleSansTarif = new GrilleTarifaire(
                Map.of(), new BigDecimal("5.00"), 3);
        CalculateurPenalites calculateurSansTarif = new CalculateurPenalites(grilleSansTarif);

        assertEquals(new BigDecimal("0.00"),
                calculateurSansTarif.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.plusDays(3)));
    }

    @Test
    void trois_jours_de_retard_ne_sont_pas_factures_pour_mme_lefevre() {
        Adherent adulte = new Adherent("A-1187", "Martine Lefèvre", Categorie.ADULTE);
        Document livre = new Document("L-0001", "Le Petit Prince", TypeDocument.LIVRE);
        LocalDate retourPrevu = LocalDate.of(2026, 10, 13);
        Emprunt emprunt = new Emprunt(adulte, livre, retourPrevu.minusDays(21), retourPrevu);

        assertEquals(new BigDecimal("0.00"),
                calculateur.calculer(emprunt, LocalDate.of(2026, 10, 16)));
    }

    @Test
    void facture_le_premier_jour_au_dela_de_la_tolerance() {
        assertEquals(new BigDecimal("0.20"),
                calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.plusDays(4)));
    }

    @Test
    void facture_uniquement_les_jours_au_dela_de_la_tolerance() {
        assertEquals(new BigDecimal("0.40"),
                calculateur.calculer(empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.plusDays(5)));
    }

    @Test
    void applique_le_tarif_correspondant_au_type_de_document() {
        assertEquals(new BigDecimal("0.30"),
                calculateur.calculer(empruntDe(TypeDocument.DVD), RETOUR_PREVU.plusDays(4)));
    }

    @Test
    void un_enfant_ne_paie_jamais_de_penalite() {
        Adherent enfant = new Adherent("E-0007", "Léo Martin", Categorie.ENFANT);
        Document livre = new Document("L-0001", "Le Petit Prince", TypeDocument.LIVRE);
        Emprunt emprunt = new Emprunt(enfant, livre, RETOUR_PREVU.minusDays(21), RETOUR_PREVU);

        assertEquals(new BigDecimal("0.00"), calculateur.calculer(emprunt, RETOUR_PREVU.plusDays(20)));
    }

    @Test
    void la_penalite_est_plafonnee() {
        assertEquals(new BigDecimal("5.00"),
                calculateur.calculer(empruntDe(TypeDocument.DVD), RETOUR_PREVU.plusDays(60)));
    }

    @Test
    void arrondit_le_montant_a_deux_decimales() {
        GrilleTarifaire grilleAvecTarifNonArrondi = new GrilleTarifaire(
                Map.of(TypeDocument.LIVRE, new BigDecimal("0.335")),
                new BigDecimal("5.00"),
                3);
        CalculateurPenalites calculateurAvecTarifNonArrondi =
                new CalculateurPenalites(grilleAvecTarifNonArrondi);

        assertEquals(new BigDecimal("0.34"),
                calculateurAvecTarifNonArrondi.calculer(
                        empruntDe(TypeDocument.LIVRE), RETOUR_PREVU.plusDays(4)));
    }
}
