# Menus

The `menus` module (mod id `gb_menus`) holds parts that container screens share. It sends no packets. The mod's own screen handler still decides what the choices are, what picking one does and what a result costs.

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
