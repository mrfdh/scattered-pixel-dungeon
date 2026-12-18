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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;

//Mod: the "Trap damage" gameplay setting. Only affects direct damage from traps to the hero,
// lingering effects (blobs, debuffs, knockback, falling) are unchanged
public class TrapDamage {

	public static final int NORMAL  = 0;
	public static final int REDUCED = 1; //halved, and can't kill
	public static final int NONE    = 2;

	//above 0 while resolving a trap's hit whose damage sources aren't the trap itself
	private static int trapHits = 0;

	//for trap damage which is dealt with some other source, e.g. cursed wand effects
	public static void runAsTrapHit( Runnable hit ){
		trapHits++;
		try {
			hit.run();
		} finally {
			trapHits--;
		}
	}

	public static boolean isTrapSource( Object src ){
		return trapHits > 0
				|| src instanceof Trap
				|| (src instanceof Bomb && ((Bomb) src).fromTrap);
	}

	//whether the setting changes anything about this damage
	public static boolean limits( Char target, Object src ){
		return target == Dungeon.hero && SPDSettings.trapDamage() != NORMAL && isTrapSource( src );
	}

	public static boolean negates( Char target, Object src ){
		return limits( target, src ) && SPDSettings.trapDamage() == NONE;
	}

	//dmg must be the final amount, after all amplification, but before shielding
	public static int adjust( int dmg, Char target, Object src ){
		if (dmg <= 0 || !limits( target, src )) return dmg;
		if (SPDSettings.trapDamage() == NONE) return 0;

		int reduced = Math.max( 1, Math.round( dmg / 2f ) );
		return Math.max( 0, Math.min( reduced, target.HP + target.shielding() - 1 ) );
	}
}
