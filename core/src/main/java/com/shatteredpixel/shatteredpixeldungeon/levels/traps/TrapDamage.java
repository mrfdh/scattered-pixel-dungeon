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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;

//Mod: the "Trap damage" gameplay setting, only affects damage to the hero.
// REDUCED only changes direct hits. NONE also stops everything a trap leaves behind: blobs it made (tracked
// per cell, see Blob.trapMade), damaging debuffs, knockback and falling. Harmless effects (paralysis, cripple,
// blindness, ...) and mobs summoned by traps are unchanged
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

	//above 0 while resolving something caused by a trap which isn't its direct hit
	private static int aftermaths = 0;

	//blobs seeded, debuffs applied and damage dealt in here count as made by a trap, but not as its direct hit
	public static void runAsAftermath( Runnable effect ){
		aftermaths++;
		try {
			effect.run();
		} finally {
			aftermaths--;
		}
	}

	//for effects which are only sometimes made by a trap
	public static void runAsAftermath( boolean fromTrap, Runnable effect ){
		if (fromTrap)   runAsAftermath( effect );
		else            effect.run();
	}

	//whether something caused by a trap is being resolved right now
	public static boolean inTrapEffect(){
		return trapHits > 0 || aftermaths > 0;
	}

	//debuffs which do nothing but deal damage (or burn items, for burning)
	private static boolean isDamaging( Class<?> buff ){
		return buff == Burning.class
				|| buff == Poison.class
				|| buff == Bleeding.class
				|| buff == Corrosion.class
				|| buff == Ooze.class;
	}

	//whether a debuff must not be applied (or refreshed), as a trap is causing it
	public static boolean blocks( Char target, Class<?> buff ){
		return inTrapEffect() && isDamaging( buff )
				&& target == Dungeon.hero && SPDSettings.trapDamage() == NONE;
	}

	public static boolean isTrapSource( Object src ){
		return trapHits > 0
				|| src instanceof Trap
				|| (src instanceof Bomb && ((Bomb) src).fromTrap);
	}

	//whether the setting changes anything about this direct damage
	public static boolean limits( Char target, Object src ){
		return target == Dungeon.hero && SPDSettings.trapDamage() != NORMAL && isTrapSource( src );
	}

	public static boolean negates( Char target, Object src ){
		return target == Dungeon.hero && SPDSettings.trapDamage() == NONE
				&& (inTrapEffect() || isTrapSource( src ));
	}

	//dmg must be the final amount, after all amplification, but before shielding
	public static int adjust( int dmg, Char target, Object src ){
		if (dmg <= 0) return dmg;
		if (negates( target, src )) return 0;
		if (!limits( target, src )) return dmg;

		int reduced = Math.max( 1, Math.round( dmg / 2f ) );
		return Math.max( 0, Math.min( reduced, target.HP + target.shielding() - 1 ) );
	}
}
