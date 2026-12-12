/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

//Mod: traps which sit on top of another floor tile (grass, water, ...) instead of replacing it.
// Upstream's trap terrains still exist and are used whenever a trap is placed on a bare floor.
// An 'overlay' trap is a trap with Trap.overlay set, on a cell which isn't trap terrain.
public class TrapTerrain {

	public static boolean isTrapTerrain( int terr ){
		return terr == Terrain.TRAP || terr == Terrain.SECRET_TRAP || terr == Terrain.INACTIVE_TRAP;
	}

	//whether a tile of this type can have a trap on it at all
	public static boolean canHoldOverlay( int terr ){
		if ((Terrain.flags[terr] & (Terrain.SOLID | Terrain.PIT)) != 0) return false;
		switch (terr){
			case Terrain.DOOR:
			case Terrain.OPEN_DOOR:
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
			case Terrain.EXIT:
			case Terrain.UNLOCKED_EXIT:
			case Terrain.WELL:
			case Terrain.EMPTY_WELL:
				return false;
			default:
				return true;
		}
	}

	//whether a new trap can be placed at this cell, on top of whatever is already there
	public static boolean canPlaceTrap( Level level, int cell ){
		if (level.traps.get(cell) != null || !canHoldOverlay(level.map[cell])
				|| level.getTransition(cell) != null) {
			return false;
		}
		Point p = level.cellToPoint(cell);
		for (CustomTilemap cust : level.customTiles){
			if (p.x >= cust.tileX && p.y >= cust.tileY
					&& p.x < cust.tileX + cust.tileW && p.y < cust.tileY + cust.tileH){
				return false;
			}
		}
		return true;
	}

	//picks a random cell which a new trap can be placed at, or -1
	public static int randomTrapCell( Level level ){
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i = 0; i < level.length(); i++){
			//only cells the game considers to be inside the level
			if (level.insideMap(i) && canPlaceTrap(level, i)){
				candidates.add(i);
			}
		}
		return candidates.isEmpty() ? -1 : Random.element(candidates);
	}

	//places a trap at a cell, using upstream's trap terrain where the floor is bare
	public static void place( Level level, Trap trap, int cell ){
		int terr = level.map[cell];
		level.setTrap(trap, cell);
		if (terr == Terrain.EMPTY || terr == Terrain.EMPTY_DECO || terr == Terrain.EMBERS
				|| terr == Terrain.INACTIVE_TRAP){
			trap.overlay = false;
			Level.set(cell, trap.visible ? Terrain.TRAP : Terrain.SECRET_TRAP, level);
		} else {
			trap.overlay = !isTrapTerrain(terr);
			level.updateCellFlags(cell);
		}
		GameScene.updateMap(cell);
	}

	public static Trap overlayAt( Level level, int cell ){
		Trap trap = level.traps.get(cell);
		if (trap != null && trap.overlay && !isTrapTerrain(level.map[cell])
				&& canHoldOverlay(level.map[cell])){
			return trap;
		}
		return null;
	}

	//whether an overlay trap survives its cell changing to a new terrain
	public static boolean keepsOverlay( Level level, int cell, int newTerrain ){
		return overlayAt(level, cell) != null && canHoldOverlay(newTerrain);
	}

	//called after the level's flag maps are set from terrain
	public static void applyFlags( Level level, int cell ){
		Trap trap = overlayAt(level, cell);
		if (trap == null || !trap.active) return;
		if (trap.visible){
			level.avoid[cell] = true;
			level.passable[cell] = false;
		} else {
			level.secret[cell] = true;
		}
	}

	//the overlay trap triggered by pressing this cell, or null
	public static Trap pressed( Level level, int cell, boolean hard ){
		Trap trap = overlayAt(level, cell);
		if (trap == null || !trap.active) return null;
		if (!trap.visible){
			//a 'soft' press ignores hidden traps
			if (!hard) return null;
			GLog.i(Messages.get(Level.class, "hidden_trap", trap.name()));
		}
		return trap;
	}

	//returns true if the trap at this cell was an overlay, and so no terrain change is needed
	public static boolean disarmOverlay( Level level, int cell ){
		Trap trap = overlayAt(level, cell);
		if (trap == null) return false;
		trap.active = false;
		level.updateCellFlags(cell);
		return true;
	}

	//returns false if an overlay trap prevents the cell from being flooded
	public static boolean prepareWater( Level level, boolean includeTraps, int cell ){
		if (overlayAt(level, cell) == null) return true;
		if (!includeTraps) return false;
		level.traps.remove(cell);
		return true;
	}

	//overlay traps affect flag maps, so those need refreshing when visibility changes
	public static void refresh( Level level, Trap trap ){
		if (level != null && trap.overlay && level.traps != null && level.traps.get(trap.pos) == trap){
			level.updateCellFlags(trap.pos);
		}
	}

}
