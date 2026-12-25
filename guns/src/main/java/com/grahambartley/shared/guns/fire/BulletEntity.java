package com.grahambartley.shared.guns.fire;

import com.grahambartley.shared.guns.Guns;
import com.grahambartley.shared.guns.api.GunEvents;
import com.grahambartley.shared.guns.data.FeelSounds;
import com.grahambartley.shared.guns.network.GunNetworking;
import com.grahambartley.shared.guns.rule.Falloff;
import com.grahambartley.shared.guns.rule.HitMark;
import com.grahambartley.shared.guns.rule.HitZone;
import com.grahambartley.shared.guns.rule.Muzzle;
import com.grahambartley.shared.guns.rule.VolleyHits;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ProjectileDeflection;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import org.jetbrains.annotations.Nullable;

public class BulletEntity extends PersistentProjectileEntity implements FlyingItemEntity {

  static final String ORIGIN_KEY = "Origin";
  static final String FLIGHT_KEY = "Flight";
  static final Impacts.Chips CHIPS = new Impacts.Chips(6, 0.05, 0.1);

  static final Identifier ARMOUR_SHARE = Guns.id("armour_share");

  private static final TrackedData<ItemStack> SHOWN =
      DataTracker.registerData(BulletEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);
  private static final TrackedData<Integer> PENETRATION =
      DataTracker.registerData(BulletEntity.class, TrackedDataHandlerRegistry.INTEGER);

  private Vec3d origin = Vec3d.ZERO;
  private Flight flight = Flight.NONE;
  private double blow = -1.0;
  private int pellets = 1;
  private boolean knocked;
  private boolean onHead;
  private boolean tookLastHealth;
  @Nullable private HitMark mark;
  private final NearMisses misses = new NearMisses();
  @Nullable private GunEvents.Hit landing;
  @Nullable private MuzzlePoints muzzle;
  @Nullable private Vec3d struck;
  @Nullable private BlockHitResult block;
  @Nullable private BlockHitResult landed;
  private final Set<BlockPos> passed = new HashSet<>();
  private final List<Penetrating.Pass> passes = new ArrayList<>();
  private final List<Penetrating.Pass> unchipped = new ArrayList<>();
  private double stoppedAt = Double.POSITIVE_INFINITY;

  public BulletEntity(final EntityType<? extends BulletEntity> type, final World world) {
    super(type, world);
  }

  public BulletEntity(
      final World world,
      final LivingEntity shooter,
      final ItemStack round,
      final ItemStack gun,
      final Flight flight) {
    super(GunEntities.BULLET, shooter, world, round.copyWithCount(1), gun);
    this.flight = flight;
    origin = getPos();
    pickupType = PickupPermission.DISALLOWED;
    dataTracker.set(SHOWN, round.copyWithCount(1));
    dataTracker.set(PENETRATION, flight.penetration());
  }

  @Override
  protected void initDataTracker(final DataTracker.Builder builder) {
    super.initDataTracker(builder);
    builder.add(SHOWN, ItemStack.EMPTY);
    builder.add(PENETRATION, 0);
  }

  @Override
  public ItemStack getStack() {
    final ItemStack shown = dataTracker.get(SHOWN);
    return shown.isEmpty() ? getDefaultItemStack() : shown;
  }

  @Override
  protected ItemStack getDefaultItemStack() {
    return new ItemStack(Items.IRON_NUGGET);
  }

  @Override
  protected double getGravity() {
    return flight.gravity();
  }

  @Override
  protected void onSwimmingStart() {
    emitGameEvent(GameEvent.SPLASH);
  }

  @Override
  protected SoundEvent getHitSound() {
    return SoundEvents.ENTITY_ARROW_HIT;
  }

  public Flight flight() {
    return flight;
  }

  public Vec3d origin() {
    return origin;
  }

  public static boolean piercesShields(final DamageSource source) {
    return source.getSource() instanceof BulletEntity bullet && bullet.flight().piercesShields();
  }

  public static boolean nonLethal(final DamageSource source) {
    return source.getSource() instanceof BulletEntity bullet
        && bullet.flight().effects().nonLethal();
  }

  public void leaves(final MuzzlePoints from) {
    muzzle = from;
  }

  public Optional<GunEvents.Hit> landing() {
    return Optional.ofNullable(landing);
  }

  Optional<HitMark> mark() {
    return Optional.ofNullable(mark);
  }

  public int pellets() {
    return pellets;
  }

  public boolean volley() {
    return blow >= 0.0;
  }

  public void from(final Vec3d at, final Vec3d velocity) {
    setPosition(at);
    origin = at;
    setVelocity(velocity);
  }

  @Override
  public void tick() {
    final Vec3d before = getPos();
    struck = null;
    block = null;
    super.tick();
    stopInside();
    landOnBlock();
    if (getWorld() instanceof ServerWorld world) {
      trace(world, before);
      feel(world, before);
    }
    if (!getWorld().isClient() && outOfRange()) {
      discard();
    }
  }

