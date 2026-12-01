package fr.tilleuls.mediatheque.reservation;

import fr.tilleuls.mediatheque.emprunt.EmpruntRepository;
import fr.tilleuls.mediatheque.model.Adherent;
import fr.tilleuls.mediatheque.model.Categorie;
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

        boolean dejaReserve = reservations.deLAdherent(adherent.numero()).stream()
                .anyMatch(reservation -> reservation.document().code().equals(document.code())
                        && reservation.statut() != StatutReservation.EXPIREE);
        if (dejaReserve) {
            throw new ReservationRefuseeException(
                    "Le document " + document.code() + " est déjà réservé par cet adhérent");
        }

        long reservationsEnCours = reservations.deLAdherent(adherent.numero()).stream()
                .filter(reservation -> reservation.statut() != StatutReservation.EXPIREE)
                .count();
        int quotaReservation = adherent.categorie() == Categorie.ENFANT ? 1 : 3;
        if (reservationsEnCours >= quotaReservation) {
            throw new ReservationRefuseeException(
                    "Quota atteint : " + quotaReservation + " réservation"
                            + (quotaReservation > 1 ? "s" : "") + " maximum pour cet adhérent");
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

        Reservation reservation = plusAncienne.get();
        reservation.mettreADisposition(dateLimiteRetrait(LocalDate.now(horloge)));
        return Optional.of(reservation);
    }

    /**
     * US 3 : traitement lancé chaque matin par l'accueil.
     *
     * @return les réservations qui viennent d'expirer
     */
    public List<Reservation> expirerReservations() {
        LocalDate aujourdhui = LocalDate.now(horloge);
        List<Reservation> expirees = reservations.toutes().stream()
                .filter(reservation -> reservation.statut() == StatutReservation.DISPONIBLE)
                .filter(reservation -> aujourdhui.isAfter(reservation.dateLimiteRetrait()))
                .toList();

        for (Reservation expiree : expirees) {
            expiree.expirer();

            reservations.duDocument(expiree.document().code()).stream()
                    .filter(reservation -> reservation.statut() == StatutReservation.EN_ATTENTE)
                    .findFirst()
                    .ifPresent(suivante -> suivante.mettreADisposition(dateLimiteRetrait(aujourdhui)));
        }

        return expirees;
    }

    private static LocalDate dateLimiteRetrait(LocalDate dateRetour) {
        LocalDate dateLimite = dateRetour.plusDays(3);
        while (dateLimite.getDayOfWeek() == DayOfWeek.SUNDAY
                || dateLimite.getDayOfWeek() == DayOfWeek.MONDAY) {
            dateLimite = dateLimite.plusDays(1);
        }
        return dateLimite;
    }
}
