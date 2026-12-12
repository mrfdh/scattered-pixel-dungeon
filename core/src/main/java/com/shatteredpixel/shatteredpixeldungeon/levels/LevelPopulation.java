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

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WellWater;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Extermination;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Stacking;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HolderMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.PokerToken;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BlackjackRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapTerrain;
import com.shatteredpixel.shatteredpixeldungeon.utils.Currency;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Set;

/**
 * Challenge changes to what a level is filled with when it is created.
 */
public final class LevelPopulation {

	private LevelPopulation() {
	}

	/** @return a mob count with the HORDE, STACKING, INFINITY_MOBS etc. multipliers applied */
	public static int scaledMobs( int mobs ) {
		float mult = Challenges.nMobsMultiplier();
		return mult == 1 ? mobs : (int) Math.ceil( mobs * mult );
	}

	// *** initial mobs ***

	/** STACKING and very large mob counts can't use the regular one or two mobs per room */
	static boolean replacesMobPlacement() {
		return Challenges.STACKING.enabled() || Challenges.isTooManyMobs();
	}

	/**
	 * Places the initial mobs of a level when {@link #replacesMobPlacement()}.
	 * Must be called right after the entrance distance map was built.
	 *
	 * @param stdRooms     standard rooms, shuffled and weighted
	 * @param mobsToSpawn  the number of mobs the level should hold
	 * @param entranceFOV  cells which can be seen from the entrance
	 */
	static void placeMobs( RegularLevel level, ArrayList<Room> stdRooms, int mobsToSpawn, boolean[] entranceFOV ) {
		if (stdRooms.isEmpty()) return;

		//creating mobs may not change the distance map, but copy it to be safe
		boolean[] nearEntrance = new boolean[level.length()];
		for (int i = 0; i < nearEntrance.length; i++) {
			nearEntrance[i] = entranceFOV[i] || PathFinder.distance[i] != Integer.MAX_VALUE;
		}

		if (!Challenges.STACKING.enabled()) {
			placeCrowd( level, stdRooms, mobsToSpawn, nearEntrance );
		} else if (Challenges.INFINITY_MOBS.enabled()) {
			placeHugeStacks( level, stdRooms, nearEntrance );
		} else {
			placeStacks( level, stdRooms, mobsToSpawn, nearEntrance );
		}
	}

	//STACKING: one mob per room takes all of the room's later picks as stacks
	private static void placeStacks( RegularLevel level, ArrayList<Room> stdRooms, int mobsToSpawn,
									 boolean[] nearEntrance ) {
		HashMap<Room, Stacking> stacks = new HashMap<>();
		int failures = 0;
		int next = 0;
		while (mobsToSpawn > 0) {
			Room room = stdRooms.get( next++ % stdRooms.size() );

			Stacking stack = stacks.get( room );
			if (stack != null) {
				stack.count++;
				mobsToSpawn--;
				if (mobsToSpawn > 0 && Random.Int( 4 ) == 0) {
					stack.count++;
					mobsToSpawn--;
				}
				continue;
			}

			Mob mob = createInRoom( level, room, nearEntrance );
			if (mob != null) {
				mobsToSpawn--;
				stacks.put( room, Buff.affect( mob, Stacking.class ) );
				if (!Dungeon.isFirstLevel() && mobsToSpawn > 0 && Random.Int( 4 ) == 0
						&& createInRoom( level, room, nearEntrance ) != null) {
					mobsToSpawn--;
				}
			} else if (++failures > stdRooms.size() + 100) {
				return;
			}
		}
	}

	//INFINITY_MOBS with STACKING: each stack is as large as its room
	private static void placeHugeStacks( RegularLevel level, ArrayList<Room> stdRooms, boolean[] nearEntrance ) {
		for (Room room : stdRooms) {
			int cells = 0;
			for (Point p : room.charPlaceablePoints( level )) {
				int cell = level.pointToCell( p );
				if (isFloor( level, cell )) cells++;
			}
			Mob mob = createInRoom( level, room, nearEntrance );
			if (mob != null) {
				Buff.affect( mob, Stacking.class ).count = cells;
			}
		}
	}

