# Menus

The `menus` module (mod id `gb_menus`) holds parts that container screens share. The recipe panel sends a packet of its own, and the other parts send none. The mod's own screen handler still decides what the choices are, what picking one does and what a result costs.

Mods import only from `com.grahambartley.shared.menus.api`, and in client code from `com.grahambartley.shared.menus.client.api`. Every other package is internal and can change in any release.

## A List To Pick From

`ChoiceList` is the scrolling list a stonecutter shows: a grid of items, one of them picked, with a scroller beside it. A mod makes one in its screen:

```java
private static final ChoiceListLayout CHOICES = new ChoiceListLayout(123, 16, 2, 3, 156, 16);

private final ChoiceList choices =
	new ChoiceList(
		CHOICES, ChoiceListSprites.STONECUTTER, handler::choices, handler::picked, this::choose);
```

| Argument | What it is |
| --- | --- |
| `ChoiceListLayout` | Where the list starts, how many columns and rows it shows, and where the scroller starts, all measured from the top left of the screen's panel. A cell is 16 by 18 pixels and the scroller is 12 by 15, as in vanilla. The scroller moves along a track as tall as the list |
| `ChoiceListSprites` | The GUI sprites for an idle, hovered and picked cell and for the scroller when it can move and when it cannot. `STONECUTTER` uses vanilla's, so a resource pack that changes the stonecutter changes the list too |
| Choices | The items to show now. They are read for every frame and click, so return a list the handler has already worked out |
| Picked | The index of the picked choice, or -1 for none |
| Choose | Runs when a choice is clicked, and returns whether the click counted. Send the click to the server and play a sound here |

The screen passes these on:

| In the screen | Call |
| --- | --- |
| `init`, after `super.init()` | `placeOn(x, y)` |
| `drawBackground`, after the background | `draw` |
| `drawMouseoverTooltip`, when the cursor holds no item | `drawTooltip` |
| `mouseClicked`, `mouseDragged` and `mouseScrolled` | `click`, `drag` and `wheel`. Each returns true when the list used the input. Otherwise, call `super`. As in vanilla, the wheel scrolls the list from anywhere on the screen |
| `mouseReleased` | `release`, then `super` |

The background texture draws the box behind the list and the track behind the scroller.

A press on the scroller holds it where it is until the mouse moves. A press elsewhere on the track brings the scroller there.

The list goes back to the top when the items in it change. It stays where it is when only the picked choice or the number of each item changes.

## A Slot For What A Station Makes

`ResultSlot` holds what a crafting station has made. Nothing can be put into it. The screen handler adds one:

```java
addSlot(new ResultSlot(result, 0, 124, 35, player, this::takeResult));
```

The arguments are the inventory the result sits in, the slot's index in it, where the slot is drawn, the player using the station, and what to run after each take.

It counts what really leaves the slot, by hand, by shift-click or by a number key. On each take it tells the item that the player crafted that many, which adds to their statistics. It then calls the mod with the player and the stack, so the mod can use up the ingredients and show the next result. After a shift-click that stack is only what did not fit, and is usually empty, so work out the cost from the recipe and not from the stack.

For a shift-click, the handler's `quickMove` takes these steps:

1. Call the item's `onCraftByPlayer` on the stack in the slot, and only then copy it. The slot only ever sees the copy, so anything the item sets as it is crafted would otherwise be missing from what the player gets.
2. Move the stack into the inventory, then call the slot's `onQuickTransfer` with what is left and the copy.
3. Call the slot's `onTakeItem` with what is left, then drop that at the player's feet.

## A Recipe Panel For A Station

The recipe panel lists every recipe a station can make, shows what the player can make now, and fills the station's grid with one click. It looks and works like vanilla's recipe book, and uses its textures, so a resource pack that changes the recipe book changes the panel too.

It has two parts. The station's screen handler implements `RecipeStation`, which says where the grid is and what the station makes. The station's screen extends `RecipePanelScreen`, which draws the panel. The module does the rest, on the client and the server.

