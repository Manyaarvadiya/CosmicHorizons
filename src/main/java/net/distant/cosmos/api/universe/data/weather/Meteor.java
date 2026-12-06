package net.distant.cosmos.api.universe.data.weather;

import net.distant.cosmos.api.universe.data.Defaults;

// higher documentation will be covered later when fix - making the editor
public class Meteor {

    public float shower = Defaults.METEOR_SHOWER; // 0 to 1 * 100 chance of it happening per timer
    public float crash = Defaults.METEOR_CRASH; // 0 to 1 * 100 chance of it happening per timer
    // ticks after which to roll the dice for the events
    public int timer = Defaults.METEOR_TIMER;
    // for the crash when big bunches appear
    public int bunches = Defaults.METEOR_BUNCHES;
    public int bunchSize = Defaults.METEOR_BUNCH_SIZE;
    // for the shower, they appear by default in both
    public int randoms = Defaults.METEOR_RANDOMS;
    // bool to check to render the trail or not
    public boolean atmosphere=Defaults.METEOR_ATMOSPHERE;
}