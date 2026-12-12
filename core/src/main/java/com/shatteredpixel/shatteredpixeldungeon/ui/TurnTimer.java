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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;

//MARATHON (and ON_A_BEAT): the time limit for each of the hero's turns, waiting once it runs out
public class TurnTimer {

	//extra time after a floor has been loaded
	private static final double LOADING_GRACE = 5;

	private static double left;

	public static boolean enabled() {
		return Challenges.MARATHON.enabled();
	}

	public static void reset() {
		left = Challenges.secondsPerTurn();
	}

	public static void sceneStarted() {
		left = Challenges.secondsPerTurn() + LOADING_GRACE;
	}

	//counts down while the game is waiting for the player. Runs on the render thread
	public static void update() {
		if (!enabled() || Dungeon.hero == null || !Dungeon.hero.ready || !Dungeon.hero.isAlive()) return;

		left -= Game.elapsed;
		if (left <= 0) {
			GameScene.cancel();
			Dungeon.hero.rest( false );
			reset();
		}
	}

	//the part of the time limit which has passed, from 0 to 1
	public static float elapsedPart() {
		return (float)Math.max( 0, Math.min( 1, 1 - left / Challenges.secondsPerTurn() ) );
	}

}
