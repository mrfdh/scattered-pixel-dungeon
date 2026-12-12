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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

public interface DamageAmplificationBuff {
	float damageMultiplier( Object source );

	static int apply( Char target, int dmg, Object source, boolean capAtOne ) {
		if (dmg <= 0) return dmg;
		float adjusted = dmg;
		boolean hasChamp = false;
		for (Buff buff : target.buffs()) {
			if (buff instanceof DamageAmplificationBuff && !target.isImmune(buff.getClass())) {
				if (buff instanceof ChampionEnemy) {
					hasChamp = true;
				} else {
					adjusted *= ((DamageAmplificationBuff) buff).damageMultiplier(source);
				}
			}
		}
		int result = Math.round(adjusted);
		if (hasChamp) {
			//we ceil champion damage multipliers specifically to favor the player vs. champ dmg reduction
			// most important vs. giant champions in the earlygame
			for (ChampionEnemy buff : target.buffs(ChampionEnemy.class)) {
				if (!target.isImmune(buff.getClass())) {
					result = (int) Math.ceil(result * buff.damageMultiplier(source));
				}
			}
		}
		if (capAtOne) result = Math.max(result, 1);
		return result;
	}

	static float totalMultiplier( Char target, Object source ) {
		float mult = 1f;
		for (Buff buff : target.buffs()) {
			if (buff instanceof DamageAmplificationBuff && !target.isImmune(buff.getClass())) {
				mult *= ((DamageAmplificationBuff) buff).damageMultiplier(source);
			}
		}
		return mult;
	}
}
