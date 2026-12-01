package fr.tilleuls.mediatheque.ia;

import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
import fr.tilleuls.mediatheque.model.Document;
import fr.tilleuls.mediatheque.model.Emprunt;
import fr.tilleuls.mediatheque.model.TypeDocument;
import fr.tilleuls.mediatheque.penalite.CalculateurPenalites;
import fr.tilleuls.mediatheque.penalite.GrilleTarifaire;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CalculateurPenalitesTest {

    private static final LocalDate RETOUR_PREVU = LocalDate.of(2026, 3, 10);

    private CalculateurPenalites calculateur;
    private GrilleTarifaire grille;

    private final Adherent adulte =
            new Adherent("A-0042", "Jeanne Martin", Categorie.ADULTE);

    private final Adherent enfant =
            new Adherent("E-0007", "Léo Martin", Categorie.ENFANT);

    @BeforeEach
    void setUp() {
        grille = new GrilleTarifaire(
                Map.of(
                        TypeDocument.LIVRE, new BigDecimal("0.20"),
                        TypeDocument.DVD, new BigDecimal("0.30")
                ),
                new BigDecimal("5.00"),
                3
        );

        calculateur = new CalculateurPenalites(grille);
    }

    private Emprunt empruntDe(TypeDocument type) {
        Document document = new Document("D-0001", "Un document", type);

        return new Emprunt(
                adulte,
                document,
                RETOUR_PREVU.minusDays(type.dureeEmpruntJours()),
                RETOUR_PREVU
        );
    }

    @Test
    void aucunePenalitePourUnAdherentEnfant() {
        Document document = new Document(
                "L-0001", "Le Petit Prince", TypeDocument.LIVRE
        );

        Emprunt emprunt = new Emprunt(
                enfant, document,
                RETOUR_PREVU.minusDays(21),
                RETOUR_PREVU
        );

        BigDecimal resultat = calculateur.calculer(
                emprunt,
                LocalDate.of(2026, 3, 30)
        );

        assertEquals(new BigDecimal("0.00"), resultat);
    }

    @Test
    void aucunePenaliteSiEmpruntRenduAvantLaDatePrevue() {
        BigDecimal resultat = calculateur.calculer(
                empruntDe(TypeDocument.LIVRE),
                RETOUR_PREVU.minusDays(2)
        );

        assertEquals(new BigDecimal("0.00"), resultat);
    }

    @Test
    void aucunePenaliteSiEmpruntRenduLeJourPrevu() {
        BigDecimal resultat = calculateur.calculer(
                empruntDe(TypeDocument.LIVRE),
                RETOUR_PREVU
        );

        assertEquals(new BigDecimal("0.00"), resultat);
    }

    @Test
    void aucunePenalitePendantLesJoursDeTolerance() {
        BigDecimal resultat = calculateur.calculer(
                empruntDe(TypeDocument.LIVRE),
                RETOUR_PREVU.plusDays(2)
        );

        assertEquals(new BigDecimal("0.00"), resultat);
    }

    @Test
    void appliqueUnePenaliteApresLesJoursDeTolerance() {
        BigDecimal resultat = calculateur.calculer(
                empruntDe(TypeDocument.LIVRE),
                RETOUR_PREVU.plusDays(4)
        );

        assertEquals(new BigDecimal("0.20"), resultat);
    }

    @Test
    void plafonneLaPenaliteAuMontantMaximum() {
        BigDecimal resultat = calculateur.calculer(
                empruntDe(TypeDocument.DVD),
                RETOUR_PREVU.plusDays(60)
        );

        assertEquals(new BigDecimal("5.00"), resultat);
    }

    @Test
    void retourneUnMontantAvecDeuxDecimales() {
        BigDecimal resultat = calculateur.calculer(
                empruntDe(TypeDocument.LIVRE),
                RETOUR_PREVU.plusDays(4)
        );

        assertEquals(2, resultat.scale());
    }
}
