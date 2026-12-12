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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Amnesia extends Buff {

	@Override
	public boolean act() {
		ArrayList<Integer> cells = new ArrayList<>();

		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (Dungeon.level.mapped[i]) cells.add(i);
		}

		if (!cells.isEmpty()) {
			Random.shuffle(cells);

			int size = cells.size();
			boolean fullUpdate = size > 10;
			int toDelete = Math.max(Random.NormalIntRange((int) Math.floor(size / 3f), (int) Math.ceil(size / 2f)), Math.min(size, 3));
			while (toDelete-- > 0) {
				int cell = cells.remove(--size);
				Dungeon.level.mapped[cell] = false;
				if (!fullUpdate) GameScene.updateFog(cell, 1);
			}
			if (fullUpdate) GameScene.updateFog();
		}

		spend(TICK);
		return true;
	}

	//map-revealing items call this so that what they show isn't forgotten right away
	public static void holdOff( Char ch, float time ) {
		Amnesia amnesia = ch.buff( Amnesia.class );
		if (amnesia != null) amnesia.postpone( time );
	}

	//called after the hero's sight is updated: only what is seen right now (and adjacent) stays remembered
	public static void forgetUnseen( Level level ) {
		if (!Challenges.AMNESIA.enabled()) return;

		boolean forgot = false;
		for (int i = 0; i < level.length(); i++) {
			if (level.visited[i] && !level.heroFOV[i] && !level.adjacent( i, Dungeon.hero.pos )) {
				level.visited[i] = false;
				forgot = true;
			}
		}
		//a partial update would not darken cells which were forgotten
		if (forgot) GameScene.updateFog();
	}

	@Override
	public void postpone(float time) {
		super.postpone(time);
	}
}
