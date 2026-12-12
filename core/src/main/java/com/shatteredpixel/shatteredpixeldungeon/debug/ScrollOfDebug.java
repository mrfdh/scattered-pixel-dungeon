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
 * Scroll of Debug
 * Copyright (C) 2021 Zrp200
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

import static java.util.Arrays.copyOfRange;

import com.badlogic.gdx.utils.IntMap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.levelpacks.LevelPack;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;

import java.io.File;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Scroll of Debug scans the game package via ClassLoader to find instantiable classes and provides
 * a command interface for spawning items/mobs, placing traps, applying buffs, seeding blobs,
 * teleporting, changing depth, identifying items, and editing hero stats.
 *
 * @implNote Class scanning works on desktop directory/jar classpaths.
 *
 * @author <a href="https://github.com/zrp200/scrollofdebug">Zrp200</a> (ported to SPD v4.0.3)
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ScrollOfDebug extends Scroll {

	{
		image = ItemSpriteSheet.SCROLL_HOLDER;
		unique = true;
	}

	/** Root package containing game classes. */
	private static final String ROOT = "com.shatteredpixel.shatteredpixeldungeon";

	private enum Command {
		HELP( null,
				"[COMMAND | all]",
				"Gives more information on commands, or in the case of 'all', all of them." ),
		GIVE( Item.class,
				"ITEM [_+_LEVEL] [_x_QUANTITY] [-f | --force] [METHOD [args]]",
				"Creates and puts into your inventory the generated item." ),
		SPAWN( Mob.class,
				"MOB [here | _x_COUNT | CHAMPION...]",
				"Summons the indicated mob on the floor (randomly, or at a chosen tile with 'here'). Any number of champion titles (e.g. blazing, citadel) can be given to attach to the mobs." ),
		SET( Trap.class,
				"TRAP",
				"Sets a trap at an indicated position." ),
		AFFECT( Buff.class,
				"BUFF [duration] [METHOD [args]]",
				"Attaches a buff to a chosen character." ),
		SEED( Blob.class,
				"BLOB [amount]",
				"Seeds a blob of the specified amount to a targeted tile." ),
		TELEPORT( null,
				"[random]",
				"Teleports you to a selected tile on the current floor, or randomly with 'random'." ),
		DEPTH( null,
				"<1-26 | +N | -N> [branch]",
				"Changes floor depth (branch 0: 1-26; branch 1: 11-14 mining, 16-19 vault)." ),
		IDENTIFY( null,
				"[all]",
				"Identifies all items in your inventory, or also all potion/scroll/ring types with 'all'." ),
		HERO( null,
				"<lvl N | str N | hp N | heal | gold N | METHOD [args]>",
				"Edits hero stats or invokes a method on the hero." ),
		INSPECT( Object.class,
				"CLASS",
				"Gives a list of supported methods for the indicated class." ) {
			@Override
			String fullDocumentation( PackageTrie trie ) {
				return documentation();
			}
		};

		final Class<?> paramClass;
		final String syntax, description;

		Command( Class<?> paramClass, String syntax, String description ) {
			this.paramClass = paramClass;
			this.syntax = syntax;
			this.description = description;
		}

		@Override
		public String toString() {
			return name().toLowerCase( Locale.ROOT );
		}

		String documentation() {
			return documentation( this, syntax, description );
		}

		static String documentation( Object command, String syntax, String description ) {
			return String.format( "_%s_ %s\n%s", command, syntax, description );
		}

		String fullDocumentation( PackageTrie trie ) {
			String documentation = documentation();
			if ( paramClass != null && trie != null ) {
				documentation += "\n\n_Valid Classes_:" + trie.listAllClasses( paramClass );
			}
			return documentation;
		}

		static Command get( String string ) {
			try {
				return valueOf( string.toUpperCase( Locale.ROOT ) );
			} catch ( Exception e ) {
				return null;
			}
		}
	}

	@Override
	public void reset() {
		super.reset();
		image = ItemSpriteSheet.SCROLL_HOLDER;
	}

	@Override
	public void execute( Hero hero, String action ) {
		if ( action.equals( AC_READ ) ) {
			GameScene.cancel();
			curUser = hero;
			curItem = this;
			if ( DebugTools.isDebugAvailable() ) {
				doRead();
			}
			return;
		}
		super.execute( hero, action );
	}

	@Override
	public void doRead() {
		if ( !DebugTools.isDebugAvailable() ) {
			return;
		}
		GameScene.show( new WndTextInput( "Enter Command:", null, "", 100, false, "Execute", "Cancel" ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if ( !positive ) return;
				executeCommand( text );
			}
		} );
	}

	/**
	 * Parses and executes a single debug command line.
	 *
	 * @return true if the command was recognized and executed (or started a cell selector).
	 */
	public boolean executeCommand( String text ) {
		if ( !DebugTools.isDebugAvailable() ) {
			return false;
		}
		if ( text == null ) return false;
		String trimmed = text.trim();
		if ( trimmed.isEmpty() ) return false;

		Hero hero = curUser != null ? curUser : Dungeon.hero;
		if ( curUser == null ) curUser = hero;

		String[] input = trimmed.split( "\\s+" );
		Command command = Command.get( input[0] );
		if ( command == null ) {
			GLog.w( "\"%s\" is not a valid command.", input[0] );
			return false;
		}

		PackageTrie trie = getTrie();

		switch (command) {
			case HELP:
				return handleHelp( input, trie );
			case TELEPORT:
				return handleTeleport( input );
			case DEPTH:
				return handleDepth( input );
			case IDENTIFY:
				return handleIdentify( input, hero );
			case HERO:
				return handleHero( input, hero );
			default:
				break;
		}

		if ( input.length <= 1 ) {
			return handleHelp( new String[]{ "help", command.toString() }, trie );
		}

		if ( trie == null ) {
			GLog.w( "Class scanning is unavailable on this platform." );
			return false;
		}

		Class _cls = trie.findClass( input[1], command.paramClass );

		if ( command == Command.INSPECT ) {
			Class cls = _cls;
			if ( cls == null ) {
				Command c = Command.get( input[1] );
				if ( c != null ) cls = c.paramClass;
			}
			if ( cls != null ) {
				StringBuilder message = new StringBuilder();
				for (Map.Entry<Class, Set<Method>> entry : hierarchy( cls ).entrySet()) {
					String className = entry.getKey().getName();
					int i = className.indexOf( ROOT );
					if ( i == -1 ) continue;
					className = className.substring( i + ROOT.length() + 1 );
					message.append( "\n\n_" ).append( className ).append( "_" );
					for (Method m : entry.getValue()) {
						message.append( "\n_" ).append( Modifier.isStatic( m.getModifiers() ) ? '*' : '-' ).append( "_" )
								.append( m.getName() );
						for (Class p : m.getParameterTypes()) {
							if ( p == Hero.class ) continue;
							message.append( ' ' ).append( p.getSimpleName().toUpperCase( Locale.ROOT ) );
						}
					}
				}
				GameScene.show( new HelpWindow( "inspection of _" + input[1] + "_:" + message.toString() ) );
				return true;
			}
			GLog.w( "Class \"%s\" not found.", input[1] );
			return false;
		}

		final Class cls = _cls;
		Object o = null;
		boolean valid = cls != null;
		if ( valid ) {
			try {
				o = Reflection.newInstanceUnhandled( cls );
			} catch ( Exception e ) {
				valid = false;
			}
		}

		if ( !valid || o == null ) {
			GLog.w( "%s \"%s\" not found.", command.paramClass.getSimpleName(), input[1] );
			return false;
		}

		switch (command) {
			case SPAWN:
				return handleSpawn( cls, (Mob) o, input );
			case SET:
				return handleSetTrap( (Trap) o );
			case GIVE:
				return handleGive( (Item) o, input, hero );
			case AFFECT:
				return handleAffect( cls, (Buff) o, input );
			case SEED:
				return handleSeed( cls, input );
			default:
				return false;
		}
	}

	private boolean handleHelp( String[] input, PackageTrie trie ) {
		String output = null;
		boolean all = false;
		if ( input.length > 1 ) {
			Command cmd = Command.get( input[1] );
			if ( cmd != null ) output = cmd.fullDocumentation( trie );
			else all = input[1].equalsIgnoreCase( "all" );
		}
		if ( output == null ) {
			StringBuilder builder = new StringBuilder();
			for (Command cmd : Command.values()) {
				if ( all ) {
					if ( cmd != Command.HELP ) {
						builder.append( "\n\n" ).append( cmd.fullDocumentation( trie ) );
					}
				} else {
					builder.append( String.format( "\n_%s_: %s", cmd, cmd.description ) );
				}
			}
			output = builder.toString().trim();
		}
		GameScene.show( new HelpWindow( output ) );
		return true;
	}

	/** Looks up a champion title by its simple class name, e.g. "blazing" or "citadel". */
	private static Class<? extends ChampionEnemy> championTitle( String name ) {
		for (Class<? extends ChampionEnemy> cl : ChampionEnemy.allTitles()) {
			if ( cl.getSimpleName().toLowerCase( Locale.ROOT ).equals( name ) ) return cl;
		}
		return null;
	}

	private boolean handleSpawn( Class cls, Mob firstMob, String[] input ) {
		boolean pickCell = false;
		int count = 1;
		ArrayList<Class<? extends ChampionEnemy>> titles = new ArrayList<>();
		for (int i = 2; i < input.length; i++) {
			String arg = input[i].toLowerCase( Locale.ROOT );
			Class<? extends ChampionEnemy> title = championTitle( arg );
			if ( title != null ) {
				titles.add( title );
			} else if ( arg.equals( "here" ) || arg.equals( "cell" ) ) {
				pickCell = true;
			} else if ( arg.startsWith( "x" ) && arg.length() > 1 ) {
				try {
					count = Math.max( 1, Math.min( 50, Integer.parseInt( arg.substring( 1 ) ) ) );
				} catch ( NumberFormatException e ) {
					// ignore
				}
			}
		}

		if ( pickCell ) {
			GameScene.selectCell( new CellSelector.Listener() {
				@Override
				public void onSelect( Integer cell ) {
					if ( cell == null || cell == -1 ) return;
					if ( Actor.findChar( cell ) != null ) {
						GLog.w( "Tile is already occupied." );
						return;
					}
					firstMob.pos = cell;
					for (Class<? extends ChampionEnemy> title : titles) Buff.append( firstMob, title );
					GameScene.add( firstMob );
					GLog.w( "Summoned %s.", firstMob.name() );
				}

				@Override
				public String prompt() {
					return "Select location to summon " + firstMob.name() + ":";
				}
			} );
			return true;
		}

		int spawned = 0;
		for (int i = 0; i < count; i++) {
			Mob mob;
			if ( i == 0 ) {
				mob = firstMob;
			} else {
				try {
					mob = (Mob) Reflection.newInstanceUnhandled( cls );
				} catch ( Exception e ) {
					break;
				}
			}
			mob.pos = Dungeon.level.randomRespawnCell( mob );
			if ( mob.pos != -1 ) {
				for (Class<? extends ChampionEnemy> title : titles) Buff.append( mob, title );
				GameScene.add( mob );
				spawned++;
			}
		}

		if ( spawned > 0 ) {
			if ( spawned == 1 ) {
				GLog.w( "Summoned %s.", firstMob.name() );
			} else {
				GLog.w( "Summoned %dx %s.", spawned, firstMob.name() );
			}
			return true;
		} else {
			GLog.w( "Could not find a valid respawn cell for %s.", firstMob.name() );
			return false;
		}
	}

	private boolean handleSetTrap( Trap trap ) {
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				if ( cell == null || cell == -1 ) return;
				Dungeon.level.setTrap( trap.set( cell ).reveal(), cell );
				// TODO(tcpd-port T3.D): remove Terrain.TRAP set once trap terrain rework removes Terrain.TRAP.
				Level.set( cell, Terrain.TRAP );
				GameScene.updateMap( cell );
			}

			@Override
			public String prompt() {
				return "Select location of trap:";
			}
		} );
		return true;
	}

	private boolean handleGive( Item item, String[] input, Hero hero ) {
		item.identify();
		boolean collect = false;
		int last = 1;
		for (int i = 2; i < input.length; i++) {
			try {
				if ( input[i].startsWith( "--force" ) || input[i].equalsIgnoreCase( "-f" ) ) {
					collect = true;
					last = i;
				} else if ( input[i].length() > 1 ) {
					char prefix = input[i].toLowerCase( Locale.ENGLISH ).charAt( 0 );
					if ( prefix == 'x' ) {
						int number = Integer.parseInt( input[i].substring( 1 ) );
						item.quantity( Math.max( 1, number ) );
						last = i;
					} else if ( prefix == '+' ) {
						int number = Integer.parseInt( input[i].substring( 1 ) );
						item.level( number );
						last = i;
					}
				}
			} catch ( NumberFormatException e ) {
				// ignore non-numeric argument; handled as method name below
			}
		}

		if ( ++last < input.length ) {
			executeMethod( input[last++], item, copyOfRange( input, last, input.length ) );
		}

		if ( hero == null ) return false;

		Item toPickUp = collect ? new Item() {
			{
				image = item.image;
			}

			@Override
			public boolean collect( Bag container ) {
				return item.collect( container );
			}
		} : item;

		boolean pickedUp = hero.sprite != null ? toPickUp.doPickUp( hero ) : toPickUp.collect( hero.belongings.backpack );
		if ( pickedUp ) {
			boolean important = item.unique && (item instanceof Scroll || item instanceof Potion);
			String pickupMessage = Messages.capitalize( Messages.get( hero, "you_now_have", item.name() ) );
			if ( important ) GLog.p( pickupMessage );
			else GLog.i( pickupMessage );
			if ( hero.sprite != null ) {
				hero.spend( -hero.cooldown() );
			}
		} else if ( Dungeon.level != null ) {
			Dungeon.level.drop( item, hero.pos );
			GLog.w( "Backpack full, dropped %s at your feet.", item.name() );
		}
		return true;
	}

	private boolean handleAffect( Class cls, Buff buff, String[] input ) {
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public String prompt() {
				return "Select the character to apply the buff to:";
			}

			@Override
			public void onSelect( Integer cell ) {
				Char target;
				if ( cell == null || cell == -1 || (target = Actor.findChar( cell )) == null ) return;
				Buff added = null;
				int index = 2;
				boolean success = false;

				if ( index >= input.length ) {
					added = Buff.affect( target, cls );
				} else {
					if ( buff instanceof FlavourBuff ) {
						try {
							added = Buff.affect( target, cls, Float.parseFloat( input[index] ) );
							index++;
						} catch ( NumberFormatException e ) {
							added = Buff.affect( target, cls );
						}
					} else {
						added = Buff.affect( target, cls );
						String[] methodNames = { "set", "reset", "prolong", "extend" };
						for (String methodName : methodNames) {
							if ( success = executeMethod( methodName, added, copyOfRange( input, index, input.length ) ) ) {
								break;
							}
						}
					}
					if ( !success
							&& index < input.length
							&& !executeMethod( input[index], added, copyOfRange( input, index + 1, input.length ) ) ) {
						GLog.w( "Warning: No supported method matching %s was found.", input[index] );
					}
				}
				if ( added == null ) {
					added = Buff.affect( target, cls );
				}
				if ( added != null && added.icon() == BuffIndicator.NONE && !added.announced && target.sprite != null ) {
					int color;
					switch (added.type) {
						case POSITIVE:
							color = CharSprite.POSITIVE;
							break;
						case NEGATIVE:
							color = CharSprite.NEGATIVE;
							break;
						default:
							color = CharSprite.NEUTRAL;
							break;
					}
					target.sprite.showStatus( color, added.toString() );
				}
			}
		} );
		return true;
	}

	private boolean handleSeed( Class cls, String[] input ) {
		int a = 1;
		if ( input.length > 2 ) {
			try {
				a = Integer.parseInt( input[2] );
			} catch ( Exception e ) {
				// default to 1
			}
		}
		final int amount = a;
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public String prompt() {
				return "Select the tile to seed the blob:";
			}

			@Override
			public void onSelect( Integer cell ) {
				if ( cell == null || cell == -1 ) return;
				GameScene.add( Blob.seed( cell, amount, (Class<Blob>) cls ) );
			}
		} );
		return true;
	}

	private boolean handleTeleport( String[] input ) {
		if ( input.length > 1 && input[1].equalsIgnoreCase( "random" ) ) {
			return DebugTools.teleportHeroRandom();
		}
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public String prompt() {
				return "Select tile to teleport to:";
			}

			@Override
			public void onSelect( Integer cell ) {
				if ( cell == null || cell == -1 ) return;
				DebugTools.teleportHero( cell );
			}
		} );
		return true;
	}

	private boolean handleDepth( String[] input ) {
		LevelPack pack = Dungeon.levelPack;
		if ( input.length <= 1 ) {
			GLog.i( "Current depth: %d (branch %d). Usage: depth <depth | first | last | +N | -N> [branch]. "
					+ "Floors in this level pack: %d-%d.", Dungeon.depth, Dungeon.branch,
					pack.firstDepth(), pack.amuletDepth() );
			return true;
		}
		try {
			String arg = input[1];
			int targetDepth;
			if ( arg.equalsIgnoreCase( "first" ) ) {
				targetDepth = pack.firstDepth();
			} else if ( arg.equalsIgnoreCase( "last" ) || arg.equalsIgnoreCase( "amulet" ) ) {
				targetDepth = pack.amuletDepth();
			} else if ( arg.startsWith( "+" ) || arg.startsWith( "-" ) ) {
				//relative moves follow the pack's order of floors
				int steps = Integer.parseInt( arg );
				targetDepth = Dungeon.depth;
				for ( ; steps > 0 && pack.marker( targetDepth ) != null; steps-- ) targetDepth = pack.nextDepth( targetDepth );
				for ( ; steps < 0 && pack.marker( targetDepth ) != null; steps++ ) targetDepth = pack.prevDepth( targetDepth );
			} else {
				targetDepth = Integer.parseInt( arg );
			}
			int targetBranch = input.length > 2 ? Integer.parseInt( input[2] ) : 0;
			return DebugTools.changeDepth( targetDepth, targetBranch );
		} catch ( NumberFormatException e ) {
			GLog.w( "Invalid depth argument: \"%s\".", input[1] );
			return false;
		}
	}

	private boolean handleIdentify( String[] input, Hero hero ) {
		boolean all = input.length > 1 && input[1].equalsIgnoreCase( "all" );
		int count = DebugTools.identifyAll( hero, all );
		GLog.p( "Identified %d item(s)%s.", count, all ? " / types" : "" );
		return true;
	}

	private boolean handleHero( String[] input, Hero hero ) {
		if ( hero == null ) return false;
		if ( input.length <= 1 ) {
			GLog.i( "Hero lvl=%d STR=%d HP=%d/%d gold=%d", hero.lvl, hero.STR, hero.HP, hero.HT, Dungeon.gold );
			return true;
		}

		String sub = input[1].toLowerCase( Locale.ROOT );
		try {
			if ( sub.equals( "heal" ) ) {
				hero.HP = hero.HT;
				if ( hero.sprite != null ) {
					hero.sprite.showStatus( CharSprite.POSITIVE, Integer.toString( hero.HT ) );
				}
				GLog.p( "Healed to %d/%d HP.", hero.HP, hero.HT );
				return true;
			} else if ( sub.equals( "hp" ) && input.length > 2 ) {
				int hp = Math.max( 1, Integer.parseInt( input[2] ) );
				if ( hp > hero.HT ) hero.HT = hp;
				hero.HP = hp;
				GLog.p( "Hero HP set to %d/%d.", hero.HP, hero.HT );
				return true;
			} else if ( sub.equals( "str" ) && input.length > 2 ) {
				hero.STR = Math.max( 1, Integer.parseInt( input[2] ) );
				GLog.p( "Hero STR set to %d.", hero.STR );
				return true;
			} else if ( sub.equals( "lvl" ) && input.length > 2 ) {
				int targetLvl = Math.max( 1, Math.min( Hero.MAX_LEVEL, Integer.parseInt( input[2] ) ) );
				if ( targetLvl > hero.lvl ) {
					while ( hero.lvl < targetLvl ) {
						hero.earnExp( hero.maxExp() - hero.exp, ScrollOfDebug.class );
					}
				} else if ( targetLvl < hero.lvl ) {
					hero.lvl = targetLvl;
					hero.exp = 0;
					hero.updateHT( false );
				}
				GLog.p( "Hero level set to %d (HP %d/%d).", hero.lvl, hero.HP, hero.HT );
				return true;
			} else if ( sub.equals( "gold" ) && input.length > 2 ) {
				Dungeon.gold = Math.max( 0, Integer.parseInt( input[2] ) );
				GLog.p( "Gold set to %d.", Dungeon.gold );
				return true;
			}
		} catch ( NumberFormatException e ) {
			GLog.w( "Invalid number for hero %s.", sub );
			return false;
		}

		if ( executeMethod( input[1], hero, copyOfRange( input, 2, input.length ) ) ) {
			return true;
		}
		GLog.w( "Unknown hero subcommand or method: \"%s\".", input[1] );
		return false;
	}

	@Override
	public String name() {
		return "Scroll of Debug";
	}

	@Override
	public String desc() {
		StringBuilder builder = new StringBuilder();
		builder.append( "A scroll that gives you great power, letting you create virtually any item or mob in the game and manipulate the current run." )
				.append( "\n\nCommands:" );
		for (Command cmd : Command.values()) {
			builder.append( "\n\n_-_ " ).append( cmd.documentation() );
		}
		return builder.append( "\n"
				+ "\nPlease note that some possible inputs may crash the game or cause unexpected behavior, especially if they weren't intended to be created spontaneously." )
				.toString();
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

	/** Dynamic method execution logic. */
	boolean executeMethod( String methodName, Object obj, String... args ) {
		ArrayList<Method> methods = new ArrayList<>();
		for (Method method : obj.getClass().getMethods()) {
			if ( method.getName().equalsIgnoreCase( methodName ) ) methods.add( method );
		}
		Collections.sort( methods, ( m1, m2 ) -> m2.getParameterTypes().length - m1.getParameterTypes().length );
		for (Method method : methods) {
			try {
				method.invoke( obj, getArguments( method.getParameterTypes(), args ) );
				return true;
			} catch ( Exception e ) {
				// try next overload
			}
		}
		return false;
	}

	Object[] getArguments( Class[] params, String[] input ) throws Exception {
		Object[] args = new Object[params.length];
		int j = 0;
		IntMap<Class> delayedChecks = new IntMap<>();
		PackageTrie trie = getTrie();
		for (int i = 0; i < params.length; i++) {
			Class type = params[i];
			if ( type == int.class || type == Integer.class ) {
				if ( input[j].equalsIgnoreCase( "cell" ) ) delayedChecks.put( i, Integer.class );
				else args[i] = Integer.parseInt( input[j] );
				j++;
			} else if ( type == float.class || type == Float.class ) {
				args[i] = Float.parseFloat( input[j++] );
			} else if ( type == String.class ) {
				args[i] = input[j++];
			} else if ( type == Boolean.class || type == boolean.class ) {
				args[i] = Boolean.parseBoolean( input[j++] );
			} else if ( Enum.class.isAssignableFrom( type ) ) {
				for (String name : new String[]{
						input[j], input[j].toUpperCase( Locale.ROOT ), input[j].toLowerCase( Locale.ROOT )
				}) {
					try {
						args[i] = Enum.valueOf( type, name );
					} catch ( IllegalArgumentException e ) {
						// continue
					}
				}
				j++;
			} else if ( Char.class.isAssignableFrom( type ) ) {
				if ( type == Char.class && input[j].equalsIgnoreCase( "hero" ) ) {
					params[i] = Hero.class;
					j++;
				}
				if ( params[i] == Hero.class ) args[i] = curUser;
				else delayedChecks.put( i, type );
			} else if ( trie != null ) {
				args[i] = Class.class.isAssignableFrom( type )
						? trie.findClass( input[j++], Object.class )
						: Reflection.newInstanceUnhandled( trie.findClass( input[j++], type ) );
			}
			if ( args[i] == null && !delayedChecks.containsKey( i ) ) throw new IllegalArgumentException();
		}
		if ( delayedChecks.notEmpty() ) throw new IllegalArgumentException();
		return args;
	}

	TreeMap<Class, Set<Method>> hierarchy( Class base ) {
		TreeMap<Class, Set<Method>> map = new TreeMap<>( ( c1, c2 ) -> {
			int res = 0;
			if ( c1.isAssignableFrom( c2 ) ) res++;
			if ( c2.isAssignableFrom( c1 ) ) res--;
			return res;
		} );
		for (Method m : base.getMethods()) {
			Class key = m.getDeclaringClass();
			Set<Method> value = map.get( key );
			if ( value == null ) map.put( key, value = new HashSet<>() );
			value.add( m );
		}
		return map;
	}

	private static class ClassNameMap extends HashMap<String, Class> {
		ArrayList<String> getNames() {
			ArrayList<String> names = new ArrayList<>();
			for (Map.Entry<String, Class> entry : entrySet()) {
				if ( entry.getValue() != null ) names.add( entry.getKey() );
			}
			Collections.sort( names );
			return names;
		}

		@Override
		public Class put( String key, Class cls ) {
			String newKey = key;
			if ( containsKey( key ) ) {
				Class existing = get( key );
				if ( existing != null ) {
					super.put( key, null );
					put( extendPath( key, existing ), existing );
				}
				newKey = extendPath( key, cls );
			}
			//noinspection StringEquality
			return key == newKey ? super.put( key, cls ) : put( newKey, cls );
		}

		private static String extendPath( String name, Class cls ) {
			if ( cls == null ) return name;

			String fullName = cls.getName();

			int right = fullName.indexOf( name );
			if ( right <= 0 ) return name;

			int left = fullName.lastIndexOf( '$', right - 2 );
			if ( left == -1 ) left = fullName.lastIndexOf( '.', right - 2 );

			return fullName.substring( left + 1, right ) + name;
		}
	}

	// reflection logic (lazy-loaded on first use in debug builds)

	public static ClassLoader loader = ScrollOfDebug.class.getClassLoader();
	private static PackageTrie trie = null;
	private static boolean trieLoaded = false;

	public static synchronized PackageTrie getTrie() {
		if ( !trieLoaded ) {
			trieLoaded = true;
			try {
				trie = getClassesForPackage( ROOT );
			} catch ( ClassNotFoundException e ) {
				ShatteredPixelDungeon.reportException( e );
			}
		}
		return trie;
	}

	public static class PackageTrie {
		private final HashMap<String, PackageTrie> subTries = new HashMap<>();
		private final ArrayList<Class<?>> classes = new ArrayList<>();

		public String listAllClasses( Class<?> parent ) {
			ClassNameMap names = new ClassNameMap();
			for (Class cls : getAllClasses()) {
				if ( parent.isAssignableFrom( cls ) ) names.put( cls.getSimpleName(), cls );
			}
			StringBuilder result = new StringBuilder();
			if ( !names.isEmpty() ) {
				for (String name : names.getNames()) result.append( "\n_-_ " ).append( name );
			}
			return result.toString();
		}

		private void add( String pkg, PackageTrie tree ) {
			if ( !tree.isEmpty() ) subTries.put( pkg, tree );
		}

		public PackageTrie findPackage( String name ) {
			return findPackage( name.split( "\\." ), 0 );
		}

		public PackageTrie findPackage( String[] path, int index ) {
			if ( index == path.length ) return this;

			PackageTrie match = getPackage( path[index] );
			PackageTrie found = match != null ? match.findPackage( path, index + 1 ) : null;

			if ( found != null ) return found;
			for (PackageTrie sub : subTries.values()) {
				if ( sub == match ) continue;
				found = sub.findPackage( path, 0 );
				if ( found != null ) return found;
			}
			return null;
		}

		public Class<?> findClass( String name, Class parent ) {
			return findClass( name.split( "\\." ), parent, 0 );
		}

		private Class<?> findClass( String[] path, Class parent, int i ) {
			if ( i == path.length ) return null;

			Class<?> found = null;
			PackageTrie match = null;
			if ( i + 1 < path.length ) {
				match = getPackage( path[i] );
				if ( match != null ) {
					found = match.findClass( path, parent, i + 1 );
					if ( found != null && (parent == null || parent.isAssignableFrom( found )) ) return found;
				}
			} else if ( (found = getClass( path[i] )) != null && (parent == null || parent.isAssignableFrom( found )) ) {
				return found;
			} else {
				found = null;
			}
			ArrayList<PackageTrie> toSearch = new ArrayList<>( subTries.values() );
			toSearch.remove( match );
			for (PackageTrie tree : toSearch) {
				if ( (found = tree.findClass( path, parent, i )) != null ) break;
			}
			return found;
		}

		public PackageTrie getPackage( String packageName ) {
			return subTries.get( packageName );
		}

		public Class<?> getClass( String className ) {
			boolean hasQualifiers = className.contains( "$" ) || className.contains( "." );
			for (Class<?> cls : classes) {
				boolean match = hasQualifiers
						? cls.getName().toLowerCase( Locale.ROOT ).endsWith( className.toLowerCase( Locale.ROOT ) )
						: cls.getSimpleName().equalsIgnoreCase( className );
				if ( match ) return cls;
			}
			return null;
		}

		public ArrayList<Class> getAllClasses() {
			ArrayList<Class> result = new ArrayList<>( this.classes );
			for (PackageTrie tree : subTries.values()) result.addAll( tree.getAllClasses() );
			return result;
		}

		public boolean isEmpty() {
			return subTries.isEmpty() && classes.isEmpty();
		}

		private PackageTrie getOrCreate( String pkg ) {
			PackageTrie stored = subTries.get( pkg );
			if ( stored == null ) subTries.put( pkg, stored = new PackageTrie() );
			return stored;
		}
	}

	private static class HelpWindow extends Window {
		private static final int WIDTH_MIN = 120, WIDTH_MAX = 220;

		HelpWindow( String message ) {
			int width = WIDTH_MIN;

			RenderedTextBlock text = PixelScene.renderTextBlock( 6 );
			text.text( message, width );

			while ( PixelScene.landscape()
					&& text.bottom() > (PixelScene.MIN_HEIGHT_L - 10)
					&& width < WIDTH_MAX ) {
				text.maxWidth( width += 20 );
			}

			int height = (int) text.bottom();
			int maxHeight = (int) (PixelScene.uiCamera.height * 0.9);
			boolean needScrollPane = height > maxHeight;
			if ( needScrollPane ) height = maxHeight;
			resize( (int) text.width(), height );
			if ( needScrollPane ) {
				Component wrapper = new Component();
				wrapper.setSize( text.width(), text.height() );
				ScrollPane sp = new ScrollPane( wrapper );
				add( sp );
				wrapper.add( text );
				text.setPos( 0, 0 );
				sp.setSize( wrapper.width(), height );
			} else {
				add( text );
			}
		}
	}

	/** Checks if we can create an instance of this class using a public no-arg constructor. */
	public static boolean canInstantiate( Class c ) {
		if ( c == null || c.isInterface() || Modifier.isAbstract( c.getModifiers() ) ) {
			return false;
		}
		if ( Reflection.isMemberClass( c ) && !Reflection.isStatic( c ) ) {
			return false;
		}
		try {
			c.getConstructor();
			return true;
		} catch ( NoSuchMethodException | SecurityException e ) {
			return false;
		}
	}

	/**
	 * Lists all instantiable classes in the specified package from the active classloader.
	 * Uses standard URL protocols (jar and file) for Java 11+ compatibility.
	 */
	public static PackageTrie getClassesForPackage( String pckgname ) throws ClassNotFoundException {
		PackageTrie root = new PackageTrie();

		try {
			if ( loader == null ) throw new ClassNotFoundException( "Can't get class loader." );

			final Enumeration<URL> resources = loader.getResources( pckgname.replace( '.', '/' ) );
			while ( resources.hasMoreElements() ) {
				URL url = resources.nextElement();
				if ( url == null ) break;
				try {
					String protocol = url.getProtocol();
					if ( "jar".equals( protocol ) ) {
						URLConnection connection = url.openConnection();
						if ( connection instanceof JarURLConnection ) {
							checkJarFile( (JarURLConnection) connection, pckgname, root );
						}
					} else if ( "file".equals( protocol ) ) {
						File dir;
						try {
							dir = new File( url.toURI() );
						} catch ( URISyntaxException e ) {
							dir = new File( URLDecoder.decode( url.getPath(), "UTF-8" ) );
						}
						checkDirectory( dir, pckgname, root );
					}
				} catch ( final UnsupportedEncodingException ex ) {
					throw new ClassNotFoundException(
							pckgname + " does not appear to be a valid package (Unsupported encoding)", ex );
				} catch ( final IOException ioex ) {
					throw new ClassNotFoundException(
							"IOException was thrown when trying to get all resources for " + pckgname, ioex );
				}
			}
		} catch ( final NullPointerException ex ) {
			throw new ClassNotFoundException(
					pckgname + " does not appear to be a valid package (Null pointer exception)", ex );
		} catch ( final IOException ioex ) {
			throw new ClassNotFoundException(
					"IOException was thrown when trying to get all resources for " + pckgname, ioex );
		}
		return root;
	}

	private static PackageTrie checkDirectory( File directory, String pckgname, PackageTrie trie ) {
		if ( directory.exists() && directory.isDirectory() ) {
			final String[] files = directory.list();
			if ( files == null ) return trie;

			for (final String file : files) {
				if ( file.endsWith( ".class" ) ) {
					try {
						Class<?> cls = Class.forName(
								pckgname + '.' + file.substring( 0, file.length() - 6 ),
								false,
								loader );
						if ( canInstantiate( cls ) ) trie.classes.add( cls );
					} catch ( Throwable ignored ) {
						// Skip classes that cannot be loaded on this platform/runtime.
					}
				} else {
					File sub = new File( directory, file );
					if ( sub.isDirectory() ) {
						trie.add( file, checkDirectory( sub, pckgname + "." + file, new PackageTrie() ) );
					}
				}
			}
		}
		return trie;
	}

	private static void checkJarFile( JarURLConnection connection, String pckgname, PackageTrie tree )
			throws IOException {
		final JarFile jarFile = connection.getJarFile();
		final Enumeration<JarEntry> entries = jarFile.entries();
		final String prefix = pckgname + ".";

		while ( entries.hasMoreElements() ) {
			JarEntry jarEntry = entries.nextElement();
			if ( jarEntry == null ) break;

			String name = jarEntry.getName();
			int index = name.indexOf( ".class" );
			if ( index == -1 ) continue;

			name = name.substring( 0, index ).replace( '/', '.' );
			if ( !name.startsWith( prefix ) ) continue;

			try {
				Class<?> cls = Class.forName( name, false, loader );
				if ( canInstantiate( cls ) ) {
					Package pkg = cls.getPackage();
					PackageTrie cur = tree;
					if ( pkg != null && pkg.getName().length() > pckgname.length() ) {
						for (String s : pkg.getName().substring( pckgname.length() ).split( "\\." )) {
							if ( !s.isEmpty() ) cur = cur.getOrCreate( s );
						}
					}
					cur.classes.add( cls );
				}
			} catch ( Throwable ignored ) {
				// Skip classes that cannot be loaded on this platform/runtime.
			}
		}
	}
}
