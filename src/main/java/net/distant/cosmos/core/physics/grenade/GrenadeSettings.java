package net.distant.cosmos.core.physics.grenade;

public final class GrenadeSettings {

    // all the grenade tuning in one place. everything is ticks (20 = 1 sec) unless it says otherwise
    // stage 1: after it rests for a bit it floats up
    public static final int FLOAT_DELAY_TICKS = 40;
    public static final int FLOAT_AGE_TICKS = 120;
    public static final double FLOAT_SPEED = 0.02;
    public static final double FLOAT_MAX_RISE = 1.5;
    public static final float FLOAT_LEVEL_BLEND = 0.06f;

    // stage 2: bobs up and down at the top before it goes off
    public static final double BOB_AMPLITUDE = 0.25;
    public static final int BOB_HOLD_TICKS = 30;
    public static final double BOB_SPEED = Math.PI / BOB_HOLD_TICKS;

    // stage 3: the collapse animation (expand, spin, shrink) before the real black hole starts
    public static final int EXPAND_TICKS = 12;
    public static final int SPIN_TICKS = 30;
    public static final int SHRINK_TICKS = 40;
    public static final float EXPAND_LEVEL_BLEND=0.3f;

    public static final float SPIN_CRUISE_SPEED = 8f;
    public static final float SPIN_FAST_SPEED = 60f;
    public static final float BLACKHOLE_SLOW_SPIN = 2f;

    // stage 4: the black hole. grow, hold, shrink, then drain until the flying blocks are gone
    public static final int BLACKHOLE_GROW_TICKS = 140;
    public static final int BLACKHOLE_HOLD_TICKS = 50;
    public static final int BLACKHOLE_SHRINK_TICKS = 30;
    public static final float BLACKHOLE_MAX_SCALE = 16.5f;
    public static final double BLACKHOLE_RADIUS_PER_SCALE = 0.375;
    public static final double HORIZON_FRACTION = 0.25;

    // suction: how far it eats blocks and how fast. block speeds are per tick
    public static final double SUCK_RADIUS = 10.0;
    public static final double EVENT_HORIZON_RADIUS = 0.6;

    public static final int BLOCKS_PER_TICK = 10;
    public static final int HOLD_BLOCK_MULTIPLIER = 2;
    public static final int DRAIN_TICKS = 80;
    public static final int SCAN_CELLS_PER_TICK = 600;
    public static final int MAX_FLYING_BLOCKS = 90;
    public static final int LAUNCH_INTERVAL = 3;

    public static final double BLOCK_START_SPEED = 0.35;
    public static final double BLOCK_SPEED_GAIN = 0.03;
    public static final double BLOCK_PULL = 1.4;
    public static final double BLOCK_MAX_SPEED = 1.6;
    public static final double BLOCK_DISCARD_RADIUS = 1.2;
    public static final int BLOCK_SYNC_INTERVAL = 4;

    // a few lucky blocks orbit the hole for a while before falling in
    public static final int MAX_ORBITING_BLOCKS = 5;
    public static final float ORBIT_CHANCE = 0.04f;
    public static final double ORBIT_RADIUS_FACTOR = 1.25;
    public static final double ORBIT_MIN_GAP = 2.0;
    public static final double ORBIT_ANGULAR_SPEED = 0.07;
    public static final int ORBIT_MIN_TICKS = 50;
    public static final int ORBIT_EXTRA_TICKS = 70;
    public static final float ORBIT_END_SCALE = 9f;
    public static final int ORBIT_EXIT_AGE = 15;

    // two black holes close enough merge, the bigger one swallows the smaller one and grows
    public static final double MERGE_PULL_RANGE = 3.0;
    public static final double MERGE_SWALLOW_FRACTION = 0.5;
    public static final double MERGE_DRIFT_SPEED = 0.2;
    public static final double MERGE_DOOM_PULL = 0.35;
    public static final int MERGE_DOOM_TICKS = 10;
    public static final int MERGE_EXTRA_HOLD_TICKS = 20;
    public static final float MERGE_MAX_GROWTH = 2.75f;
    public static final float MERGE_GROWTH_BLEND = 0.1f;
    public static final float MERGE_MIN_SCALE = 4f;
    public static final float MERGE_ABSORB = 0.6f;

    // at the end a few surface blocks get thrown in as a finale
    public static final int FINALE_BLOCK_COUNT = 3;
    public static final int FINALE_DELAY_TICKS = 1;
    public static final int FINALE_GAP_TICKS = 3;
    public static final int FINALE_HEAD_START = 10;
    public static final int FINALE_PICK_RADIUS = 14;
    public static final double FINALE_MIN_DISTANCE = 9.5;

    private GrenadeSettings() {}
}