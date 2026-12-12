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
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;

/**
 * Central attack-path hooks for TCPD challenged weapon curses (CURSE_ENCHANT),
 * ensuring upstream-new attack paths (Duelist weapon abilities, Champion secondWep,
 * Cleric Smite, Brawler's Stance, Flail/Crossbow abilities) obey curse rules.
 */
public final class ChallengedCurseHooks {

	private ChallengedCurseHooks() {
	}

	@FunctionalInterface
	public interface HeroAttackFn {
		boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti );
	}

	private static int heroAttackDepth = 0;

	public static boolean heroAttack( Hero hero, Char enemy, float dmgMulti, float dmgBonus, float accMulti, HeroAttackFn superAttack ) {
		// Normal melee attacks already switched target in Hero.actAttack() before sprite.attack().
		// Nested attacks from procs (Catastrophic, Sawing, Wide) should not re-roll Erratic.
		if (heroAttackDepth == 0 && enemy != hero.attackTarget()) {
			enemy = Erratic.switchEnemy( hero, enemy );
		}
		heroAttackDepth++;
		try {
			return superAttack.attack( enemy, dmgMulti, dmgBonus, accMulti );
		} finally {
			heroAttackDepth--;
		}
	}

	public static int attackSkill( Hero hero, KindOfWeapon wep, int skill ) {
		if (hasBetterWayward( hero, wep )) {
			// Preserve Sniper's damage-augmented special shot, which bypassed Weapon.accuracyFactor in TCPD.
			if (wep instanceof SpiritBow.SpiritArrow && skill >= Char.INFINITE_ACCURACY) {
				return skill;
			}
			return 0;
		}
		return skill;
	}

	private static boolean hasBetterWayward( Hero hero, KindOfWeapon wep ) {
		if (hero.buff( MagicImmune.class ) != null) {
			return false;
		}
		boolean unarmed = RingOfForce.fightingUnarmed( hero );
		if (!unarmed || RingOfForce.unarmedGetsWeaponEnchantment( hero )) {
			if (wep instanceof Weapon && ((Weapon) wep).hasEnchant( BetterWayward.class, hero )) {
				return true;
			}
		}
		if (unarmed && !RingOfForce.unarmedGetsWeaponEnchantment( hero )) {
			BodyForm.BodyFormBuff bodyForm = hero.buff( BodyForm.BodyFormBuff.class );
			if (bodyForm != null && bodyForm.enchant() instanceof BetterWayward) {
				return true;
			}
		}
		return false;
	}
}