### The Screen Handler

```java
public final class BenchScreenHandler extends ScreenHandler implements RecipeStation {

	private static final List<StationRecipe> RECIPES =
		List.of(
			StationRecipe.shapeless(
				Identifier.of("mymod", "arrow_bundle"),
				new ItemStack(Items.ARROW, 64),
				List.of(
					new StationIngredient(Ingredient.ofItems(Items.FLINT), 16),
					StationIngredient.one(Ingredient.ofItems(Items.STICK)))));

	@Override
	public Identifier stationId() {
		return Identifier.of("mymod", "bench");
	}

	@Override
	public StationGrid stationGrid() {
		return new StationGrid(1, 3, 3);
	}

	@Override
	public List<StationRecipe> stationRecipes() {
		return RECIPES;
	}
}
```

| Call | What it is |
| --- | --- |
| `stationId` | The station's id. The panel is open the first time a player uses a station, and after that it stays as they left it for each id. This is saved on the client in `config/gb_menus/recipe_panels.json` |
| `stationGrid` | The grid the ingredients go in: the index of its first slot in the handler, its width and its height. Its slots come one after another in the handler, row by row |
| `stationRecipes` | Every recipe to list, in the order to list them. Each needs its own id. The client and the server must give the same recipes. Leave out any the player should not see: the server fills in any recipe on this list, and no other. It is asked for on every click, so keep the list rather than building it each time |
| `recipeFilled` | Optional. Called on the server when the panel has filled the grid, with the recipe the player picked. A station with two recipes that take the same ingredients uses it to know which one to make |

A `StationRecipe` is made in one of three ways:

| Call | What it makes |
| --- | --- |
| `shapeless(id, result, ingredients)` | A recipe whose ingredients go in the grid from its first cell |
| `shaped(id, result, width, height, pattern)` | A recipe with a shape. The pattern goes row by row, with `StationIngredient.NONE` for a gap. A shape smaller than the grid goes in the middle |
| `of(entry, registries)` | Either of those, read from one of the game's recipes, such as those in `world.getRecipeManager()`. Empty for a recipe that does not say what it needs, such as dyeing armour or smithing |

A `StationIngredient` is an `Ingredient` and how many of it one set needs. Each ingredient takes one cell and is filled with one kind of item, so an ingredient of 16 is never made up of two kinds. The panel only lays the items out. The handler still works out what the grid makes and uses the items up when the result is taken, as a crafting table does.

### The Screen

```java
final class BenchScreen extends RecipePanelScreen<BenchScreenHandler> {

	private static final List<RecipeTab> TABS =
		List.of(
			new RecipeTab(
				Text.translatable("mymod.bench.ammo"),
				new ItemStack(Items.ARROW),
				recipe -> recipe.result().isIn(ItemTags.ARROWS)));

	BenchScreen(BenchScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title, TABS, 5, 34);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		context.drawTexture(BACKGROUND, x, y, 0, 0, backgroundWidth, backgroundHeight);
	}
}
```

A `RecipeTab` has a name that shows on hover, an item for its icon, and a rule for which recipes are in it. A screen has 1 to 6 tabs. A tab with no recipes in it does not show. The last two arguments are where the button that opens and closes the panel goes, measured from the top left of the station's own panel. The button is 20 by 18 pixels.

The station moves to the right when the panel opens. On a window too narrow for both, the panel covers the station, and closes when the player picks a recipe.

What else a screen needs to know:

- `init` runs again each time the panel opens or closes, with the new `x`. Call `super.init()` first, then place the screen's own parts.
- `panelCoversStation()` is true while the panel covers the station. A screen with parts of its own, such as a `ChoiceList`, must not draw or click them while it is.
- `panelBounds()` is the part of the window the open panel, its tabs and any button beside it take up, and empty while it is closed. Use it to keep other things out of the way, such as a recipe viewer's item list.
- `RecipePanelScreen` draws the tooltips of the slots, so a screen that overrides `render` must not call `drawMouseoverTooltip` as well.
- The list is worked out again when the player's items, the game's recipes, the tab or the search changes. If the station's recipes change for any other reason, such as a level the player has reached, call `refreshRecipes()`.

