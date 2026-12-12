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

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.levelpacks.LevelPack;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

/**
 * Shared helpers for debug-only tooling (gated on {@link DeviceCompat#isDebug()}).
 */
public final class DebugTools {

	private DebugTools() {
	}

	/**
	 * @return true only in debug (INDEV) builds; release builds always return false.
	 */
	public static boolean isDebugAvailable() {
		return Game.version != null && DeviceCompat.isDebug();
	}

	/**
	 * Grants the {@link Challenges#DEBUG} starter kit at run start, in debug builds only.
	 */
	public static void initHero( Hero hero ) {
		if ( !isDebugAvailable() || !Challenges.DEBUG.enabled() ) {
			return;
		}

		new ScrollOfDebug().identify().collect();
		new PotionOfDebug().identify().collect();
		new Amulet().collect();

		new PotionOfMindVision().quantity( 64 ).identify().collect();
		new PotionOfInvisibility().quantity( 64 ).identify().collect();
		new ScrollOfMagicMapping().quantity( 64 ).identify().collect();
		new PotionOfHealing().quantity( 100 ).identify().collect();

		Dungeon.gold = 1000000;
	}

	/**
	 * Descends one floor on the main branch of the current level pack, using upstream's
	 * {@link InterlevelScene.Mode#RETURN} flow. From a quest branch, returns to the same depth on the main branch.
	 */
	public static boolean descend() {
		if ( !isDebugAvailable() ) return false;

		if ( Dungeon.branch != 0 ) {
			return changeDepth( Dungeon.depth, 0 );
		}

		int nextDepth = Dungeon.levelPack.nextDepth( Dungeon.depth );
		if ( Dungeon.levelPack.marker( nextDepth ) == null ) {
			GLog.w( "Already at the last floor (%d).", Dungeon.depth );
			return false;
		}
		return changeDepth( nextDepth, 0 );
	}

	/**
	 * Changes to the given depth and branch. Branch 0 accepts every floor of the current
	 * {@link LevelPack}; other branches accept the quest sub-floors the pack defines
	 * (default pack: mining 11-14 on branch 1, vault 16-19 on branch 1).
	 */
	public static boolean changeDepth( int depth, int branch ) {
		if ( !isDebugAvailable() || Dungeon.hero == null || Dungeon.level == null ) {
			return false;
		}

		LevelPack pack = Dungeon.levelPack;
		boolean valid;
		if ( branch == 0 ) {
			valid = pack.marker( depth ) != null;
		} else {
			valid = pack.marker( depth ) != null && pack.levelClass( depth, branch ) != DeadEndLevel.class;
		}

		if ( !valid ) {
			GLog.w( "Invalid destination: depth %d, branch %d.", depth, branch );
			return false;
		}

		Level.beforeTransition();
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = branch;
		InterlevelScene.returnPos = -1;
		if ( Game.instance != null ) {
			Game.switchScene( InterlevelScene.class );
		}
		return true;
	}

	/**
	 * Teleports the hero directly to any valid unoccupied tile on the current floor (ignoring fog/pathing).
	 */
	public static boolean teleportHero( int cell ) {
		if ( !isDebugAvailable() || Dungeon.hero == null || Dungeon.level == null ) {
			return false;
		}

		Level level = Dungeon.level;
		if ( cell < 0 || cell >= level.length() ) {
			return false;
		}
		if ( (!level.passable[cell] && !level.avoid[cell])
				|| (Actor.findChar( cell ) != null && Actor.findChar( cell ) != Dungeon.hero) ) {
			GLog.w( "Cannot teleport to that tile." );
			return false;
		}

		if ( Dungeon.hero.sprite != null ) {
			ScrollOfTeleportation.appear( Dungeon.hero, cell );
		} else {
			Dungeon.hero.move( cell, false );
		}
		level.occupyCell( Dungeon.hero );
		Buff.detach( Dungeon.hero, Roots.class );
		Dungeon.observe();
		if ( Dungeon.hero.sprite != null ) {
			GameScene.updateFog();
			Dungeon.hero.interrupt();
		}
		return true;
	}

	/**
	 * Teleports the hero to a random valid location on the current floor.
	 */
	public static boolean teleportHeroRandom() {
		if ( !isDebugAvailable() || Dungeon.hero == null || Dungeon.level == null ) {
			return false;
		}
		return ScrollOfTeleportation.teleportChar( Dungeon.hero );
	}

	/**
	 * Identifies every item in the hero's inventory. When {@code includeTypes} is true,
	 * also marks all unknown Potion, Scroll, and Ring classes as known.
	 */
	public static int identifyAll( Hero hero, boolean includeTypes ) {
		if ( !isDebugAvailable() || hero == null ) {
			return 0;
		}

		int count = 0;
		for (Item item : hero.belongings) {
			if ( !item.isIdentified() ) {
				item.identify();
				count++;
			}
		}

		if ( includeTypes ) {
			for (Class<? extends Potion> cls : new ArrayList<>( Potion.getUnknown() )) {
				Potion p = Reflection.newInstance( cls );
				if ( p != null ) {
					p.setKnown();
					count++;
				}
			}
			for (Class<? extends Scroll> cls : new ArrayList<>( Scroll.getUnknown() )) {
				Scroll s = Reflection.newInstance( cls );
				if ( s != null ) {
					s.setKnown();
					count++;
				}
			}
			for (Class<? extends Ring> cls : new ArrayList<>( Ring.getUnknown() )) {
				Ring r = Reflection.newInstance( cls );
				if ( r != null ) {
					r.setKnown();
					count++;
				}
			}
		}

		Item.updateQuickslot();
		return count;
	}
}