  private boolean outOfRange() {
    return flight.spent(getPos().distanceTo(origin));
  }

  private void stopInside() {
    if (!getWorld().isClient() && !isRemoved() && inGround && block == null && !outOfRange()) {
      final Vec3d back = getVelocity().negate();
      block =
          new BlockHitResult(
              getPos(), Direction.getFacing(back.x, back.y, back.z), getBlockPos(), true);
    }
  }

  private void landOnBlock() {
    if (!getWorld().isClient()
        && !isRemoved()
        && block != null
        && block.getType() == HitResult.Type.BLOCK) {
      setPosition(block.getPos());
      onCollision(block);
    }
  }

  private Vec3d reached(final Vec3d before) {
    return flight.reach(origin, before, isRemoved() && struck != null ? struck : getPos());
  }

  private void feel(final ServerWorld world, final Vec3d before) {
    final FeelSounds sounds = ResolvedGun.feel(world, weaponOrEmpty());
    final Impacts impacts = new Impacts(world, sounds, CHIPS);
    for (final Penetrating.Pass pass : Penetrating.before(unchipped, origin, stoppedAt)) {
      impacts.block(pass.pos(), pass.at(), before);
    }
    unchipped.clear();
    stoppedAt = Double.POSITIVE_INFINITY;
    final BlockHitResult stopped = landed;
    landed = null;
    if (stopped != null) {
      impacts.block(stopped.getBlockPos(), stopped.getPos(), before);
    }
    impacts.water(before, reached(before));
    misses.leaveOut(getOwner());
    misses.passed(
        world, sounds.nearMiss(), before, List.of(reached(before)), !isRemoved() && !outOfRange());
    if (stopped != null && getOwner() instanceof LivingEntity shooter) {
      GunEvents.BLOCK_HIT
          .invoker()
          .stopped(
              new GunEvents.BlockHit(shooter, stopped, origin, weaponOrEmpty(), getItemStack()));
    }
  }

  private void trace(final ServerWorld world, final Vec3d before) {
    if (flight.effects().tracer().isEmpty()) {
      return;
    }
    final Vec3d end = reached(before);
    if (end.equals(before)) {
      return;
    }
    final MuzzlePoints from = muzzle;
    muzzle = null;
    GunNetworking.tracer(
        world,
        viewer -> from == null ? before : Muzzle.towards(before, from.seenBy(viewer), end),
        List.of(end),
        flight.effects().tracer().get());
    if (getOwner() instanceof LivingEntity shooter) {
      GunEvents.TRACER
          .invoker()
          .flew(new GunEvents.Tracer(shooter, weaponOrEmpty(), getItemStack(), before, end));
    }
  }

  void tookLastHealth() {
    tookLastHealth = true;
  }

  void strike(final VolleyHits.Struck<Entity> hit, final boolean knocks) {
    blow = hit.damage();
    pellets = hit.pellets();
    knocked = knocks;
    onHead = hit.head();
    onEntityHit(new EntityHitResult(hit.target(), hit.first()));
  }

  @Override
  protected void onEntityHit(final EntityHitResult hit) {
    final Entity target = hit.getEntity();
    final Vec3d at = volley() ? hit.getPos() : impact(target);
    struck = at;
    final double travelled = at.distanceTo(origin);
    if (blow < 0.0 && flight.spent(travelled)) {
      stoppedAt = travelled;
      discard();
      return;
    }
    double damage =
        volley() ? blow : flight.throughBlocks(flight.blow(travelled), passedBefore(travelled));
    if (target instanceof LivingEntity living) {
      if (!volley()) {
        onHead = HitZone.head(living.getBoundingBox(), getPos(), getPos().add(getVelocity()));
        damage = flight.onPart(damage, onHead);
      }
      damage = flight.onArmour(damage, living.getArmor() > 0);
    }
    try {
      land(hit, at, damage);
    } finally {
      landing = null;
    }
    if (!isRemoved() && !getWorld().isClient() && getPierceLevel() <= 0) {
      discard();
    }
    if (isRemoved()) {
      stoppedAt = travelled;
    }
  }

  private void land(final EntityHitResult hit, final Vec3d at, final double blown) {
    final Entity target = hit.getEntity();
    double damage = blown;
    if (getOwner() instanceof LivingEntity shooter) {
      landing =
          new GunEvents.Hit(
              shooter,
              target,
              this,
              at,
              weaponOrEmpty(),
              getItemStack(),
              pellets,
              knocked,
              flight.limbChance());
      damage = GunEvents.HIT.invoker().damage(landing, damage);
    }
    if (target instanceof LivingEntity living) {
      living.timeUntilRegen = 0;
    }
    setDamage(Falloff.perSpeed(damage, getVelocity().length()));
    final boolean silent = isSilent();
    final Optional<HitMarks.Before> before = HitMarks.before(getOwner(), target);
    final int stuck = target instanceof LivingEntity living ? living.getStuckArrowCount() : 0;
    final List<EntityAttributeInstance> shared =
        target instanceof LivingEntity living ? sharedArmour(living) : List.of();
    tookLastHealth = false;
    try {
      super.onEntityHit(hit);
    } finally {
      shared.forEach(instance -> instance.removeModifier(ARMOUR_SHARE));
      setSilent(silent);
    }
    if (target instanceof LivingEntity living) {
      living.setStuckArrowCount(stuck);
    }
    misses.leaveOut(target);
    before
        .flatMap(health -> health.after(tookLastHealth, onHead))
        .ifPresent(
            made -> {
              mark = made;
              if (!volley()) {
                HitMarks.show(getOwner(), made, ResolvedGun.feel(getWorld(), weaponOrEmpty()));
              }
            });
  }

