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

package com.shatteredpixel.shatteredpixeldungeon.levels.levelpacks;

import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;

//A region of the dungeon and the level classes it uses.
//A chapter is a property of a vanilla depth: depths 1-5 are SEWERS, 6-10 PRISON, ..., 26 LAST.
public enum Chapter {

	SEWERS( SewerLevel.class, SewerBossLevel.class, DeadEndLevel.class ),
	PRISON( PrisonLevel.class, PrisonBossLevel.class, DeadEndLevel.class ),
	//branch 1: the blacksmith's mines
	CAVES( CavesLevel.class, CavesBossLevel.class, MiningLevel.class ),
	//branch 1: the imp's vault
	CITY( CityLevel.class, CityBossLevel.class, VaultLevel.class ),
	HALLS( HallsLevel.class, HallsBossLevel.class, DeadEndLevel.class ),
	//the amulet floor
	LAST( LastLevel.class, LastLevel.class, DeadEndLevel.class ),
	//anything outside of the dungeon
	EMPTY( DeadEndLevel.class, DeadEndLevel.class, DeadEndLevel.class );

	public static final int FLOORS_PER_CHAPTER = 5;

	private final Class<? extends Level> level;
	private final Class<? extends Level> bossLevel;
	private final Class<? extends Level> branchLevel;

	Chapter( Class<? extends Level> level, Class<? extends Level> bossLevel, Class<? extends Level> branchLevel ){
		this.level = level;
		this.bossLevel = bossLevel;
		this.branchLevel = branchLevel;
	}

	public Class<? extends Level> level(){
		return level;
	}

	public Class<? extends Level> bossLevel(){
		return bossLevel;
	}

	//level class of quest sub-floors (branch 1) below a non-boss floor of this chapter
	public Class<? extends Level> branchLevel(){
		return branchLevel;
	}

	//1 for sewers, ..., 5 for halls, 6 for the amulet floor, 0 otherwise (matches upstream's region numbers)
	public int region(){
		return this == EMPTY ? 0 : ordinal() + 1;
	}

	public static Chapter fromDepth( int depth ){
		if (depth <= 0) return EMPTY;
		if (depth <= 25) return values()[(depth - 1) / FLOORS_PER_CHAPTER];
		if (depth == 26) return LAST;
		return EMPTY;
	}

	//1-5 inside a chapter, 5 being the boss floor
	public static int progressionFromDepth( int depth ){
		if (depth <= 0) return 0;
		return (depth - 1) % FLOORS_PER_CHAPTER + 1;
	}
}
