package ui;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/**
 * De "view" van het Observer-patroon, in de console. Vlucht is het model
 * (subject, met PropertyChangeSupport), ConsoleApp/DomeinController is de
 * controller (wijzigt het model), en deze klasse is de view: ze wordt
 * verwittigd en toont de wijziging.
 * propertyChange wordt opgeroepen door firePropertyChange in Vlucht.setStatus.
 * Het event bevat zelf de naam van de property en de oude en nieuwe waarde,
 * dus deze klasse hoeft niet te weten wie het subject is. Ze onthoudt enkel
 * welke vlucht ze volgt, zodat de melding duidelijk is wanneer je meerdere
 * vluchten volgt, zonder de entiteit Vlucht te moeten kennen.
 */
public class VluchtStatusConsoleView implements PropertyChangeListener {

    private final String sleutel;

    /**
     * Onthoudt de sleutel van de gevolgde vlucht, om in de melding te tonen.
     */
    public VluchtStatusConsoleView(String sleutel) {
        this.sleutel = sleutel;
    }

    /**
     * Toont een melding zodra de property "status" wijzigt.
     */
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals("status")) {
            System.out.printf(">>> MELDING vlucht %s: status gewijzigd van %s naar %s%n",
                    sleutel, evt.getOldValue(), evt.getNewValue());
        }
    }
}
