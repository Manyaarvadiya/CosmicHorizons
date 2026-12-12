package net.distant.cosmos.core.entity.ship;

import net.distant.cosmos.core.capability.ship.PlayerRotationsProvider;
import net.distant.cosmos.api.physics.obb.ObbSource;
import net.distant.cosmos.api.ship.ShipBlueprint;
import net.distant.cosmos.api.ship.ShipBlueprints;
import net.distant.cosmos.core.ship.ShipFlightMemory;
import net.distant.cosmos.core.ship.collision.SpaceshipCollision;
import net.distant.cosmos.core.ship.controller.SpaceshipController;
import net.distant.cosmos.core.ship.hull.HullBox;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.distant.cosmos.core.suit.collision.OrientedBox;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;


// base entity of the rideable ships. The pilot client moves the ship and sends its position (acceptPilotPosition), the server only simulates ships without a pilot
// flight rules live in the controller and collision lives in SpaceshipCollision
public abstract class Spaceship extends Entity implements IEntityAdditionalSpawnData, ObbSource {


    private static final EntityDataAccessor<Quaternionf> ROTATIONS =
            SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.QUATERNION);
    private static final EntityDataAccessor<Quaternionf> ROTATIONS_O =
            SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.QUATERNION);

    private static final EntityDataAccessor<Float> THROTTLE =
            SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> REVERSE =
            SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SUPER =
            SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LANDING =
            SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> FLIGHT_VELOCITY =
            SynchedEntityData.defineId(Spaceship.class, EntityDataSerializers.VECTOR3);

    private static final ShipFlightPublisher PUBLISHER =
            new ShipFlightPublisher(THROTTLE, REVERSE, SUPER, LANDING, FLIGHT_VELOCITY);

    // the synced quat shows up as identity on the client first, the cache in getRotations covers that
    private static final float IDENTITY_THRESHOLD = 1e-4f;
    private static final double SPACE_IDLE_DRAG = 0.985D;
    // parked ships on a planet have no ground friction of their own, without this a nudge would slide them forever
    private static final double PLANET_IDLE_DRAG = 0.9D;
    private static final double RENDER_REACH = 6.0D;
    private static final double RENDER_DISTANCE = 256.0D;
    // 600 ticks, after that a deferred removal just gets discarded
    private static final int DEFER_LIMIT = 600;

    private int lerpSteps;
    private boolean clientRestored;
    private double interpolatedPositionX;
    private double interpolatedPositionY;
    private double interpolatedPositionZ;
    private double lerpYRot;
    private double lerpXRot;
    private Vec3 lastPilotPosition;
    private boolean handingOff;
    private int deferredAge;
    private boolean removalDeferred;
    private final ShipChunkTickets tickets = new ShipChunkTickets();
    private final ShipBlueprint blueprint;
    private SpaceshipController controller;

    private Quaternionf clientRotationCache = null;
    private Quaternionf clientRotationOCache = null;
    private Quaternionf localRotations = null;
    private Quaternionf localRotationsO = null;

    public Spaceship(EntityType<?> type, Level currentLevel) {
        super(type, currentLevel);
        this.blueprint = ShipBlueprints.of(type);
        advancedControl();
    }

    @Override
    // already standing when it shows up, otherwise summon / the item spawn it in flight mode first and the client plays the landing animation for a second. the tick check is just the backup
    public void onAddedToWorld() {
        super.onAddedToWorld();

        if (!this.level().isClientSide && !SpaceSuitMovement.isInSpace(this.level())) {
            markLanded();
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(ROTATIONS, new Quaternionf());
        this.entityData.define(ROTATIONS_O, new Quaternionf());
        this.entityData.define(THROTTLE, 0.0F);
        this.entityData.define(REVERSE, 0.0F);
        this.entityData.define(SUPER, 0.0F);
        this.entityData.define(LANDING, 0.0F);
        this.entityData.define(FLIGHT_VELOCITY, new Vector3f());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag shipSaveTag){
        if (shipSaveTag.contains("x")){
            setRotations(new Quaternionf(shipSaveTag.getFloat("x"), shipSaveTag.getFloat("y"), shipSaveTag.getFloat("z"), shipSaveTag.getFloat("w")));
            setRotationsO(new Quaternionf(shipSaveTag.getFloat("xO"), shipSaveTag.getFloat("yO"), shipSaveTag.getFloat("zO"), shipSaveTag.getFloat("wO")));
        }

        if (shipSaveTag.contains("flightLanding")) {
            this.entityData.set(LANDING, shipSaveTag.getFloat("flightLanding"));
        }
        if (shipSaveTag.contains("flightX")) {
            this.entityData.set(FLIGHT_VELOCITY, new Vector3f(shipSaveTag.getFloat("flightX"), shipSaveTag.getFloat("flightY"), shipSaveTag.getFloat("flightZ")));
            this.entityData.set(THROTTLE, shipSaveTag.getFloat("flightThrottle"));
            this.entityData.set(REVERSE, shipSaveTag.getFloat("flightReverse"));
            this.entityData.set(SUPER, shipSaveTag.getFloat("flightSuper"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag shipSaveTag){
        Quaternionf rotations = getRotations();
        Quaternionf rotationsO = getRotationsO();

        shipSaveTag.putFloat("x", rotations.x);
        shipSaveTag.putFloat("y", rotations.y);
        shipSaveTag.putFloat("z", rotations.z);
        shipSaveTag.putFloat("w", rotations.w);
        shipSaveTag.putFloat("xO", rotationsO.x);
        shipSaveTag.putFloat("yO", rotationsO.y);
        shipSaveTag.putFloat("zO", rotationsO.z);
        shipSaveTag.putFloat("wO", rotationsO.w);


        Vector3f flight = this.entityData.get(FLIGHT_VELOCITY);

        shipSaveTag.putFloat("flightX", flight.x);
        shipSaveTag.putFloat("flightY", flight.y);
        shipSaveTag.putFloat("flightZ", flight.z);
        shipSaveTag.putFloat("flightThrottle", this.entityData.get(THROTTLE));
        shipSaveTag.putFloat("flightReverse", this.entityData.get(REVERSE));
        shipSaveTag.putFloat("flightSuper", this.entityData.get(SUPER));
        shipSaveTag.putFloat("flightLanding", this.entityData.get(LANDING));
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buffer) {
        Quaternionf rotations = getRotations();
        Quaternionf rotationsO = getRotationsO();
        Vector3f flight = this.entityData.get(FLIGHT_VELOCITY);

        buffer.writeFloat(rotations.x);
        buffer.writeFloat(rotations.y);
        buffer.writeFloat(rotations.z);
        buffer.writeFloat(rotations.w);
        buffer.writeFloat(rotationsO.x);
        buffer.writeFloat(rotationsO.y);
        buffer.writeFloat(rotationsO.z);
        buffer.writeFloat(rotationsO.w);
        buffer.writeFloat(flight.x);
        buffer.writeFloat(flight.y);
        buffer.writeFloat(flight.z);
        buffer.writeFloat(this.entityData.get(THROTTLE));
        buffer.writeFloat(this.entityData.get(REVERSE));
        buffer.writeFloat(this.entityData.get(SUPER));
        buffer.writeFloat(this.entityData.get(LANDING));
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buffer){
        this.entityData.set(ROTATIONS, new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
        this.entityData.set(ROTATIONS_O, new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
        this.entityData.set(FLIGHT_VELOCITY, new Vector3f(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
        this.entityData.set(THROTTLE, buffer.readFloat());
        this.entityData.set(REVERSE, buffer.readFloat());
        this.entityData.set(SUPER, buffer.readFloat());
        this.entityData.set(LANDING, buffer.readFloat());
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);

        if (!resumesFlight()){
            centreLook(passenger);
        }

        restoreFlight();
    }


    @Override
    protected void removePassenger(Entity passenger) {
        Quaternionf seatedView = new Quaternionf(getRotations());
        boolean isLocalPilot = this.level().isClientSide && this.getControllingPassenger() == passenger && this.isControlledByLocalInstance();
        Quaternionf lastView = isLocalPilot ? ShipHandoff.takeSeated() : null;
        // dont touch the look if the player is just disconnecting
        boolean leaving = SpaceshipDismount.isDisconnecting(passenger);

        super.removePassenger(passenger);
        clientRestored = false;
        localRotations = null;
        localRotationsO=null;
        syncRider(passenger);

        if (!leaving) {
            SpaceshipDismount.align(this.level(), passenger, seatedView, lastView);
        }

        lastPilotPosition = null;

        if (!this.isRemoved()) {
            releaseFlight();
        }

        if (this.level().isClientSide && removalDeferred) {
            this.discard();
        }
    }

    @Override
    // shift right click puts the ship back into the inventory (when the blueprint has an item for it), only when nobody sits in it. normal right click boards
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            ItemStack packed = this.isVehicle() ? null : blueprint.newPackedStack();
            return packed == null ? InteractionResult.PASS : packAway(player, packed);
        }

        if (this.level().isClientSide) return InteractionResult.SUCCESS;

        return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    private InteractionResult packAway(Player player, ItemStack stack) {
        if(!this.level().isClientSide) {
            // creative usually has one already, dont fill the hotbar with copies
            boolean spare = player.getAbilities().instabuild && player.getInventory().contains(stack);
            if(!spare && !player.getInventory().add(stack)) player.drop(stack, false);
            this.level().playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.2F);
            this.discard();
        }

        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public ItemStack getPickedResult(HitResult target) {
        ItemStack packed = blueprint.newPackedStack();
        return packed != null ? packed : super.getPickedResult(target);
    }

    public ShipBlueprint getBlueprint() {
        return blueprint;
    }

    @Override
    protected void onBelowWorld() {
        if(!SpaceSuitMovement.isInSpace(this.level()) && !CosmosGravity.isCosmosDimension(this)) {
            super.onBelowWorld();
        }
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isAlwaysTicking() {
        // PersistentEntitySectionManager assumes isAlwaysTicking() is constant for an entity's lifetime and skips
        // startTracking/startTicking in updateChunkStatus when it returns true. Flipping this dynamically on mount
        // leaves RootVehicle ships permanently untracked on login outside spawn chunks, desyncing client & server.
        // Client-side ticking outside loaded chunks is already handled by ClientLevelShipTickMixin.
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    // order of work: unloaded chunk guard, deferred removal, interpolation, client flight restore, riders on remote clients just follow, then the controlled or idle
    // simulation, overlap resolution and publishing of the flight state to the synced data.
    public void tick() {
        // skip the tick on unloaded chunks
        if (!this.level().isClientSide && !this.level().hasChunkAt(this.blockPosition())) {
            return;
        }

        super.tick();

        if (removalDeferred && ++deferredAge > DEFER_LIMIT) {
            this.discard();
            return;
        }

        this.tickLerp();

        if (!this.level().isClientSide && !SpaceSuitMovement.isInSpace(this.level()) && this.entityData.get(LANDING) < 1.0F) {
            markLanded();
        }

        if(this.level().isClientSide && !clientRestored && this.isControlledByLocalInstance() && isFlightModeSynced()) {
            restoreClientFlight();
        }


        if (this.level().isClientSide && !this.isControlledByLocalInstance()) {
            getPassengers().forEach(this::syncRider);
            return;
        }

        if(hasControllingPassenger()) {
            controller.controlShip(this);

            // server doesnt move the ship when a player flies it, the client does and sends the pos (acceptPilotPosition)
            if(this.level().isClientSide || !(this.getControllingPassenger() instanceof Player)) {
                this.move(MoverType.PLAYER, this.getDeltaMovement());
            }
        }else{
            controller.idle();
            this.applyGravity();
            this.move(MoverType.SELF, this.getDeltaMovement());
        }
        resolveOverlap();


        if (hasControllingPassenger()) {
            if (!this.level().isClientSide) {
                PUBLISHER.publish(this.entityData, controller, this.getDeltaMovement());
            }
            rememberFlight();
        }


        getPassengers().forEach(this::syncRider);
        pushNearbyEntities();
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        if (!getPassengers().isEmpty() && getPassengers().get(0) instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    @Override
    public void lerpTo(double xValue, double yValue, double zValue, float yRot, float xRot, int steps, boolean teleport) {
        this.interpolatedPositionX = xValue;
        this.interpolatedPositionY = yValue;
        this.interpolatedPositionZ = zValue;
        this.lerpYRot = yRot;
        this.lerpXRot = xRot;
        // 10 is for ships somebody rides (smooth for the other viewers), an empty one uses the steps from the packet. 10 on a falling ship made it hang way behind the real position for a while
        this.lerpSteps = getPassengers().isEmpty() ? Math.max(steps, 1) : 10;
    }


    @Override
    public void lerpMotion(double xValue, double yValue, double zValue) {
        if (this.level().isClientSide && this.isControlledByLocalInstance()) {
            return;
        }

        super.lerpMotion(xValue, yValue, zValue);
    }

    public void deferRemoval() {
        removalDeferred = true;
    }

    public void keepAlive() {
        removalDeferred = false;
        deferredAge = 0;
    }

    public boolean isRemovalDeferred(){
        return removalDeferred;
    }

    public SpaceshipController getController() {
        return controller;
    }

    // serves the last non identity value while the synced one reads as identity, so a ship that has not synced yet does not flash upright for a frame
    public Quaternionf getRotations() {
        if(usesLocalRotation()) {
            return localRotations;
        }

        Quaternionf synced = this.entityData.get(ROTATIONS);
        if (this.level().isClientSide) {
            if(!isNearIdentity(synced)) {
                clientRotationCache = new Quaternionf(synced);
                return synced;
            }
            if (clientRotationCache != null) {
                return new Quaternionf(clientRotationCache);
            }
        }
        return synced;
    }

    public Quaternionf getRotations(float partialTicks) {
        return getRotationsO().slerp(getRotations(), partialTicks, new Quaternionf());
    }

    public Quaternionf getRotationsO(){
        if (usesLocalRotation()){
            return localRotationsO;
        }


        Quaternionf synced = this.entityData.get(ROTATIONS_O);
        if(this.level().isClientSide) {
            if (!isNearIdentity(synced)) {
                clientRotationOCache=new Quaternionf(synced);
                return synced;
            }
            if (clientRotationOCache != null) return new Quaternionf(clientRotationOCache);
        }
        return synced;
    }

    public void setRotationsO(Quaternionf rotationsO) {
        this.entityData.set(ROTATIONS_O, rotationsO);
    }

    public void setRotations(Quaternionf rotations) {
        if (this.level().isClientSide && this.isControlledByLocalInstance()){
            localRotationsO = new Quaternionf(getRotations());
            localRotations = rotations;
            return;
        }

        this.setRotationsO(getRotations());
        this.entityData.set(ROTATIONS, rotations);
    }

    // rotates the saved velocity with it so the ship keeps its heading after the handoff
    public void carryAcross(Quaternionf align) {
        Quaternionf rotation = new Quaternionf(align).mul(getRotations()).normalize();
        Vector3f saved = new Vector3f(this.entityData.get(FLIGHT_VELOCITY)).rotate(align);

        this.entityData.set(ROTATIONS_O, new Quaternionf(rotation));
        this.entityData.set(ROTATIONS, rotation);
        this.entityData.set(FLIGHT_VELOCITY, saved);
    }

    public void acceptPilotRotation(Quaternionf rotations){
        this.setRotations(rotations);
    }
    // the server never simulates a piloted ship, so its velocity is simply the step between two reported pilot positions
    public void acceptPilotPosition(double xValue, double yValue, double zValue, float yRot, float xRot) {
        if (lastPilotPosition != null) {
            this.setDeltaMovement(xValue - lastPilotPosition.x, yValue - lastPilotPosition.y, zValue - lastPilotPosition.z);
        }

        lastPilotPosition = new Vec3(xValue, yValue, zValue);
        this.absMoveTo(xValue, yValue, zValue, yRot, xRot);
        getPassengers().forEach(passenger -> positionRider(passenger, Entity::setPos));
    }

    public void beginHandoff() {
        handingOff = true;
    }

    public void endHandoff() {
        handingOff = false;
    }

    public boolean hasPilot() {
        return lastPilotPosition != null;
    }

    // last reported pilot position, or the ship position before the first report. ServerShipMoveMixin measures the jump from here
    public Vec3 pilotReference() {
        return lastPilotPosition != null ? lastPilotPosition : this.position();
    }

    public void holdPilotPosition(double xValue, double yValue, double zValue) {
        if (lastPilotPosition != null) {
            this.setDeltaMovement(xValue - lastPilotPosition.x, yValue - lastPilotPosition.y, zValue - lastPilotPosition.z);
        }

        lastPilotPosition = new Vec3(xValue, yValue, zValue);
    }

    public void reserveChunks(double xValue, double yValue, double zValue) {
        if (this.level() instanceof ServerLevel serverLevel) {
            tickets.reserve(serverLevel, new Vec3(xValue, yValue, zValue), lastPilotPosition);
        }
    }

    // legacy one is commented out below, not deleting it yet
    public void advancedControl() {
        controller = blueprint.newController();
    }

//    public void legacyControl() {
//        setRotations(new Quaternionf());
//        setYRot(0);
//        setXRot(0);
//        controller = new LegacyController();
//    }

//    public boolean hasEnoughSpaceFor(Entity entity) {
//        return entity.getBbWidth() < this.getBbWidth();
//    }

    public final Vector3f getPassengerPosition(Entity entity) {
        return getPassengerOffset(entity).rotate(getRotations());
    }

    public Vector3f getPassengerOffset(Entity entity){
        return blueprint.seatOffset();
    }

    public float getSpeed(){
        return 0.8F;
    }

    public float getThrottle(){
        if(this.level().isClientSide && this.isControlledByLocalInstance()) {
            return (float) controller.getThrottleLevel();
        }
        return this.entityData.get(THROTTLE);
    }

    public float getReverseLevel() {
        if (this.level().isClientSide && this.isControlledByLocalInstance()) {
            return controller.getReverseLevel();
        }
        return this.entityData.get(REVERSE);
    }

    public float getSuperLevel() {
        if (this.level().isClientSide && this.isControlledByLocalInstance()){
            return controller.getSuperLevel();
        }
        return this.entityData.get(SUPER);
    }

    public float getLandingLevel() {
        if (this.level().isClientSide && this.isControlledByLocalInstance()) {
            float controllerLevel = controller.getLandingLevel();

            return !clientRestored && ShipHandoff.expects(this.getUUID()) ? Math.max(controllerLevel, 1.0F) : controllerLevel;
        }
        return this.entityData.get(LANDING);
    }

    public boolean isFlightMode(){
        return SpaceSuitMovement.isInSpace(this.level()) || getLandingLevel() > 0.0F;
    }

    public void markLanded() {
        this.entityData.set(LANDING, 1.0F);
    }

    public double getThrustAcceleration() {
        return blueprint.thrustAcceleration();
    }

    public double getMaxSpaceSpeed() {
        return blueprint.maxSpaceSpeed();
    }

    public float getModelScale(){
        return blueprint.modelScale();
    }

    @Override
    public List<OrientedBox> obbBoxes() {
        return SpaceshipCollision.createHitBoxes(this);
    }

    // rotation gained during this tick (current times the inverse of the previous one), the carry code uses it to turn whatever stands on the hull
    @Override
    public Quaternionf obbSpin() {
        return new Quaternionf(getRotations()).mul(getRotationsO().conjugate(new Quaternionf())).normalize();
    }

    public List<HullBox> getHullBoxes() {
        List<HullBox> blueprintHull = blueprint.hullFor(getLandingLevel());
        if (!blueprintHull.isEmpty()) return blueprintHull;

        // no hull in the blueprint, one box from the bb height
        return List.of(new HullBox(
                new Vector3f(0.0F, this.getBbHeight() * 0.5F, 0.0F),
                new Vector3f(0.8F, 0.6F, 1.4F)
        ));
    }

    protected Vector3f getExitOffset() {
        Vector3f blueprintExit = blueprint.exitOffset();
        if (blueprintExit != null) return blueprintExit;

        return new Vector3f(0.0F, this.getBbHeight() + 0.4F, 0.0F);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < RENDER_DISTANCE*RENDER_DISTANCE;
    }

    // stretched by twice the distance moved this tick, so a fast ship is not cullled at the edge of the screen
    @Override
    public AABB getBoundingBoxForCulling() {
        double deltaX = this.getX() - this.xo;
        double deltaY = this.getY() - this.yo;
        double deltaZ = this.getZ() - this.zo;
        double travel = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);

        return this.getBoundingBox().inflate(RENDER_REACH+travel * 2.0D);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger){
        Vector3f exit = getExitOffset().rotate(getRotations());
        return this.position().add(exit.x, exit.y, exit.z);
    }

    @Override
    protected void positionRider(Entity entity, MoveFunction callback){
        if(!this.hasPassenger(entity)) {
            return;
        }

        Vector3f seat = getPassengerPosition(entity);
        callback.accept(entity, this.getX() + seat.x, this.getY() + seat.y, this.getZ() + seat.z);

        // body rot locked to 0 while flying, otherwise the player model turns weird
        if(entity instanceof LivingEntity living && isFlightMode()) {
            living.yBodyRot=0.0F;
            living.yBodyRotO = 0.0F;
        }
    }

    protected int getMaxPassengers() {
        return blueprint.maxPassengers();
    }
    private boolean usesLocalRotation() {
        return localRotations != null
                && this.level().isClientSide
                && this.isControlledByLocalInstance();
    }

    private static boolean isNearIdentity(Quaternionf quat) {
        return Math.abs(quat.x) < IDENTITY_THRESHOLD
                && Math.abs(quat.y) < IDENTITY_THRESHOLD
                && Math.abs(quat.z) < IDENTITY_THRESHOLD
                && Math.abs(quat.w - 1.0f) < IDENTITY_THRESHOLD;
    }

    private boolean isFlightModeSynced() {
        return SpaceSuitMovement.isInSpace(this.level())
                || this.entityData.get(LANDING) > 0.0F
                || (this.level().isClientSide && ShipHandoff.expects(this.getUUID()));
    }

    private void centreLook(Entity passenger){
        if (!isFlightModeSynced()) {
            return;
        }

        passenger.setYRot(0.0F);
        passenger.setXRot(0.0F);
        passenger.yRotO = 0.0F;
        passenger.xRotO = 0.0F;

        if (passenger instanceof LivingEntity living) {
            living.yHeadRot = 0.0F;
            living.yHeadRotO = 0.0F;
            living.yBodyRot = 0.0F;
            living.yBodyRotO = 0.0F;
        }
    }
    private void syncRider(Entity passenger) {
        passenger.getCapability(PlayerRotationsProvider.CAPABILITY).ifPresent(rotations -> {
            rotations.setRotations(getRotations().rotateY((float) Math.PI, new Quaternionf()));
            rotations.setRotationsO(getRotationsO().rotateY((float) Math.PI, new Quaternionf()));
        });
    }

    // kept separate from restoreFlight
    private boolean resumesFlight() {
        return this.level().isClientSide
                && isFlightModeSynced()
                && (ShipHandoff.expects(this.getUUID()) || ShipFlightMemory.recall(this.getUUID(), this.level().getGameTime()) != null);
    }

    private void restoreFlight() {
        if (!isFlightModeSynced()) {
            return;
        }

        if (this.level().isClientSide) {
            restoreClientFlight();
            return;
        }

        Vector3f saved = this.entityData.get(FLIGHT_VELOCITY);
        Vec3 velocity = new Vec3(saved.x, saved.y, saved.z);

        if(velocity.lengthSqr() > this.getDeltaMovement().lengthSqr()) {
            this.setDeltaMovement(velocity);
        }

        controller.restore(this.entityData.get(THROTTLE), this.entityData.get(REVERSE), this.entityData.get(SUPER), this.entityData.get(LANDING));
    }

    private void restoreClientFlight() {
        if (!this.isControlledByLocalInstance()) {
            return;
        }


        clientRestored = true;

        Quaternionf align = ShipHandoff.take(this.getUUID());
        double handoffGapTicks = align != null ? ShipHandoff.gapTicks() : 0.0D;
        float landing = align != null ? 1.0F : this.entityData.get(LANDING);
        // after a handoff there is no fresh snapshot so we take the latest one no matter how old
        ShipFlightMemory.Snapshot rememberedFlight = align != null
                ? ShipFlightMemory.latest(this.getUUID())
                : ShipFlightMemory.recall(this.getUUID(), this.level().getGameTime());

        Vec2 look = align != null ? ShipHandoff.takeLook() : null;

        ShipHandoff.disarm();

        if (look != null && this.getControllingPassenger() instanceof Player rider) {
            rider.setYRot(look.x);
            rider.setXRot(look.y);
            rider.yRotO = look.x;
            rider.xRotO = look.y;
        }

        if(rememberedFlight != null) {
            Vec3 velocity = rememberedFlight.velocity();
            Quaternionf rotation = new Quaternionf(rememberedFlight.rotation());

            if (align != null){
                Vector3f turned = new Vector3f((float) velocity.x, (float) velocity.y, (float) velocity.z).rotate(align);

                velocity = new Vec3(turned.x, turned.y, turned.z);
                rotation = new Quaternionf(align).mul(rotation).normalize();
            }

            this.setDeltaMovement(velocity);
            this.localRotations = new Quaternionf(rotation);
            this.localRotationsO = new Quaternionf(rotation);
            controller.restore(rememberedFlight.throttle(), rememberedFlight.reverse(), rememberedFlight.superLevel(), landing);

            if (align != null) {
                controller.carry(velocity.length());
                advance(velocity, handoffGapTicks);
            }

            if (align != null && SpaceSuitMovement.isInSpace(this.level())) controller.lockLanding();

            return;
        }

        if (align == null){
            this.setDeltaMovement(Vec3.ZERO);
            controller.restore(0.0F, 0.0F, 0.0F, landing);
            return;
        }

        Vector3f saved = this.entityData.get(FLIGHT_VELOCITY);

        this.setDeltaMovement(saved.x, saved.y, saved.z);
        controller.restore(this.entityData.get(THROTTLE), this.entityData.get(REVERSE), this.entityData.get(SUPER), landing);
        controller.carry(this.getDeltaMovement().length());
        advance(this.getDeltaMovement(), handoffGapTicks);

        if (SpaceSuitMovement.isInSpace(this.level())){
            controller.lockLanding();
        }
    }

    private void advance(Vec3 velocity, double ticks){
        if(ticks <= 0.0D) return;

        Vec3 shift = velocity.scale(ticks);

        this.absMoveTo(this.getX() + shift.x, this.getY() + shift.y, this.getZ() + shift.z, this.getYRot(), this.getXRot());
        getPassengers().forEach(passenger -> positionRider(passenger, Entity::setPos));
    }
    private void releaseFlight() {
        if (this.level().isClientSide || handingOff){
            return;
        }
        this.entityData.set(FLIGHT_VELOCITY, new Vector3f());
        this.entityData.set(THROTTLE, 0.0F);
        this.entityData.set(REVERSE, 0.0F);
        this.entityData.set(SUPER, 0.0F);
    }

    private void rememberFlight() {
        if(!this.level().isClientSide || !this.isControlledByLocalInstance()) {
            return;
        }

        ShipFlightMemory.remember(
                this.getUUID(),
                this.getDeltaMovement(),
                this.getRotations(),
                (float) controller.getThrottleLevel(),
                controller.getReverseLevel(),
                controller.getSuperLevel(),
                this.level().getGameTime()
        );
    }

    // only the pilots side pushes the ship out of blocks
    private void resolveOverlap() {
        if (!this.isControlledByLocalInstance() || !isFlightMode()){
            return;
        }
        Vec3 push = SpaceshipCollision.depenetrate(this);
        if (push.lengthSqr() > 0.0D) {
            this.setPos(this.getX() + push.x, this.getY() + push.y, this.getZ() + push.z);
        }
    }

    private void applyGravity() {
        Vec3 velocity = this.getDeltaMovement();


        if(SpaceSuitMovement.isInSpace(this.level())) {
            // parked ship slowly loses speed in space instead of drifting forever
            this.setDeltaMovement(velocity.scale(SPACE_IDLE_DRAG));
            return;
        }

        if (!CosmosGravity.isCosmosDimension(this)) {
            this.setDeltaMovement(velocity.x * PLANET_IDLE_DRAG, velocity.y - 0.04, velocity.z * PLANET_IDLE_DRAG);
            return;
        }

        // 0.04 is what item entities use
        double gravity = 0.04 * CosmosGravity.getMultiplier(this);
        this.setDeltaMovement(velocity.x * PLANET_IDLE_DRAG, velocity.y - gravity, velocity.z * PLANET_IDLE_DRAG);
    }
    private void tickLerp() {
        if(this.isControlledByLocalInstance()){
            this.lerpSteps = 0;
            this.syncPacketPositionCodec(this.getX(), this.getY(), this.getZ());
        }

        if (this.lerpSteps > 0){
            double xValue = this.getX() + (this.interpolatedPositionX-this.getX()) / (double) this.lerpSteps;
            double yValue = this.getY() + (this.interpolatedPositionY - this.getY()) / (double) this.lerpSteps;
            double zValue = this.getZ() + (this.interpolatedPositionZ - this.getZ()) / (double) this.lerpSteps;
            double yawDelta = Mth.wrapDegrees(this.lerpYRot - (double) this.getYRot());

            this.setYRot(this.getYRot() + (float) yawDelta / (float) this.lerpSteps);
            this.setXRot(this.getXRot() + (float) (this.lerpXRot - (double) this.getXRot()) / (float) this.lerpSteps);
            --this.lerpSteps;
            this.setPos(xValue, yValue, zValue);
            this.setRot(this.getYRot(), this.getXRot());
        }
    }

    // same inflated box vanilla uses when it pushes entities apart
    private void pushNearbyEntities() {
        List<Entity> nearbyPushableEntities = this.level().getEntities(
                this,
                this.getBoundingBox().inflate(0.2D, -0.01D, 0.2D),
                EntitySelector.pushableBy(this)
        );

        if(nearbyPushableEntities.isEmpty()) {
            return;
        }

        for (Entity entity : nearbyPushableEntities) {
            if (!entity.hasPassenger(this)){
                this.push(entity);
            }
        }
    }
}
