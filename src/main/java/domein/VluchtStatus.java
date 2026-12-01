package domein;

// Wordt in de databank als tekst opgeslagen via @Enumerated(EnumType.STRING) in Vlucht.
// Deze status is ook de property die de Observer (PropertyChangeSupport) bewaakt.
public enum VluchtStatus {
    GEPLAND, BOARDING, VERTROKKEN, GELAND, VERTRAAGD, GEANNULEERD
}
