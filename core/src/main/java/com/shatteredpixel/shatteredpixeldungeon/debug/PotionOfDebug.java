/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Too Cruel Pixel Dungeon
 * Copyright (C) 2021-2022 TrashboxBobylev, Dreamfools and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.debug;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.Currency;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.ListUtils;
import com.watabou.utils.Reflection;
import com.watabou.utils.function.Consumer;
import com.watabou.utils.function.Lazy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

public class PotionOfDebug extends Potion {

	private ItemsCategory[] categories;

	{
		image = ItemSpriteSheet.POTION_HOLDER;
		unique = true;
	}

	@Override
	public void reset() {
		super.reset();
		image = ItemSpriteSheet.POTION_HOLDER;
	}

	@Override
	public String name() {
		return "Potion of Debug";
	}

	@Override
	public String desc() {
		return "Gulp this down to imagine any item you want, and it will appear in your hands!";
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public boolean isKnown() {
		return true;
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	public void execute( Hero hero, String action ) {
		if ( action.equals( AC_DRINK ) ) {
			GameScene.cancel();
			curUser = hero;
			curItem = this;
			if ( DebugTools.isDebugAvailable() ) {
				drink( hero );
			}
			return;
		}
		super.execute( hero, action );
	}

	@Override
	protected void drink( Hero hero ) {
		if ( !DebugTools.isDebugAvailable() ) {
			return;
		}
		init();
		GameScene.show( new WndBetterOptions( "Pick category", "Pick item category", categoryNames() ) {
			@Override
			protected void onSelect( int index ) {
				ItemsCategory category = categories[index];
				GameScene.show( new WndBetterOptions( "Pick item", "Pick item to get", category.listItems() ) {
					@Override
					protected void onSelect( int index ) {
						Item item = category.items[index].copy();
						if ( item != null ) {
							itemPicked( item );
						}
					}

					@Override
					protected boolean hasIcon( int index ) {
						return true;
					}

					@Override
					protected Image getIcon( int index ) {
						return new ItemSprite( category.items[index].item().image() );
					}
				} );
			}
		} );
	}

	private void itemPicked( Item item ) {
		askAmount( item, ( i2 ) -> askUpgradeLevel( i2, ( i3 ) -> askEnchantOrGlyph( i3, this::giveItem ) ) );
	}

	private void askAmount( Item item, Consumer<Item> next ) {
		if ( !item.stackable ) {
			next.accept( item );
			return;
		}
		GameScene.show( new WndTextInput( "Input amount", null, "1", 9, false, "Done", "Cancel" ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if ( !positive ) return;
				int amount = 1;
				String trimmed = text == null ? "" : text.trim();
				if ( !trimmed.isEmpty() ) {
					try {
						amount = Math.max( 1, Integer.parseInt( trimmed ) );
					} catch ( NumberFormatException e ) {
						GLog.w( "Invalid number, defaulting to 1." );
					}
				}
				item.quantity( amount );
				next.accept( item );
			}
		} );
	}

	private void askUpgradeLevel( Item item, Consumer<Item> next ) {
		if ( !item.isUpgradable() && !(item instanceof Trinket) ) {
			next.accept( item );
			return;
		}
		GameScene.show( new WndTextInput( "Input upgrade level", null, "0", 6, false, "Done", "Cancel" ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if ( !positive ) return;
				int level = 0;
				String trimmed = text == null ? "" : text.trim();
				if ( !trimmed.isEmpty() ) {
					try {
						level = Integer.parseInt( trimmed );
					} catch ( NumberFormatException e ) {
						GLog.w( "Invalid number, defaulting to 0." );
					}
				}
				if ( level > 0 ) {
					item.upgrade( level );
				} else if ( level < 0 ) {
					item.degrade( -level );
				}
				next.accept( item );
			}
		} );
	}

	private void askEnchantOrGlyph( Item item, Consumer<Item> next ) {
		if ( item instanceof Weapon ) {
			askWeaponEnchant( (Weapon) item, next );
		} else if ( item instanceof Armor ) {
			askArmorGlyph( (Armor) item, next );
		} else {
			next.accept( item );
		}
	}

