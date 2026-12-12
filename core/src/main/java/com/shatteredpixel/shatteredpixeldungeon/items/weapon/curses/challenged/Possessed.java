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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.HashSet;
import java.util.Set;

public class Possessed extends Weapon.Enchantment {
	private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );
	private static final float BAN_DURATION = 5f;

	private boolean strongHit = false;

	private static float delay( Weapon wep, Char user ) {
		float delay = wep.delayFactor( user );
		if ( wep instanceof SpiritBow ) {
			return delay * Random.chances( 0, 1, 2, 2, 1 ) - 0.01f;
		}
		return delay * Random.chances( 0, 1, 1, 1 ) - 0.01f;
	}

	public static synchronized HeroAction heroAct( Hero user ) {
		if ( user.heroClass == HeroClass.HUNTRESS ) {
			HeroAction action = bowAct( user );
			if ( action != null ) return action;
		}

		Weapon primary = user.belongings.weapon() instanceof Weapon ? (Weapon) user.belongings.weapon() : null;
		Weapon secondary = user.belongings.secondWep() instanceof Weapon ? (Weapon) user.belongings.secondWep() : null;

		boolean primaryPossessed = primary != null && primary.hasEnchant( Possessed.class, user );
		boolean secondaryPossessed = secondary != null && secondary.hasEnchant( Possessed.class, user );

		if ( !primaryPossessed && !secondaryPossessed ) return null;

		Set<Char> primaryTargets = primaryPossessed ? getValidTargetsInFov( user, user::canAttack ) : null;
		Set<Char> secondaryTargets = secondaryPossessed ? getValidTargetsInFov( user, ( ch ) -> secondary.canReach( user, ch.pos ) ) : null;

		// Melee weapon instantly wakes up all enemies in range
		if ( primaryTargets != null ) wakeUpTargets( user, primaryTargets );
		if ( secondaryTargets != null ) wakeUpTargets( user, secondaryTargets );

		if ( user.buff( Delay.class ) != null ) return null;
		if ( user.buff( Ready.class ) == null ) {
			Weapon delayWep = primaryPossessed ? primary : secondary;
			Buff.prolong( user, Delay.class, delay( delayWep, user ) );
			return null;
		}

		if ( primaryTargets != null ) {
			Set<Char> validPrimary = attackableTargets( user, primaryTargets );
			if ( !validPrimary.isEmpty() ) {
				Possessed possessed = getPossessed( primary, user );
				if ( possessed != null ) {
					possessed.strongHit = true;
					Buff.detach( user, Ready.class );
					return new HeroAction.Attack( Random.element( validPrimary ) );
				}
			}
		}

		if ( secondaryTargets != null ) {
			Set<Char> validSecondary = attackableTargets( user, secondaryTargets );
			if ( !validSecondary.isEmpty() ) {
				Possessed possessed = getPossessed( secondary, user );
				if ( possessed != null ) {
					return attackWithSecondWep( user, secondary, possessed, Random.element( validSecondary ) );
				}
			}
		}

		return null;
	}

	private static Set<Char> attackableTargets( Hero user, Set<Char> targets ) {
		HashSet<Char> valid = new HashSet<>();
		for (Char ch : targets) {
			if ( !user.isCharmedBy( ch ) ) {
				valid.add( ch );
			}
		}
		return valid;
	}

	private static Possessed getPossessed( Weapon wep, Hero user ) {
		Possessed possessed = wep.getEnchant( Possessed.class );
		if ( possessed == null ) {
			BodyForm.BodyFormBuff bodyForm = user.buff( BodyForm.BodyFormBuff.class );
			if ( bodyForm != null && bodyForm.enchant() instanceof Possessed ) {
				possessed = (Possessed) bodyForm.enchant();
			}
		}
		return possessed;
	}

	private static HeroAction attackWithSecondWep( Hero user, Weapon secondWep, Possessed possessed, Char target ) {
		possessed.strongHit = true;
		Buff.detach( user, Ready.class );

		Callback doAttack = new Callback() {
			@Override
			public void call() {
				KindOfWeapon prevAbility = user.belongings.abilityWeapon;
				user.belongings.abilityWeapon = secondWep;
				try {
					AttackIndicator.target( target );
					boolean wasEnemy = target.alignment == Char.Alignment.ENEMY
							|| (target instanceof Mimic && target.alignment == Char.Alignment.NEUTRAL);
					boolean hit = user.attack( target );
					Invisibility.dispel();
					if ( hit && user.subClass == HeroSubClass.GLADIATOR && wasEnemy ) {
						Buff.affect( user, Combo.class ).hit( target );
					}
					if ( hit && user.heroClass == HeroClass.DUELIST && wasEnemy ) {
						Buff.affect( user, Sai.ComboStrikeTracker.class ).addHit( target );
					}
					user.spendAndNext( user.attackDelay() );
				} finally {
					possessed.strongHit = false;
					user.belongings.abilityWeapon = prevAbility;
				}
			}
		};

		if ( user.sprite != null ) {
			user.busy();
			user.waitUntilNext = true;
			user.sprite.attack( target.pos, doAttack );
		} else {
			doAttack.call();
		}
		return new HeroAction.Nothing();
	}

	public static synchronized HeroAction bowAct( Hero user ) {
		SpiritBow bow = user.belongings.getItem( SpiritBow.class );
		if ( bow == null || !bow.hasEnchant( Possessed.class, user ) ) return null;
		SpiritBow.SpiritArrow arrow = bow.knockArrow();

		boolean projecting = arrow.hasEffectiveEnchant( Projecting.class, user );
		Set<Char> targets = getValidTargetsInFov( user, ( ch ) -> arrow.targetValid( user, ch.pos, projecting ) );

		if ( user.buff( BowDelay.class ) != null ) return null;
		if ( user.buff( BowReady.class ) == null ) {
			Buff.prolong( user, BowDelay.class, delay( bow, user ) );
			// Bow only wakes up enemies when preparing
			wakeUpTargets( user, targets );
			return null;
		}

		if ( targets.isEmpty() ) return null;

		Possessed possessed = getPossessed( bow, user );
		if ( possessed == null ) return null;
		possessed.strongHit = true;
		Buff.detach( user, BowReady.class );

		user.waitUntilNext = true;
		arrow.cast( user, Random.element( targets ).pos );
		return new HeroAction.Nothing();
	}

	public static void wakeUpTargets( Hero user, Set<Char> targets ) {
		if ( targets.isEmpty() ) return;
		boolean wokeUp = false;
		for (Char target : targets) {
			if ( !(target instanceof Mob) || ((Mob) target).state != ((Mob) target).SLEEPING ) continue;
			((Mob) target).beckon( user.pos );
			wokeUp = true;
		}
		if ( !wokeUp ) return;
		Sample.INSTANCE.play( Assets.Sounds.MIMIC );
		Invisibility.dispel();
		GLog.n( Messages.get( Annoying.class, "msg_" + (Random.Int( 5 ) + 1) ) );
		user.sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.3f, 1 );
	}

	@Override
	public boolean curse() {
		return true;
	}

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		if ( attacker instanceof Hero ) {
			if ( strongHit ) {
				strongHit = false;
				return damage * 2;
			} else {
				if ( weapon instanceof SpiritBow ) {
					Buff.prolong( attacker, BowDelay.class, BAN_DURATION );
				} else {
					Buff.prolong( attacker, Delay.class, BAN_DURATION );
				}
				return 0;
			}
		} else {
			if ( attacker.buff( Ready.class ) != null ) return damage * 2;
			if ( attacker.buff( Delay.class ) == null )
				Buff.prolong( attacker, Delay.class, delay( weapon, attacker ) );
			return 0;
		}
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}

	public static class Delay extends FlavourBuff {
		{
			// Act before hero
			actPriority = HERO_PRIO + 1;
		}

		@Override
		public boolean act() {
			Buff.prolong( target, Ready.class, 2f );
			return super.act();
		}
	}

	public static class BowDelay extends FlavourBuff {
		{
			// Act before hero
			actPriority = HERO_PRIO + 1;
		}

		@Override
		public boolean act() {
			Buff.prolong( target, BowReady.class, 2f );
			return super.act();
		}
	}

	public static class Ready extends FlavourBuff {
	}

	public static class BowReady extends FlavourBuff {
	}
}
