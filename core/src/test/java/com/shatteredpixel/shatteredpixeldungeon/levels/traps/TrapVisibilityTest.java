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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.LevelGenTest;
import com.shatteredpixel.shatteredpixeldungeon.Modifiers;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

/** The "Visible traps" setting reveals a level's hidden traps, and is off by default. */
public class TrapVisibilityTest {

	private static boolean defaultValue;

	@BeforeClass
	public static void setUp() {
		LevelGenTest.setUp();
		defaultValue = SPDSettings.trapsVisible(); //read before any test changes it
	}

	@After
	public void reset() {
		SPDSettings.trapsVisible( false );
	}

	@Test
	public void defaultIsHidden() {
		assertFalse( defaultValue );
	}

	//a regular floor with at least one hidden trap
	private static Level levelWithHiddenTraps() {
		SPDSettings.modifiers( new Modifiers() );
		Dungeon.daily = Dungeon.dailyReplay = false;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		for (long seed = 1; seed < 50; seed++) {
			Dungeon.seed = seed;
			Dungeon.init();
			for (int depth = 2; depth <= 9; depth++) {
				if (depth == 5) continue;
				Dungeon.depth = depth;
				Dungeon.branch = 0;
				Level level = Dungeon.newLevel();
				Dungeon.level = level;
				if (hiddenTraps( level ) > 0) return level;
			}
		}
		return null;
	}

	private static int hiddenTraps( Level level ) {
		int n = 0;
		for (Trap trap : level.traps.valueList()) {
			if (!trap.visible) n++;
		}
		return n;
	}

	@Test
	public void offLeavesTrapsHidden() {
		Level level = levelWithHiddenTraps();
		assertNotNull( level );
		int hidden = hiddenTraps( level );
		TrapVisibility.revealAll( level );
		assertEquals( hidden, hiddenTraps( level ) );
	}

	@Test
	public void onRevealsHiddenTraps() {
		Level level = levelWithHiddenTraps();
		assertNotNull( level );
		SPDSettings.trapsVisible( true );
		TrapVisibility.revealAll( level );
		assertEquals( 0, hiddenTraps( level ) );
		for (Trap trap : level.traps.valueList()) {
			assertTrue( level.map[trap.pos] != Terrain.SECRET_TRAP );
			assertFalse( level.secret[trap.pos] );
		}
	}
}