	//very large mob counts: fill free cells of rooms and corridors directly
	private static void placeCrowd( RegularLevel level, ArrayList<Room> stdRooms, int mobsToSpawn,
									boolean[] nearEntrance ) {
		boolean[] taken = new boolean[level.length()];
		for (Mob mob : level.mobs) {
			taken[mob.pos] = true;
		}

		ArrayList<Integer> cells = new ArrayList<>();
		ArrayList<Integer> openCells = new ArrayList<>();
		boolean[] added = new boolean[level.length()];
		for (Room room : level.rooms) {
			if (!(room instanceof ConnectionRoom)
					&& !(room instanceof StandardRoom && stdRooms.contains( room ))) {
				continue;
			}
			for (Point p : room.charPlaceablePoints( level )) {
				int cell = level.pointToCell( p );
				if (!added[cell] && !nearEntrance[cell] && isFloor( level, cell )
						&& level.traps.get( cell ) == null && level.plants.get( cell ) == null) {
					added[cell] = true;
					cells.add( cell );
					if (level.openSpace[cell]) openCells.add( cell );
				}
			}
		}
		Random.shuffle( cells );
		Random.shuffle( openCells );

		while (mobsToSpawn > 0 && !cells.isEmpty()) {
			Mob mob = level.createMob();
			level.rollForChampion( mob );
			mobsToSpawn--;

			ArrayList<Integer> from = Char.hasProp( mob, Char.Property.LARGE ) ? openCells : cells;
			while (!from.isEmpty()) {
				int cell = from.remove( from.size() - 1 );
				if (!taken[cell]) {
					taken[cell] = true;
					mob.pos = cell;
					level.mobs.add( mob );
					break;
				}
			}
		}
	}

	private static boolean isFloor( Level level, int cell ) {
		return level.passable[cell] && !level.solid[cell]
				&& cell != level.entrance() && cell != level.exit();
	}

	//returns the new mob, or null if no space was found for it
	private static Mob createInRoom( RegularLevel level, Room room, boolean[] nearEntrance ) {
		Mob mob = level.createMob();
		level.rollForChampion( mob );

		for (int tries = 0; tries < 30; tries++) {
			int cell = level.pointToCell( room.random() );
			if (isFloor( level, cell )
					&& !nearEntrance[cell]
					&& level.findMob( cell ) == null
					&& room.canPlaceCharacter( level.cellToPoint( cell ), level )
					&& level.traps.get( cell ) == null && level.plants.get( cell ) == null
					&& (level.openSpace[cell] || !Char.hasProp( mob, Char.Property.LARGE ))) {
				mob.pos = cell;
				level.mobs.add( mob );
				return mob;
			}
		}
		return null;
	}

	/** EXTERMINATION: the enemies added by the initial population must all be killed */
	static void markExterminators( Level level, Set<Mob> presentBefore ) {
		if (!Challenges.EXTERMINATION.enabled() || level instanceof VaultLevel) return;
		for (Mob mob : level.mobs) {
			if (mob.alignment == Char.Alignment.ENEMY && !presentBefore.contains( mob )) {
				Buff.affect( mob, Extermination.class );
			}
		}
	}

	// *** heaps and traps, once a level has all of its items ***

	// SECOND_TRY: guarantees 1 of each equipment category + 1 random item every 3 non-boss floors
	static void addSecondTryItems( Level level ) {
		if (!Challenges.SECOND_TRY.enabled()) return;

		int d = Dungeon.depth - 1 - Dungeon.depth / 5;
		long seed = Dungeon.seed + Challenges.SECOND_TRY.id + d / 3;
		int offset = Math.floorMod( d, 3 );

		if (Math.floorMod( seed, 3 ) == offset) {
			level.addItemToSpawn( Generator.randomWeapon() );
		}
		seed = Math.abs( ((seed + 347) * 397) ^ (seed * 349) );
		if (Math.floorMod( seed, 3 ) == offset) {
			level.addItemToSpawn( Generator.randomArmor() );
		}
		seed = Math.abs( ((seed + 347) * 397) ^ (seed * 349) );
		if (Math.floorMod( seed, 3 ) == offset) {
			level.addItemToSpawn( Generator.random( Generator.Category.RING ) );
		}
		seed = Math.abs( ((seed + 347) * 397) ^ (seed * 349) );
		if (Math.floorMod( seed, 3 ) == offset) {
			level.addItemToSpawn( Generator.random( Generator.Category.WAND ) );
		}
		seed = Math.abs( ((seed + 347) * 397) ^ (seed * 349) );
		if (Math.floorMod( seed, 3 ) == offset) {
			level.addItemToSpawn( Generator.randomMissile() );
		}
		seed = Math.abs( ((seed + 347) * 397) ^ (seed * 349) );
		if (Math.floorMod( seed, 3 ) == offset) {
			level.addItemToSpawn( Generator.random() );
		}
	}

