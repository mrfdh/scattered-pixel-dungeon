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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

//Mod: the "Visible traps" gameplay setting. While it's on, hidden traps are revealed whenever a
// level is entered (or the setting is turned on in game). Revealed traps stay revealed if it is
// turned off again. Traps which can't be found by searching (e.g. Tengu's arena) stay hidden.
public class TrapVisibility {

	public static void revealAll( Level level ){
		if (level == null || !SPDSettings.trapsVisible()) return;
		for (Trap trap : level.traps.valueList()){
			if (!trap.visible && trap.canBeSearched){
				level.discover( trap.pos );
			}
		}
	}
}
