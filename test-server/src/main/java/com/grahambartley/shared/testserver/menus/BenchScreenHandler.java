package com.grahambartley.shared.testserver.menus;

import com.grahambartley.shared.menus.api.RecipeStation;
import com.grahambartley.shared.menus.api.ResultSlot;
import com.grahambartley.shared.menus.api.StationGrid;
import com.grahambartley.shared.menus.api.StationRecipe;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public final class BenchScreenHandler extends ScreenHandler implements RecipeStation {

  public static final int RESULT = 0;
  public static final StationGrid GRID = new StationGrid(1, 3, 3);

  private static final int INVENTORY_START = 10;
  private static final int HOTBAR_START = 37;
  private static final int SLOTS_END = 46;
  private static final int SLOT = 18;

  private final ScreenHandlerContext context;
  private final World world;
  private final SimpleInventory grid = new SimpleInventory(GRID.size());
  private final CraftingResultInventory result = new CraftingResultInventory();
  private Optional<StationRecipe> bundle = Optional.of(BenchRecipes.ARROW_BUNDLE);
  private Object recipesReadFrom;
  private List<StationRecipe> recipes = List.of();

  public BenchScreenHandler(final int syncId, final PlayerInventory inventory) {
    this(syncId, inventory, ScreenHandlerContext.EMPTY);
  }

  public BenchScreenHandler(
      final int syncId, final PlayerInventory inventory, final ScreenHandlerContext context) {
    super(MenusFixtures.BENCH_SCREEN, syncId);
    this.context = context;
    this.world = inventory.player.getWorld();
    addSlot(new ResultSlot(result, 0, 124, 35, inventory.player, this::takeResult));
    addSlots(grid, 0, 3, GRID.size(), 30, 17);
    addSlots(inventory, 9, 9, 27, 8, 84);
    addSlots(inventory, 0, 9, 9, 8, 142);
    grid.addListener(this::onContentChanged);
  }

  private void addSlots(
      final Inventory from,
      final int first,
      final int columns,
      final int count,
      final int left,
      final int top) {
    for (int index = 0; index < count; index++) {
      addSlot(
          new Slot(
              from, first + index, left + index % columns * SLOT, top + index / columns * SLOT));
    }
  }

  @Override
  public Identifier stationId() {
    return MenusFixtures.BENCH_ID;
  }

  @Override
  public StationGrid stationGrid() {
    return GRID;
  }

  @Override
  public List<StationRecipe> stationRecipes() {
    final Object loaded = world.getRecipeManager().values();
    if (recipesReadFrom != loaded) {
      recipesReadFrom = loaded;
      recipes = BenchRecipes.all(world);
    }
    return recipes;
  }

  @Override
  public void recipeFilled(final ServerPlayerEntity player, final StationRecipe recipe) {
    bundle = Optional.of(recipe).filter(BenchRecipes::isBundle);
    showResult();
  }

  private CraftingRecipeInput input() {
    return CraftingRecipeInput.create(GRID.width(), GRID.height(), grid.getHeldStacks());
  }

  private Optional<RecipeEntry<CraftingRecipe>> crafting() {
    return world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, input(), world);
  }

  @Override
  public void onContentChanged(final Inventory changed) {
    if (!world.isClient()) {
      if (BenchRecipes.bundleCost(grid.getHeldStacks()).isEmpty()) {
        bundle = Optional.of(BenchRecipes.ARROW_BUNDLE);
      }
      showResult();
    }
    super.onContentChanged(changed);
  }

  private Optional<StationRecipe> bundleToMake() {
    return bundle.filter(picked -> BenchRecipes.bundleCost(grid.getHeldStacks()).isPresent());
  }

  private void showResult() {
    result.setStack(
        0,
        bundleToMake()
            .map(StationRecipe::result)
            .or(
                () ->
                    crafting()
                        .map(entry -> entry.value().craft(input(), world.getRegistryManager())))
            .orElse(ItemStack.EMPTY));
  }

  private void takeResult(final PlayerEntity taker, final ItemStack made) {
    final List<Integer> cost =
        bundleToMake()
            .flatMap(picked -> BenchRecipes.bundleCost(grid.getHeldStacks()))
            .orElseGet(() -> Stream.generate(() -> 1).limit(GRID.size()).toList());
    for (int cell = 0; cell < cost.size(); cell++) {
      final ItemStack stack = grid.getHeldStacks().get(cell);
      final ItemStack left = stack.getRecipeRemainder();
      stack.decrement(cost.get(cell));
      if (stack.isEmpty()) {
        grid.getHeldStacks().set(cell, left);
      } else if (!left.isEmpty()) {
        taker.getInventory().offerOrDrop(left);
      }
    }
    grid.markDirty();
  }

  @Override
  public ItemStack quickMove(final PlayerEntity mover, final int index) {
    final Slot slot = slots.get(index);
    final ItemStack moving = slot.getStack();
    if (index == RESULT) {
      moving.getItem().onCraftByPlayer(moving, mover.getWorld(), mover);
    }
    final ItemStack before = moving.copy();
    if (moving.isEmpty() || !moveAcross(moving, index)) {
      return ItemStack.EMPTY;
    }
    slot.onQuickTransfer(moving, before);
    slot.markDirty();
    slot.onTakeItem(mover, moving);
    if (index == RESULT) {
      mover.dropItem(moving, false);
    }
    return before;
  }

  private boolean moveAcross(final ItemStack moving, final int index) {
    if (index < INVENTORY_START) {
      return insertItem(moving, INVENTORY_START, SLOTS_END, index == RESULT);
    }
    return index < HOTBAR_START
        ? insertItem(moving, HOTBAR_START, SLOTS_END, false)
        : insertItem(moving, INVENTORY_START, HOTBAR_START, false);
  }

  @Override
  public boolean canUse(final PlayerEntity user) {
    return canUse(context, user, MenusFixtures.BENCH);
  }

  @Override
  public void onClosed(final PlayerEntity closer) {
    super.onClosed(closer);
    context.run((at, pos) -> dropInventory(closer, grid));
  }
}