	private void askWeaponEnchant( Weapon weapon, Consumer<Item> next ) {
		GameScene.show( new WndBetterOptions( "Choose enchant", "Pick category", "Normal", "Curses", "Better curses", "None" ) {
			@Override
			protected void onSelect( int index ) {
				Class<?>[] enchants;
				if ( index == 0 ) {
					enchants = allWeaponEnchants();
				} else if ( index == 1 ) {
					enchants = Weapon.Enchantment.curses;
				} else if ( index == 2 ) {
					enchants = Weapon.Enchantment.betterCurses;
				} else {
					next.accept( weapon );
					return;
				}
				GameScene.show( new WndBetterOptions( "Choose enchant", "Pick an enchantment",
						ListUtils.map( enchants, String.class, Class::getSimpleName ) ) {
					@Override
					protected void onSelect( int index ) {
						Weapon.Enchantment ench = (Weapon.Enchantment) Reflection.newInstance( enchants[index] );
						weapon.enchant( ench );
						if ( ench != null && ench.curse() ) {
							weapon.cursed = true;
						}
						next.accept( weapon );
					}
				} );
			}
		} );
	}

	private void askArmorGlyph( Armor armor, Consumer<Item> next ) {
		GameScene.show( new WndBetterOptions( "Choose glyph", "Pick category", "Normal", "Curses", "None" ) {
			@Override
			protected void onSelect( int index ) {
				Class<?>[] glyphs;
				if ( index == 0 ) {
					glyphs = allArmorGlyphs();
				} else if ( index == 1 ) {
					glyphs = Armor.Glyph.curses;
				} else {
					next.accept( armor );
					return;
				}
				GameScene.show( new WndBetterOptions( "Choose glyph", "Pick a glyph",
						ListUtils.map( glyphs, String.class, Class::getSimpleName ) ) {
					@Override
					protected void onSelect( int index ) {
						Armor.Glyph glyph = (Armor.Glyph) Reflection.newInstance( glyphs[index] );
						armor.inscribe( glyph );
						if ( glyph != null && glyph.curse() ) {
							armor.cursed = true;
						}
						next.accept( armor );
					}
				} );
			}
		} );
	}

	private static Class<?>[] allWeaponEnchants() {
		ArrayList<Class<?>> all = new ArrayList<>();
		all.addAll( Arrays.asList( Weapon.Enchantment.common ) );
		all.addAll( Arrays.asList( Weapon.Enchantment.uncommon ) );
		all.addAll( Arrays.asList( Weapon.Enchantment.rare ) );
		return all.toArray( new Class<?>[0] );
	}

	private static Class<?>[] allArmorGlyphs() {
		ArrayList<Class<?>> all = new ArrayList<>();
		all.addAll( Arrays.asList( Armor.Glyph.common ) );
		all.addAll( Arrays.asList( Armor.Glyph.uncommon ) );
		all.addAll( Arrays.asList( Armor.Glyph.rare ) );
		return all.toArray( new Class<?>[0] );
	}

	private void giveItem( Item item ) {
		item.identify();
		Hero hero = curUser != null ? curUser : Dungeon.hero;
		if ( hero == null ) return;
		if ( !item.doPickUp( hero ) ) {
			if ( Dungeon.level != null ) {
				Dungeon.level.drop( item, hero.pos ).sprite.drop();
				GLog.w( "Backpack full, dropped %s at your feet.", item.name() );
			}
		}
	}

	public ItemsCategory[] categories() {
		init();
		return categories;
	}

	private String[] categoryNames() {
		return ListUtils.map( categories, String.class, ( c ) -> c.name );
	}

	//region data handling