	static void afterItems( Level level ) {
		if (!Dungeon.bossLevel() && Dungeon.branch == 0) {
			if (Challenges.SECOND_TRY.enabled()) applySecondTry( level );
			if (Challenges.BLACKJACK.enabled()) blackjackHeaps( level );
			if (Challenges.MIMICS.enabled()) mimicsHeaps( level );
		}
		if (Challenges.THUNDERSTRUCK.enabled()) applyThunderstruck( level );
	}

	// SECOND_TRY: unlock special rooms, burn barricades, drain wells, and strip non-guaranteed loot
	private static void applySecondTry( Level level ) {
		int barricades = 0;
		for (int i = 0; i < level.length(); i++) {
			if (level.map[i] == Terrain.LOCKED_DOOR || level.map[i] == Terrain.CRYSTAL_DOOR) {
				Level.set( i, Terrain.DOOR, level );
			} else if (level.map[i] == Terrain.BARRICADE) {
				Level.set( i, Terrain.EMBERS, level );
				barricades++;
			} else if (level.map[i] == Terrain.WELL) {
				Level.set( i, Terrain.EMPTY_WELL, level );
			}
		}

		for (int c : level.heaps.keyArray()) {
			Heap h = level.heaps.get( c );
			if (h == null || h.type == Heap.Type.FOR_SALE) continue;
			for (Item item : new ArrayList<>( h.items )) {
				if (item.unique) continue;
				boolean keepTorch = Challenges.DARKNESS.enabled() && item instanceof Torch;
				if ((!level.guaranteedItems.contains( item ) && !keepTorch) || item instanceof Key) {
					h.items.remove( item );
				} else if (item instanceof PotionOfLiquidFlame && barricades-- > 0) {
					h.items.remove( item );
				}
			}
			if (h.items.isEmpty()) {
				level.heaps.remove( c );
			} else if (h.type == Heap.Type.LOCKED_CHEST || h.type == Heap.Type.CRYSTAL_CHEST) {
				h.type = Heap.Type.CHEST;
			}
		}

		Iterator<Blob> it = level.blobs.values().iterator();
		while (it.hasNext()) {
			Blob blob = it.next();
			if (blob instanceof WellWater || blob instanceof SacrificialFire) {
				it.remove();
			}
		}
	}

	// THUNDERSTRUCK: all traps on the floor start revealed
	private static void applyThunderstruck( Level level ) {
		for (Trap trap : level.traps.valueList()) {
			trap.reveal();
			if (level.map[trap.pos] == Terrain.SECRET_TRAP) {
				Level.set( trap.pos, Terrain.TRAP, level );
			} else {
				TrapTerrain.refresh( level, trap );
			}
		}
	}

	//BLACKJACK: items move to the blackjack room, and poker tokens are left in their place
	private static void blackjackHeaps( Level level ) {
		BlackjackRoom room = level.getBlackjackRoom();
		if (room == null) return;

		for (int cell : level.heaps.keyArray()) {
			Heap heap = level.heaps.get( cell );
			if (heap == null || heap.type == Heap.Type.FOR_SALE) continue;

			int tokens = 0;
			for (Item item : new ArrayList<>( heap.items )) {
				int price = Currency.TOKENS.sellPrice( item );
				if (price <= 0 || item.unique) continue;

				tokens += (int) (price * Random.NormalFloat( 0.33f, 1f ));
				if (heap.type == Heap.Type.LOCKED_CHEST) {
					room.chestItems.add( item );
				} else if (heap.type == Heap.Type.CRYSTAL_CHEST) {
					room.crystalItems.add( item );
				} else {
					room.sellItems.add( item );
				}
				heap.items.remove( item );
			}

			if (heap.items.isEmpty()) {
				level.heaps.remove( cell );
			}

			if (tokens > 0) {
				Heap tokenHeap = level.drop( new PokerToken( tokens ), cell );
				tokenHeap.haunted = heap.haunted;
				if (heap.type == Heap.Type.SKELETON
						|| heap.type == Heap.Type.REMAINS
						|| heap.type == Heap.Type.CHEST
						|| heap.type == Heap.Type.TOMB) {
					tokenHeap.type = heap.type;
				}
			}
		}
	}

	//MIMICS: chests are mimics holding their contents. MIMICS_2: so is every other heap
	private static void mimicsHeaps( Level level ) {
		for (int cell : level.heaps.keyArray()) {
			Heap heap = level.heaps.get( cell );
			if (heap != null
					&& (heap.type == Heap.Type.CHEST || Challenges.MIMICS_2.enabled())) {
				level.heaps.remove( cell );
				HolderMimic.spawnAt( cell, level, heap );
			}
		}
	}
}
