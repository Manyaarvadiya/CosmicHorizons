package net.distant.cosmos.core.physics.grenade;

final class GrenadeFlight {

    // state of one grenade befor it turns into a black hole. floating = going up, bobbing = at the top
    // startY is where it started floating, the ceiling is startY + FLOAT_MAX_RISE
    boolean floating;
    boolean bobbing;
    double startY;
    int bobTicks;
    int ageTicks;
}