	private void init() {
		if ( categories != null ) return;
		ArrayList<ItemsCategory> cats = new ArrayList<>();
		for (Generator.Category generatorCategory : Generator.Category.values()) {
			if ( generatorCategory.classes == null || generatorCategory.classes.length == 0 ) continue;
			ItemsCategory category = new ItemsCategory( generatorCategory );
			if ( category.items.length == 0 ) continue;
			cats.add( category );
			if ( generatorCategory == Generator.Category.POTION ) {
				cats.add( ItemsCategory.exoticPotions( category ) );
			} else if ( generatorCategory == Generator.Category.SCROLL ) {
				cats.add( ItemsCategory.exoticScrolls( category ) );
			}
		}

		categories = cats.toArray( new ItemsCategory[0] );
	}

	public static class ItemsCategory {
		public final ItemClass[] items;
		public final String name;

		@SuppressWarnings("unchecked")
		public ItemsCategory( Generator.Category category ) {
			ArrayList<ItemClass> list = new ArrayList<>();
			if ( category == Generator.Category.GOLD ) {
				// TCPD (T2.3): all currencies (gold, blackjack tokens, energy)
				for (Currency currency : Currency.values()) {
					list.add( new ItemClass( currency.item() ) );
				}
				name = "currency";
			} else {
				for (Class<?> cls : category.classes) {
					if ( cls != null && Item.class.isAssignableFrom( cls ) ) {
						list.add( new ItemClass( (Class<? extends Item>) cls ) );
					}
				}
				name = category.name().toLowerCase( Locale.ROOT );
			}
			items = list.toArray( new ItemClass[0] );
		}

		public ItemsCategory( ItemClass[] items, String name ) {
			this.items = Arrays.copyOf( items, items.length );
			this.name = name;
		}

		public static ItemsCategory exoticPotions( ItemsCategory potions ) {
			ArrayList<ItemClass> items = new ArrayList<>();
			for (ItemClass item : potions.items) {
				if ( item.item() instanceof Potion ) {
					Class<? extends ExoticPotion> exotic = ExoticPotion.regToExo.get( item.item().getClass() );
					if ( exotic != null ) {
						items.add( new ItemClass( exotic ) );
					}
				}
			}
			return new ItemsCategory( items.toArray( new ItemClass[0] ), "exotic potions" );
		}

		public static ItemsCategory exoticScrolls( ItemsCategory scrolls ) {
			ArrayList<ItemClass> items = new ArrayList<>();
			for (ItemClass item : scrolls.items) {
				if ( item.item() instanceof Scroll ) {
					Class<? extends ExoticScroll> exotic = ExoticScroll.regToExo.get( item.item().getClass() );
					if ( exotic != null ) {
						items.add( new ItemClass( exotic ) );
					}
				}
			}
			return new ItemsCategory( items.toArray( new ItemClass[0] ), "exotic scrolls" );
		}

		public String[] listItems() {
			return ListUtils.map( items, String.class, ( c ) -> c.item().name() );
		}
	}

	public static class ItemClass {
		private final Lazy<Item> item;

		public ItemClass( Class<? extends Item> item ) {
			this.item = Lazy.of( () -> processItem( Reflection.newInstance( item ) ) );
		}

		public ItemClass( Item item ) {
			this.item = Lazy.of( () -> processItem( item ) );
		}

		private static Item processItem( Item item ) {
			if ( item instanceof Potion ) {
				((Potion) item).anonymize();
			} else if ( item instanceof Scroll ) {
				((Scroll) item).anonymize();
			} else if ( item instanceof Ring ) {
				((Ring) item).anonymize();
			}
			return item;
		}

		public Item item() {
			return item.get();
		}

		public Item copy() {
			return Reflection.newInstance( item.get().getClass() );
		}
	}
	//endregion

	public static class WndBetterOptions extends Window {

		private static final int WIDTH_P = 120;
		private static final int WIDTH_L = 144;

		private static final int MARGIN = 2;
		private static final int BUTTON_HEIGHT = 16;
		private static final int FONT_SIZE = 9;
		private static final int BUTTON_HEIGHT_SM = 11;
		private static final int FONT_SIZE_SM = 6;

		private int usedWidth;

		private ScrollPane pane;

