package de.drhadrian.oRadial.menu;

/**
 * The floating entities of one opened menu, as only its viewer sees them. Every method except
 * {@link #remove()} runs on the viewer's thread.
 */
public interface MenuView {

    /** Grows the entries from nothing to their size (called on the tick after they were spawned). */
    void appear();

    /** Highlights {@code now} and un-highlights {@code previous} (-1: none). */
    void hover(int previous, int now);

    /** Whether this thread owns every entity of the menu (Folia: they are in the viewer's region). */
    boolean owned();

    /** Removes every entity; safe from any thread. */
    void remove();
}
