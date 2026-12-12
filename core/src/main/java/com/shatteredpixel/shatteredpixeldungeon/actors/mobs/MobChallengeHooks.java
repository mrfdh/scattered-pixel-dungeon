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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevengeFury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevengeRage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;

/**
 * Challenge hooks extracted from hotspot classes ({@link Char}, {@link Mob}, etc.).
 */
public final class MobChallengeHooks {

	private MobChallengeHooks() {
	}

	/**
	 * REVENGE / REVENGE_FURY: when a non-allied character dies from damage, buff nearby enemy mobs in its FOV.
	 */
	public static void onCharDeathRevenge( Char dead ) {
		if ( !Challenges.REVENGE.enabled() ) return;
		boolean fury = Challenges.REVENGE_FURY.enabled();
		if ( dead.OVERKILL <= 0 && !fury ) return;
		if ( dead.alignment == Char.Alignment.ALLY || dead instanceof NPC ) return;
		if ( Char.hasProp( dead, Char.Property.OBJECT ) ) return;
		if ( Dungeon.level == null ) return;

		if ( dead.fieldOfView == null || dead.fieldOfView.length != Dungeon.level.length() ) {
			dead.fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( dead, dead.fieldOfView );

		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if ( mob == dead || !mob.isAlive() || mob.invisible > 0 ) continue;
			if ( mob instanceof NPC || mob.alignment == Char.Alignment.ALLY ) continue;
			if ( Char.hasProp( mob, Char.Property.OBJECT ) || Char.hasProp( mob, Char.Property.STATIC ) ) continue;
			if ( mob.pos < 0 || mob.pos >= dead.fieldOfView.length || !dead.fieldOfView[mob.pos] ) continue;

			if ( dead.OVERKILL > 0 ) {
				Buff.affect( mob, RevengeRage.class ).add( dead.OVERKILL );
			}
			if ( fury ) {
				Buff.append( mob, RevengeFury.class, 10f );
			}
			if ( mob.sprite != null ) {
				mob.sprite.emitter().start( Speck.factory( Speck.UP ), 0.2f, 3 );
			}
		}
	}
}
