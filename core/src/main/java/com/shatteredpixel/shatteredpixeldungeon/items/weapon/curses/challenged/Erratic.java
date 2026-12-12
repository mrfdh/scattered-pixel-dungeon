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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.challenged;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Misc;
import com.watabou.utils.Random;

public class Erratic extends Weapon.Enchantment {
	private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );

	@Override
	public boolean curse() {
		return true;
	}

	private static float delay( int targets, boolean missile ) {
		if ( targets == 0 ) return 1f;
		if ( targets == 1 ) return 1.25f;
		if ( missile ) {
			return 1 - Math.min( targets - 1, 3 ) * 1f / 6;
		} else {
			return 1 - Math.min( targets - 1, 3 ) * 1f / 4;
		}
	}

	public static float delayMultiplier( Char owner, Weapon wep ) {
		if ( wep.hasEnchant( Erratic.class, owner ) ) {
			return delay( getValidTargetsInFov( owner, wep ).size(), false );
		}
		return 1f;
	}

	public static float missileDelayMultiplier( Char owner, MissileWeapon wep ) {
		boolean projecting = wep.hasEffectiveEnchant( Projecting.class, owner );
		if ( wep.hasEffectiveEnchant( Erratic.class, owner ) ) {
			return delay( getValidTargetsInFov( owner, ( ch ) -> wep.targetValid( owner, ch.pos, projecting ) ).size(), true );
		}
		return 1f;
	}

	public static Char switchEnemy( Hero owner, Char curTarget ) {
		if ( RingOfForce.fightingUnarmed( owner ) && !RingOfForce.unarmedGetsWeaponEnchantment( owner ) ) {
			if ( owner.buff( MagicImmune.class ) == null ) {
				BodyForm.BodyFormBuff bodyForm = owner.buff( BodyForm.BodyFormBuff.class );
				if ( bodyForm != null && bodyForm.enchant() instanceof Erratic ) {
					return Misc.or( Random.element( getValidTargetsInFov( owner, owner::canAttack ) ), curTarget );
				}
			}
			return curTarget;
		}
		KindOfWeapon attacking = owner.belongings.attackingWeapon();
		if ( !(attacking instanceof Weapon) ||
				attacking instanceof MissileWeapon ||
				!((Weapon) attacking).hasEnchant( Erratic.class, owner ) )
			return curTarget;
		Weapon wep = (Weapon) attacking;
		return Misc.or( Random.element( getValidTargetsInFov( owner, wep ) ), curTarget );
	}

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		// Look at hero.actAttack or MissileWeapon.throwPos
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}
}