		//GameScene.show() moves a new window to the previous window's offset after it is built;
		// the scroll pane's camera must follow, or its buttons are drawn and clicked in the wrong place
		@Override
		public void offset( int xOffset, int yOffset ) {
			super.offset( xOffset, yOffset );
			if ( pane != null ) pane.setRect( pane.left(), pane.top(), pane.width(), pane.height() );
		}

		private static float maxWidth() {
			return PixelScene.uiCamera.width * 0.9f;
		}

		private float maxHeight() {
			return PixelScene.uiCamera.height * 0.9f;
		}

		public WndBetterOptions( Image icon, String title, String message, String... options ) {
			super();

			int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

			float pos = 0;
			if ( title != null ) {
				IconTitle tfTitle = new IconTitle( icon, title );
				tfTitle.setRect( 0, pos, width, 0 );
				add( tfTitle );

				pos = tfTitle.bottom() + 2 * MARGIN;
			}

			layoutBody( pos, message, options );
		}

		public WndBetterOptions( String title, String message, String... options ) {
			super();

			int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

			float pos = MARGIN;
			if ( title != null ) {
				RenderedTextBlock tfTitle = PixelScene.renderTextBlock( title, FONT_SIZE );
				tfTitle.hardlight( TITLE_COLOR );
				tfTitle.setPos( MARGIN, pos );
				tfTitle.maxWidth( width - MARGIN * 2 );
				add( tfTitle );

				pos = tfTitle.bottom() + 2 * MARGIN;
			}

			layoutBody( pos, message, options );
		}

		private void layoutBody( float pos, String message, String... options ) {
			int initialWidth = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

			RenderedTextBlock tfMessage = PixelScene.renderTextBlock( 6 );
			tfMessage.text( message, initialWidth );
			tfMessage.setPos( 0, pos );
			add( tfMessage );

			pos = tfMessage.bottom() + 2 * MARGIN;

			ArrayList<RedButton> buttons = createButtons( options, BUTTON_HEIGHT, FONT_SIZE );
			float newPos = tryLayout( buttons, pos, initialWidth, BUTTON_HEIGHT );

			if ( newPos > maxHeight() ) {
				killAll( buttons );
				buttons = createButtons( options, BUTTON_HEIGHT_SM, FONT_SIZE_SM );
				newPos = tryLayout( buttons, pos, initialWidth, BUTTON_HEIGHT_SM );
			}

			if ( newPos > maxHeight() ) {
				// Still taller than the screen: wrap the button grid in a scroll pane.
				killAll( buttons );
				int scrollWidth = usedWidth;
				float availHeight = Math.max( 40, maxHeight() - pos );

				Component content = new Component();
				final ArrayList<RedButton> scrollButtons = createButtons( options, BUTTON_HEIGHT_SM, FONT_SIZE_SM, content );
				float contentHeight = layoutButtons( new ArrayList<>( scrollButtons ), scrollWidth, 0, BUTTON_HEIGHT_SM );
				content.setSize( scrollWidth, contentHeight );

				resize( scrollWidth, (int) Math.ceil( pos + availHeight ) );

				pane = new ScrollPane( content ) {
					@Override
					public void onClick( float x, float y ) {
						for (int i = 0; i < scrollButtons.size(); i++) {
							RedButton b = scrollButtons.get( i );
							if ( b.active && b.inside( x, y ) ) {
								hide();
								onSelect( i );
								return;
							}
						}
					}
				};
				add( pane );
				pane.setRect( 0, pos, scrollWidth, availHeight );
			} else {
				resize( usedWidth, (int) Math.ceil( newPos ) );
			}
		}

		private float tryLayout( ArrayList<RedButton> buttons, float pos, int initialWidth, int btnHeight ) {
			int width = initialWidth;
			int maxW = (int) maxWidth();
			float newPos;
			while ( true ) {
				newPos = layoutButtons( new ArrayList<>( buttons ), width, pos, btnHeight );
				usedWidth = width;
				if ( newPos <= maxHeight() || width >= maxW ) {
					break;
				}
				width = Math.min( width + initialWidth / 2, maxW );
			}
			return newPos;
		}

