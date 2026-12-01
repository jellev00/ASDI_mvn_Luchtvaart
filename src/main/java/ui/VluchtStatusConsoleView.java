package ui;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

/*
 * De "view" van het Observer-patroon (MVC_Observer.pdf), maar dan in de console.
 * - Vlucht is het model (subject, met PropertyChangeSupport)
 * - de DomeinController/StartUp is de controller (wijzigt het model)
 * - deze klasse is de view: ze wordt verwittigd en toont de wijziging.
 *
 * propertyChange wordt opgeroepen door firePropertyChange in Vlucht.setStatus.
 * Het event bevat zelf de naam van de property en de oude en nieuwe waarde,
 * dus deze klasse hoeft niet te weten wie het subject is.
 */
public class VluchtStatusConsoleView implements PropertyChangeListener {

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getPropertyName().equals("status")) {
            System.out.printf(">>> MELDING: status gewijzigd van %s naar %s%n",
                    evt.getOldValue(), evt.getNewValue());
        }
    }
}
