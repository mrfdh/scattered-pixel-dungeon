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

package com.shatteredpixel.shatteredpixeldungeon.mechanics;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

class PreciseBallistica extends Ballistica {

	private int stepA;
	private int stepB;
	private int dA;
	private int dB;

	private boolean hit;

	public PreciseBallistica(int from, int to, int params) {
		this(from, to, params, Dungeon.level);
	}

	public PreciseBallistica(int from, int to, int params, Level level) {
		super(from, to, params, level);
	}

	@Override
	protected void build(int from, int to, boolean stopTarget, boolean stopChars, boolean stopTerrain, boolean ignoreSoftSolid) {
		cast(from, to, stopTarget, stopChars, stopTerrain, ignoreSoftSolid);

		if (Challenges.SNIPER_TRAINING.enabled()) {
			int index = path.indexOf(to);
			for (int i = 0; i < PathFinder.NEIGHBOURS4.length && (index < 0 || index > dist); i++) {
				int targ = from + PathFinder.NEIGHBOURS4[i];
				if (!level.insideMap(targ) || !level.adjacent(from, targ)) continue;
				if (stopTerrain && level.solid[targ] && !(ignoreSoftSolid && soft(targ))) continue;
				sourcePos = targ;
				cast(targ, to, stopTarget, stopChars, stopTerrain, ignoreSoftSolid);
				index = path.indexOf(to);
			}
			if (index < 0 || index > dist) {
				sourcePos = from;
				cast(from, to, stopTarget, stopChars, stopTerrain, ignoreSoftSolid);
			} else if (sourcePos != from) {
				path.add(0, from);
				dist++;
				sourcePos = from;
			}
		}
	}

	protected void cast(int from, int to, boolean stopTarget, boolean stopChars, boolean stopTerrain, boolean ignoreSoftSolid) {

		int w = level.width();

		int x0 = from % w;
		int x1 = to % w;
		int y0 = from / w;
		int y1 = to / w;

		int dx = x1 - x0;
		int dy = y1 - y0;

		int stepX = dx > 0 ? +1 : -1;
		int stepY = dy > 0 ? +1 : -1;

		dx = Math.abs(dx);
		dy = Math.abs(dy);

		if (dx > dy) {

			stepA = stepX;
			stepB = stepY * w;
			dA = dx;
			dB = dy;

		} else {

			stepA = stepY * w;
			stepB = stepX;
			dA = dy;
			dB = dx;

		}

		int cell = calc(from, to, stopTarget, stopChars, stopTerrain, ignoreSoftSolid, dA / 2);

		if (!hit) {
			ArrayList<Integer> oldPath = new ArrayList<>(path);
			int oldDist = dist;
			for (int err = 0; err <= dA; err++) {
				int calc = calc(from, to, stopTarget, stopChars, stopTerrain, ignoreSoftSolid, err);
				if (hit) {
					cell = calc;
					break;
				}
			}
			if (!hit) {
				path = oldPath;
				dist = oldDist;
			}
		}

		collisionPos = cell;
	}

	private int calc(int from, int to, boolean stopTarget, boolean stopChars, boolean stopTerrain, boolean ignoreSoftSolid, int err) {

		hit = false;
		dist = 0;
		path.clear();
		path.add(from);

		boolean collided = false;
		if (from == to) {
			hit = true;
			if (stopTarget) {
				collided = true;
			}
		}

		int cell = from;

		while (level.insideMap(cell)) {

			cell += stepA;

			err += dB;

			if (err >= dA) {
				err = err - dA;
				cell = cell + stepB;
			}

			if (!level.insideMap(cell)) {
				break;
			}

			path.add(cell);

			if (!collided) {
				if (stopTerrain && !soft(cell) && Actor.findChar(cell) == null) {
					collided = true;
				} else {

					dist++;

					if (cell == to) {
						hit = true;
						if (stopTarget) {
							collided = true;
						}
					}

					if ((stopTerrain && level.solid[cell]) && !(ignoreSoftSolid && soft(cell))) {
						collided = true;
					} else if (cell != from && stopChars && Actor.findChar(cell) != null) {
						collided = true;
					}
				}
			}
		}

		return path.get(dist);
	}

	private boolean soft(int cell) {
		return level.avoid[cell] || level.passable[cell];
	}
}