  @Override
  protected void onHit(final LivingEntity target) {
    super.onHit(target);
    playSound(getHitSound(), 1.0F, 1.2F / (random.nextFloat() * 0.2F + 0.9F));
    setSilent(true);
  }

  private List<EntityAttributeInstance> sharedArmour(final LivingEntity target) {
    final Optional<Double> change = flight.armourChange();
    if (change.isEmpty()) {
      return List.of();
    }
    final List<EntityAttributeInstance> shared = new ArrayList<>();
    for (final RegistryEntry<EntityAttribute> attribute :
        List.of(EntityAttributes.GENERIC_ARMOR, EntityAttributes.GENERIC_ARMOR_TOUGHNESS)) {
      final EntityAttributeInstance instance = target.getAttributeInstance(attribute);
      if (instance != null && !instance.hasModifier(ARMOUR_SHARE)) {
        instance.addTemporaryModifier(
            new EntityAttributeModifier(
                ARMOUR_SHARE,
                change.get(),
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        shared.add(instance);
      }
    }
    return shared;
  }

  public BlockHitResult castThrough(final RaycastContext context) {
    final Penetrating.Cast cast =
        Penetrating.cast(getWorld(), context, dataTracker.get(PENETRATION), passed);
    for (final Penetrating.Pass pass : cast.passes()) {
      if (beyondRange(pass.at())) {
        break;
      }
      passed.add(pass.pos());
      passes.add(pass);
      unchipped.add(pass);
    }
    block = beyondRange(cast.hit().getPos()) ? Penetrating.missed(context) : cast.hit();
    return block;
  }

  private boolean beyondRange(final Vec3d at) {
    return !getWorld().isClient() && flight.spent(at.distanceTo(origin));
  }

  public boolean passedThrough(final BlockPos pos) {
    return passed.contains(pos);
  }

  int passedBefore(final double travelled) {
    return Penetrating.before(passes, origin, travelled).size();
  }

  private Vec3d impact(final Entity target) {
    return HitZone.impact(target.getBoundingBox(), getPos(), getPos().add(getVelocity()));
  }

  @Override
  protected ProjectileDeflection hitOrDeflect(final HitResult hit) {
    if (hit.getType() == HitResult.Type.ENTITY) {
      onCollision(hit);
      return ProjectileDeflection.NONE;
    }
    return super.hitOrDeflect(hit);
  }

  public static boolean fired(final DamageSource source) {
    return source.getSource() instanceof BulletEntity;
  }

  private ItemStack weaponOrEmpty() {
    final ItemStack weapon = getWeaponStack();
    return weapon == null ? ItemStack.EMPTY : weapon;
  }

  @Override
  protected void onBlockHit(final BlockHitResult hit) {
    final boolean silent = isSilent();
    setSilent(true);
    super.onBlockHit(hit);
    setSilent(silent);
    struck = hit.getPos();
    landed = hit;
    if (!getWorld().isClient()) {
      discard();
    }
  }

  @Override
  public void writeCustomDataToNbt(final NbtCompound nbt) {
    super.writeCustomDataToNbt(nbt);
    final NbtCompound at = new NbtCompound();
    at.putDouble("x", origin.x);
    at.putDouble("y", origin.y);
    at.putDouble("z", origin.z);
    nbt.put(ORIGIN_KEY, at);
    Flight.CODEC
        .encodeStart(NbtOps.INSTANCE, flight)
        .result()
        .ifPresent(tag -> nbt.put(FLIGHT_KEY, tag));
  }

  @Override
  public void readCustomDataFromNbt(final NbtCompound nbt) {
    super.readCustomDataFromNbt(nbt);
    final NbtCompound at = nbt.getCompound(ORIGIN_KEY);
    origin = new Vec3d(at.getDouble("x"), at.getDouble("y"), at.getDouble("z"));
    flight =
        nbt.contains(FLIGHT_KEY)
            ? Flight.CODEC.parse(NbtOps.INSTANCE, nbt.get(FLIGHT_KEY)).result().orElse(Flight.NONE)
            : Flight.NONE;
    dataTracker.set(SHOWN, getItemStack().copyWithCount(1));
    dataTracker.set(PENETRATION, flight.penetration());
  }
}
