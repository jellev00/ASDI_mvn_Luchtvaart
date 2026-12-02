package domein;

// Wordt in de databank als tekst opgeslagen via @Enumerated(EnumType.STRING) in Vlucht.
// Deze status is ook de property die de Observer (PropertyChangeSupport) bewaakt.
public enum VluchtStatus {
    GEPLAND, BOARDING, VERTROKKEN, GELAND, VERTRAAGD, GEANNULEERD;

    /*
     * FASE 5: welke statusovergangen zijn toegelaten?
     *
     *   GEPLAND    -> BOARDING, VERTRAAGD, GEANNULEERD
     *   VERTRAAGD  -> BOARDING, VERTRAAGD (opnieuw vertraagd), GEANNULEERD
     *   BOARDING   -> VERTROKKEN, VERTRAAGD, GEANNULEERD
     *   VERTROKKEN -> GELAND
     *   GELAND, GEANNULEERD -> niets meer (eindstatus)
     *
     * De regel staat in de enum zelf: het object dat de kennis heeft, voert de
     * verwerking uit (stap 1 van het stappenplan uit de Collections-les).
     * switch-expressie: de compiler controleert dat ELKE constante behandeld wordt.
     */
    public boolean kanOvergaanNaar(VluchtStatus nieuweStatus) {
        if (nieuweStatus == null) {
            return false;
        }
        return switch (this) {
            case GEPLAND, VERTRAAGD -> nieuweStatus == BOARDING
                    || nieuweStatus == VERTRAAGD || nieuweStatus == GEANNULEERD;
            case BOARDING -> nieuweStatus == VERTROKKEN
                    || nieuweStatus == VERTRAAGD || nieuweStatus == GEANNULEERD;
            case VERTROKKEN -> nieuweStatus == GELAND;
            case GELAND, GEANNULEERD -> false;
        };
    }

    // FASE 5: enkel op een geplande of vertraagde vlucht kan je nog boeken
    public boolean isBoekbaar() {
        return this == GEPLAND || this == VERTRAAGD;
    }
}
