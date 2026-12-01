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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceReservationTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 25);

    private final ReservationRepositoryEnMemoire reservations = new ReservationRepositoryEnMemoire();
    private final EmpruntRepositoryEnMemoire emprunts = new EmpruntRepositoryEnMemoire();
    private final ServiceReservation service = serviceAu(AUJOURDHUI);

    private final Adherent adulte = new Adherent("A-0042", "Jeanne Martin", Categorie.ADULTE);

    @Test
    void R1_refuse_la_reservation_d_un_document_disponible() {
        Document document = livre("L-0001");

        ReservationRefuseeException refus = assertThrows(ReservationRefuseeException.class,
                () -> service.reserver(adulte, document));

        assertTrue(refus.getMessage().toLowerCase().contains("emprunt"));
    }

    @Test
    void R2_refuse_de_reserver_deux_fois_le_meme_document() {
        Document document = livre("L-0002");
        emprunter(adulte, document);
        service.reserver(adulte, document);

        ReservationRefuseeException refus = assertThrows(ReservationRefuseeException.class,
                () -> service.reserver(adulte, document));

        assertTrue(refus.getMessage().toLowerCase().contains("déjà"));
    }

    @Test
    void R3_un_adulte_ne_peut_pas_depasser_trois_reservations() {
        for (int i = 1; i <= 3; i++) {
            Document document = livre("L-010" + i);
            emprunter(adulte, document);
            service.reserver(adulte, document);
        }

        Document nouvelle = livre("L-0104");
        emprunter(adulte, nouvelle);

        ReservationRefuseeException refus = assertThrows(ReservationRefuseeException.class,
                () -> service.reserver(adulte, nouvelle));

        assertTrue(refus.getMessage().contains("3 réservations"));
    }

    @Test
    void R3_un_enfant_ne_peut_pas_depasser_une_reservation() {
        Adherent enfant = new Adherent("E-0007", "Léo Martin", Categorie.ENFANT);
        Document premier = livre("L-0201");
        emprunter(enfant, premier);
        service.reserver(enfant, premier);

        Document nouveau = livre("L-0202");
        emprunter(enfant, nouveau);

        ReservationRefuseeException refus = assertThrows(ReservationRefuseeException.class,
                () -> service.reserver(enfant, nouveau));

        assertTrue(refus.getMessage().contains("1 réservation"));
    }

    @Test
    void R4_une_reservation_acceptee_est_en_attente_et_conserve_lordre() {
        Document document = livre("L-0301");
        emprunter(adulte, document);
        Adherent autre = new Adherent("A-0051", "Paul Durand", Categorie.ADULTE);
        emprunter(autre, document);

        Reservation premiere = service.reserver(adulte, document);
        Reservation seconde = service.reserver(autre, document);

        assertEquals(List.of(premiere, seconde), reservations.duDocument(document.code()));
        assertEquals(StatutReservation.EN_ATTENTE, premiere.statut());
        assertEquals(StatutReservation.EN_ATTENTE, seconde.statut());
    }

    @Test
    void R5_la_plus_ancienne_reservation_est_mise_a_disposition_a_la_restitution() {
        Document document = livre("L-0401");
        emprunter(adulte, document);
        Adherent autre = new Adherent("A-0051", "Paul Durand", Categorie.ADULTE);
        emprunter(autre, document);

        Reservation premiere = service.reserver(adulte, document);
        Reservation seconde = service.reserver(autre, document);

        assertEquals(premiere, service.documentRendu(document).orElseThrow());
        assertEquals(StatutReservation.DISPONIBLE, premiere.statut());
        assertEquals(StatutReservation.EN_ATTENTE, seconde.statut());
    }

    @Test
    void R6_la_date_limite_de_retrait_est_reporte_e_au_mardi_si_elle_tombe_fermee() {
        Document document = livre("L-0501");
        emprunter(adulte, document);
        ServiceReservation serviceLe19Novembre = serviceAu(LocalDate.of(2026, 11, 19));
        Reservation reservation = serviceLe19Novembre.reserver(adulte, document);

        serviceLe19Novembre.documentRendu(document);

        assertEquals(LocalDate.of(2026, 11, 24), reservation.dateLimiteRetrait());
    }

    @Test
    void R7_une_restitution_sans_reservation_ne_retourne_rien() {
        Document document = livre("L-0601");

        assertTrue(service.documentRendu(document).isEmpty());
    }

    @Test
    void R8_une_reservation_reste_valable_jusqua_sa_date_limite_incluse() {
        Reservation reservation = new Reservation(adulte, livre("L-0701"), AUJOURDHUI);
        reservation.mettreADisposition(LocalDate.of(2026, 11, 25));
        reservations.enregistrer(reservation);
        ServiceReservation serviceALaLimite = serviceAu(LocalDate.of(2026, 11, 25));

        assertTrue(serviceALaLimite.expirerReservations().isEmpty());
        assertEquals(StatutReservation.DISPONIBLE, reservation.statut());
    }

    @Test
    void R8_une_reservation_expire_le_lendemain_de_la_date_limite() {
        Reservation reservation = new Reservation(adulte, livre("L-0801"), AUJOURDHUI);
        reservation.mettreADisposition(LocalDate.of(2026, 11, 24));
        reservations.enregistrer(reservation);

        assertEquals(List.of(reservation), service.expirerReservations());
        assertEquals(StatutReservation.EXPIREE, reservation.statut());
    }

    @Test
    void R9_apres_expiration_la_reservation_suivante_devient_disponible() {
        Document document = livre("L-0901");
        emprunter(adulte, document);
        Adherent suivant = new Adherent("A-0051", "Paul Durand", Categorie.ADULTE);
        emprunter(suivant, document);

        Reservation premiere = service.reserver(adulte, document);
        Reservation seconde = service.reserver(suivant, document);
        premiere.mettreADisposition(LocalDate.of(2026, 11, 24));

        ServiceReservation serviceExpiration = serviceAu(LocalDate.of(2026, 11, 25));
        List<Reservation> expirees = serviceExpiration.expirerReservations();

        assertEquals(List.of(premiere), expirees);
        assertEquals(StatutReservation.EXPIREE, premiere.statut());
        assertEquals(StatutReservation.DISPONIBLE, seconde.statut());
        assertEquals(LocalDate.of(2026, 11, 28), seconde.dateLimiteRetrait());
    }

    private void emprunter(Adherent adherent, Document document) {
        emprunts.enregistrer(new Emprunt(adherent, document, AUJOURDHUI.minusDays(7), AUJOURDHUI));
    }

    private ServiceReservation serviceAu(LocalDate date) {
        Clock clock = Clock.fixed(date.atStartOfDay(PARIS).toInstant(), PARIS);
        return new ServiceReservation(reservations, emprunts, clock);
    }

    private static Document livre(String code) {
        return new Document(code, "Le Petit Prince", TypeDocument.LIVRE);
    }
}