		private static float layoutButtons( ArrayList<RedButton> buttons, float width, float y, float btnHeight ) {
			ArrayList<RedButton> curRow = new ArrayList<>();
			float widthLeftThisRow = width;

			while ( !buttons.isEmpty() ) {
				RedButton btn = buttons.get( 0 );

				widthLeftThisRow -= btn.width();
				if ( curRow.isEmpty() ) {
					curRow.add( btn );
					buttons.remove( btn );
				} else {
					widthLeftThisRow -= 1;
					if ( widthLeftThisRow >= 0 ) {
						curRow.add( btn );
						buttons.remove( btn );
					}
				}

				if ( buttons.isEmpty() || widthLeftThisRow <= 0 ) {
					widthLeftThisRow = width - (curRow.size() - 1);
					for (RedButton b : curRow) {
						widthLeftThisRow -= b.width();
					}

					while ( widthLeftThisRow > 0 ) {
						ArrayList<RedButton> shortest = new ArrayList<>();
						RedButton secondShortest = null;

						for (RedButton b : curRow) {
							if ( shortest.isEmpty() ) {
								shortest.add( b );
							} else if ( b.width() < shortest.get( 0 ).width() ) {
								secondShortest = shortest.get( 0 );
								shortest.clear();
								shortest.add( b );
							} else if ( b.width() == shortest.get( 0 ).width() ) {
								shortest.add( b );
							} else if ( secondShortest == null || secondShortest.width() > b.width() ) {
								secondShortest = b;
							}
						}

						float widthToGrow;
						if ( secondShortest == null ) {
							widthToGrow = widthLeftThisRow / shortest.size();
							widthLeftThisRow = 0;
						} else {
							widthToGrow = secondShortest.width() - shortest.get( 0 ).width();
							if ( widthToGrow * shortest.size() >= widthLeftThisRow ) {
								widthToGrow = widthLeftThisRow / shortest.size();
								widthLeftThisRow = 0;
							} else {
								widthLeftThisRow -= widthToGrow * shortest.size();
							}
						}

						for (RedButton toGrow : shortest) {
							toGrow.setRect( 0, 0, toGrow.width() + widthToGrow, toGrow.height() );
						}
					}

					float x = 0;
					for (RedButton b : curRow) {
						b.setRect( x, y, b.width(), b.height() );
						x += b.width() + 1;
					}

					y += btnHeight + 1;
					widthLeftThisRow = width;
					curRow.clear();
				}
			}

			return y - 1;
		}

		private ArrayList<RedButton> createButtons( String[] options, float btnHeight, int fontSize ) {
			return createButtons( options, btnHeight, fontSize, null );
		}

		//note: inside the RedButton below, 'parent' would be the button's own Gizmo.parent field,
		// so the container is named scrollContent
		private ArrayList<RedButton> createButtons( String[] options, float btnHeight, int fontSize, Component scrollContent ) {
			ArrayList<RedButton> buttons = new ArrayList<>();
			for (int i = 0; i < options.length; i++) {
				final int index = i;
				RedButton btn = new RedButton( options[i], fontSize ) {
					@Override
					protected void onClick() {
						hide();
						onSelect( index );
					}

					@Override
					protected void layout() {
						super.layout();
						//buttons inside the scroll pane are clicked through ScrollPane.onClick
						if ( scrollContent != null ) {
							hotArea.width = hotArea.height = 0;
						}
					}
				};
				if ( hasIcon( i ) ) btn.icon( getIcon( i ) );
				btn.enable( enabled( i ) );
				if ( scrollContent != null ) {
					scrollContent.add( btn );
				} else {
					add( btn );
				}
				btn.setSize( btn.reqWidth(), btnHeight );
				buttons.add( btn );
			}
			return buttons;
		}

		private void killAll( ArrayList<RedButton> buttons ) {
			for (RedButton button : buttons) {
				button.killAndErase();
			}
		}

		protected boolean enabled( int index ) {
			return true;
		}

		protected void onSelect( int index ) {
		}

		protected boolean hasIcon( int index ) {
			return false;
		}

		protected Image getIcon( int index ) {
			return null;
		}
	}
}
