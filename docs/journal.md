# Journal

The `journal` module (mod id `gb_journal`) runs in-game books made with [Patchouli](https://modrinth.com/mod/patchouli). It gives a player their book once and again when they ask, keeps an entry hidden until its advancement is earned, and adds pages a mod draws live and plates for sketched illustrations. The books themselves, their text and their art stay in each mod.

Mods import only from `com.grahambartley.shared.journal.api` and, in client code, `com.grahambartley.shared.journal.client.api`. Every other package is internal and can change in any release.

## Adding It To A Mod

1. Depend on the module and nest it in the mod's jar, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) says, including the version range in `depends`.
2. The module shows books with Patchouli and does not nest it. The mod depends on Patchouli itself, as [Using A Module In A Mod](releasing.md#using-a-module-in-a-mod) shows.
3. [Register the book](#registering-a-book) and add its files.
4. [Give it to players](#giving-a-book).

## Registering A Book

```java
public static final Journal FIELD_NOTES =
	Journals.register(Identifier.of("my_mod", "field_notes"));
```

`register` makes the item, a single book that opens when it is used, under the same id as the Patchouli book. Call it when the mod starts, on both sides. The mod adds the item's name, model, recipe and creative tab, reading the item from `FIELD_NOTES.item()`.

Patchouli reads the book from the mod's own files, as [its docs](https://vazkiimods.github.io/Patchouli/) describe:

| Path in the mod | What it is |
| --- | --- |
| `data/my_mod/patchouli_books/field_notes/book.json` | The cover: name, colours and book texture |
| `assets/my_mod/patchouli_books/field_notes/en_us/categories/` | One file per category |
| `assets/my_mod/patchouli_books/field_notes/en_us/entries/` | One file per entry |

The namespace of the book's id must be the id of the mod that ships it. The module makes the item, so `book.json` must turn Patchouli's own one off. It also needs a `name`, and `use_resource_pack` because the pages are under `assets`. Patchouli skips a book without them:

```json
"name": "item.my_mod.field_notes",
"i18n": true,
"use_resource_pack": true,
"dont_generate_book": true,
"custom_book_item": "my_mod:field_notes"
```

## Giving A Book

`Journals` runs on the server:

| Method | What it does |
| --- | --- |
| `giveOnce(player, journal)` | Gives the book if the player was never given it, and returns whether it did |
| `give(player, journal)` | Gives the book again, for a player who lost theirs and asks for another. This also counts as given |
| `giveOnJoin(player -> ...)` | Asks which book, if any, each player should have when they join, and gives it once |
| `carries(player, journal)` | Whether the book is anywhere in the player's inventory. This one works on the client too |
| `open(player, journal)` | Opens the book for the player with no item |

A new book goes into the first free slot that is not the empty hand in use, so a player who has just clicked something keeps their hand free. With no free slot it drops at their feet. Which books a player was given is saved on the player and kept through death.

To give every player the book the first time they join:

```java
Journals.giveOnJoin(player -> Optional.of(FIELD_NOTES));
```

## Hidden Entries

An entry with no advancement is always open. To hide one until the player earns an advancement, name it and mark the entry `secret`:

```json
{
"name": "my_mod.journal.vault.name",
"category": "my_mod:places",
"icon": "minecraft:iron_door",
"advancement": "my_mod:found_the_vault",
"secret": true,
"pages": []
}
```

Without `secret`, Patchouli shows the entry as locked. A category whose entries can all be hidden needs `secret` too, or it shows as locked while it is empty.

When the server starts, the module checks every registered book and logs a warning for each entry or category that would show as locked, each advancement that does not exist or is not a valid id, a `book.json` that would make a second item or that Patchouli would skip, and each file it cannot read or whose category does not exist. Patchouli leaves out a file that is not valid JSON, but a missing value or a category that does not exist makes it show the whole book empty. `Journals.problems(server, journal)` returns the same list, so a mod's [gametest](gametest.md) can assert that it is empty.

| Method or event | What it does |
| --- | --- |
| `isOpen(player, journal, entry)` | Whether the player can read an entry. An id the book does not have throws |
| `openShare(player, journal)` | How much of the book is open, from 0 to 100 |
| `JournalEvents.PROGRESS` | Tells the mod a player's open share of each book, shortly after they join or earn an advancement. It covers every registered journal, those of other mods too, so check which one it is about |

The share leaves out entries whose advancement is hidden, has no display or is a challenge with more than one step, so a full book never depends on a surprise or on the longest goals.

## Live Pages

A live page is drawn by the mod each frame, for text that changes, such as the jobs a player has taken on. Register its type once when the client starts:

```java
JournalPages.live(Identifier.of("my_mod", "jobs"), JobsPage::new);
```

Any entry can then use it as a page:

```json
{ "type": "my_mod:jobs" }
```

```java
final class JobsPage implements LivePage {

@Override
public void draw(PageView page) {
	int top = page.title(Text.translatable("my_mod.journal.jobs.title"));
	page.write(Text.translatable("my_mod.journal.jobs.none"), top);
}
}
```

Each page in a book gets an object of its own, so a page can remember where it drew its rows. `PageView` holds the draw context, the font, the open book and the mouse, and draws in the book's own font and colours:

| Method | What it does |
| --- | --- |
| `title(text)` | Draws a centred heading in the header colour and returns where the text under it starts |
| `write(text, top)`, `write(text, top, color)` | Wraps text to the page and returns where the next line starts. Rows that do not fit are left out, and it returns `HEIGHT` |

Positions start at the top left of the page, which is `WIDTH` by `HEIGHT`. `GAP` is the space to leave between blocks. A page that takes clicks also overrides `click`, which gets the position on the page and returns whether it used the click. Check the button and return `false` for one the page does not use, because Patchouli turns pages and goes back with the others. The mouse in `PageView` is measured the same way, so compare it with your own positions rather than passing it to Patchouli's `isAreaHovered`, which expects a screen position.

## Plates

A plate is a page with one illustration in a frame:

```json
{
"type": "gb_journal:plate",
"image": "my_mod:textures/gui/journal/vault.png"
}
```

The image is a 256 by 256 texture with the art in the top left 200 by 200, the same as Patchouli's own image page. How plates look is set once per book, when the client starts:

```java
JournalPages.plates(FIELD_NOTES, PlateStyle.ink(0xDCE8FF).onPaper(0x234A86).unframed());
```

| Part | What it does |
| --- | --- |
| `PlateStyle.AS_DRAWN` | The art's own colours, on the bare page, in the book's frame. This is the default |
| `PlateStyle.ink(color)` | Draws the art in this colour. Make the art white, with shading in its transparency. Art with colours of its own is tinted |
| `onPaper(color)` | Fills the plate behind the art |
| `unframed()` | Leaves out the frame from the book's texture |

## Moving An Existing Book Onto The Module

A mod that already saved which books it gave hands that over, so nobody is given a second one:

```java
JournalMigration.adoptGiven(
	Identifier.of("my_mod", "journals_given"), Map.of("notes", FIELD_NOTES));
```

The first argument is the id of the mod's old attachment, a list of names saved on the player. The map says which book each name was. The old list is read the first time the module looks at a player, joined to what the module holds, and then removed. The mod must stop registering that attachment itself. Keep the old book id, so items players already own still open it.

The test server's two sample books are a worked example, in `test-server/src/main/resources/assets/gb_test_server/patchouli_books/` and `JournalFixtures`.
