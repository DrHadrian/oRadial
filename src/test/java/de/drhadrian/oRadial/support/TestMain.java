package de.drhadrian.oRadial.support;

import de.drhadrian.oRadial.Main;
import de.drhadrian.oRadial.menu.MenuViews;

/**
 * The real plugin with recorded menu views instead of display entities (MockBukkit doesn't
 * implement every display method).
 */
public class TestMain extends Main {

    private final FakeViews views = new FakeViews();

    @Override
    protected MenuViews views() {
        return this.views;
    }

    public FakeViews fakeViews() {
        return this.views;
    }
}