### What The Player Can Do

- Recipes the player has the items for come first and the rest are greyed out, each in the mod's order. Items in the inventory, the hotbar and the grid all count.
- Pointing at a recipe shows its result and what it needs. What is missing is in red and marked with a cross.
- A click on a recipe the player has the items for puts one set in the grid, and a shift-click puts in as many sets as fit.
- What was in the grid goes back to the inventory first. If it does not fit there, nothing moves.
- A click on a greyed-out recipe shows its ingredients as ghosts in the empty cells of the grid and moves nothing.
- Every part can be reached with the keyboard and is read out by the narrator. The chat key goes to the search box.

As in vanilla's recipe book, items that are damaged, enchanted or renamed are not used. The exception is an ingredient that checks more than the item, such as one made with Fabric's `DefaultCustomIngredients.components`. It can use anything it accepts, and takes plain items first. The player can still put them in the grid by hand.

### On The Server

The client sends only the recipe's id and whether shift was held. The server checks that the player has the station open and can use it, that the station lists the recipe, and that the items are there. If anything is wrong, nothing moves.

`RecipeStation.fill(player, recipe, asManyAsFit)` does the same from the server's code, for a mod's gametests or a button of its own. It returns whether the grid was filled.

## An Item That Holds Other Items

`ItemStore` makes an item hold other items and lets a player fill and empty it with clicks, as with a bundle. The mod decides what fits and how much. The items are kept in vanilla's `minecraft:bundle_contents` component, so they are saved and sent like a bundle's.

```java
private static final ItemStore STORE = new ItemStore((held, incoming) -> MyRules.room(held, incoming));

@Override
public boolean onStackClicked(ItemStack stack, Slot slot, ClickType click, PlayerEntity player) {
	return STORE.clickOnSlot(stack, slot, click, player);
}

@Override
public boolean onClicked(ItemStack stack, ItemStack cursor, Slot slot, ClickType click, PlayerEntity player, StackReference reference) {
	return STORE.clickWithCursor(stack, cursor, slot, click, player, reference);
}

@Override
public Optional<TooltipData> getTooltipData(ItemStack stack) {
	return ItemStore.tooltip(stack);
}

@Override
public void onItemEntityDestroyed(ItemEntity entity) {
	ItemStore.spill(entity);
}
```

| Call | What it does |
| --- | --- |
| `StoreRoom` | The mod's rule. It gets copies of what is held and of the stack coming in, and returns how many of that stack may go in. A number above the stack's count means all of it |
| `room` | How many of a stack would go in now. Items that cannot go in a container, such as shulker boxes, never fit |
| `put` | Moves as many as fit out of the given stack, and returns how many moved. The same items share a stack up to their usual stack size, and that stack becomes the newest |
| `take` | Takes up to a number from the newest stack that matches, or nothing |
| `contents` | Copies of what is held, newest first. Changing them does not change the item |
| `tooltip` | The picture of the contents a bundle shows, or nothing while it is empty |
| `spill` | Drops everything held where a dropped store was destroyed, such as in lava |
| `clickOnSlot`, `clickWithCursor` | The two right-clicks of a bundle, with its sounds. They return false when vanilla should handle the click: any other button, or a cursor click on a slot the player cannot take from or put its item back in |

The mod's item needs a stack size of 1. A stack of two or more stores takes nothing in and gives nothing out.

A right-click in the air does not empty a store. A store can go inside another store, so a rule that only counts items should refuse its own item.

To stop a player taking something out, check for it in `onStackClicked` and `onClicked` and return true before calling the store. The rule and these checks must give the same answer on the client and the server, since a click runs on both.

## Using It

Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says.
