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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.HashMap;
import java.util.HashSet;

public class RoomSeal extends Buff implements Hero.Doom {
	private static final String CELLS = "cells";
	private static final float LIMIT = 5;
	private static final int ARENA_SIZE = 3;
	private static final String COOLDOWN = "cooldown";
	private final HashMap<Integer, Emitter> emitters = new HashMap<>();
	private final HashSet<Integer> cells = new HashSet<>();
	private float cooldown = LIMIT;
	private boolean fx;
	private Emitter spriteEmitter;

	{
		type = Buff.buffType.NEUTRAL;
	}

	@Override
	public boolean act() {
		if (!cells.isEmpty()) {
			if (!cells.contains(target.pos)) {
				int chapter = Math.max(0, (Statistics.deepestFloor - 1) / 5);
				target.damage((chapter + 1) * 3, this);
				if (target instanceof Hero) {
					((Hero) target).interrupt();
				}
			}

			if ((cooldown -= TICK) <= 0) {
				unlock();
			}
		}
		updateEmitter();
		spend(TICK);
		return true;
	}

	private void updateEmitter() {
		if (spriteEmitter == null) return;
		if (!cells.isEmpty() && !cells.contains(target.pos)) {
			if (!spriteEmitter.on) {
				spriteEmitter.pour(FlameParticle.FACTORY(0x2277EE), 0.06f);
			}
		} else {
			spriteEmitter.on = false;
		}
	}

	public void lock(Char caller) {
		//quest bosses are fought on floors that are not boss levels, their arenas must stay open too
		if (Dungeon.bossLevel()
				|| Char.hasProp(caller, Char.Property.BOSS)
				|| BossHealthBar.isAssigned()) return;
		cooldown = LIMIT;
		if (cells.isEmpty()) {
			PathFinder.buildDistanceMap(target.pos, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null), ARENA_SIZE);
			for (int i = 0; i < Dungeon.level.length(); i++) {
				if (PathFinder.distance[i] <= ARENA_SIZE) {
					cells.add(i);
				}
			}
			BuffIndicator.refreshHero();
			showBorders();
		}

		if (!cells.isEmpty() && !cells.contains(caller.pos) && Dungeon.level.distance(target.pos, caller.pos) > ARENA_SIZE) {
			int length = cells.size();
			for (int i : PathFinder.NEIGHBOURS9) {
				int c = caller.pos + i;
				if (Dungeon.level.insideMap(c)) {
					cells.add(c);
				}
			}
			if (length != cells.size()) {
				showBorders();
			}
		}
	}

	public void unlock() {
		if (!cells.isEmpty()) {
			cells.clear();
			BuffIndicator.refreshHero();
			clearBorders();
		}
	}

	private void showBorders() {
		clearBorders();
		if (fx && !cells.isEmpty()) {
			for (Integer cell : cells) {
				for (int i : PathFinder.NEIGHBOURS8) {
					int c = cell + i;
					if (Dungeon.level.insideMap(c) && !cells.contains(c)) {
						emit(c);
					}
				}
			}
		}
	}

	private void emit(int c) {
		if (!Dungeon.level.passable[c] && !Dungeon.level.avoid[c]) return;
		if (emitters.containsKey(c)) return;
		Emitter e = CellEmitter.get(c);
		e.pour(FlameParticle.FACTORY(0x2277EE), 0.02f);
		emitters.put(c, e);
	}

	private void clearBorders() {
		for (Emitter emitter : emitters.values()) {
			emitter.on = false;
		}
		emitters.clear();
	}

	@Override
	public void fx(boolean on) {
		fx = on;
		if (fx) {
			showBorders();
			spriteEmitter = target.sprite.emit(getClass());
			spriteEmitter.autoKill = false;
		} else {
			clearBorders();
			target.sprite.killEmitter(getClass());
			spriteEmitter = null;
		}
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (LIMIT - cooldown) / LIMIT);
	}

	@Override
	public int icon() {
		if (!cells.isEmpty()) {
			return BuffIndicator.LOCKED_FLOOR;
		} else {
			return BuffIndicator.NONE;
		}
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0, 1, 1);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc");
	}

	@Override
	public void onDeath() {
		Dungeon.fail(getClass());
		GLog.n(Messages.get(this, "ondeath"));
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		int[] storedCells = new int[this.cells.size()];
		int i = 0;
		for (Integer cell : this.cells) {
			storedCells[i++] = cell;
		}
		bundle.put(CELLS, storedCells);
		bundle.put(COOLDOWN, cooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		int[] targetCells = bundle.getIntArray(CELLS);
		if (targetCells != null) {
			for (int cell : targetCells) {
				cells.add(cell);
			}
		}
		cooldown = bundle.getFloat(COOLDOWN);
	}
}
