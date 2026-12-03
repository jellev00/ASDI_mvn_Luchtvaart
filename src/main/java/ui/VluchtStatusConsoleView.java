package ui;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/*
 * De "view" van het Observer-patroon (MVC_Observer.pdf), maar dan in de console.
 * - Vlucht is het model (subject, met PropertyChangeSupport)
 * - de DomeinController/ConsoleApp is de controller (wijzigt het model)
 * - deze klasse is de view: ze wordt verwittigd en toont de wijziging.
 *
 * propertyChange wordt opgeroepen door firePropertyChange in Vlucht.setStatus.
 * Het event bevat zelf de naam van de property en de oude en nieuwe waarde,
 * dus deze klasse hoeft niet te weten wie het subject is.
 *
 * FASE 7: de view onthoudt welke vlucht ze volgt, zodat de melding in het menu
 * duidelijk is wanneer je meerdere vluchten volgt. Zo hoeft de view de entiteit
 * Vlucht niet te kennen (evt.getSource() zou een Vlucht-object zijn).
 */
public class VluchtStatusConsoleView implements PropertyChangeListener {

    private final String sleutel;

    public VluchtStatusConsoleView(String sleutel) {
        this.sleutel = sleutel;
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals("status")) {
            System.out.printf(">>> MELDING vlucht %s: status gewijzigd van %s naar %s%n",
                    sleutel, evt.getOldValue(), evt.getNewValue());
        }
    }
}
