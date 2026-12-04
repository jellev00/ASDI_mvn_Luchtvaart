package domein;

/**
 * De mogelijke statussen van een vlucht. Wordt opgeslagen via
 * @Enumerated(EnumType.STRING) in Vlucht, en is tegelijk de property die het
 * Observer-patroon (PropertyChangeSupport in Vlucht) bewaakt.
 */
public enum VluchtStatus {
    GEPLAND, BOARDING, VERTROKKEN, GELAND, VERTRAAGD, GEANNULEERD;

    /**
     * Gaat na of de overgang van deze status naar nieuweStatus toegelaten is:
     * <pre>
     *   GEPLAND    -&gt; BOARDING, VERTRAAGD, GEANNULEERD
     *   VERTRAAGD  -&gt; BOARDING, VERTRAAGD (opnieuw vertraagd), GEANNULEERD
     *   BOARDING   -&gt; VERTROKKEN, VERTRAAGD, GEANNULEERD
     *   VERTROKKEN -&gt; GELAND
     *   GELAND, GEANNULEERD -&gt; niets meer (eindstatus)
     * </pre>
     * De regel staat in de enum zelf: het object dat de kennis heeft, voert de
     * verwerking uit. De switch-expressie laat de compiler controleren dat elke
     * constante behandeld wordt.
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

    /**
     * Geeft aan of er op een vlucht met deze status nog geboekt kan worden
     * (enkel GEPLAND of VERTRAAGD).
     */
    public boolean isBoekbaar() {
        return this == GEPLAND || this == VERTRAAGD;
    }
}
