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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Agnosia;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Arrowhead;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ascension;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AttackAmplificationBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DamageAmplificationBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.KothBanned;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Legion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevengeFury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevengeRage;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RoomSeal;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SavingSlumber;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Stacking;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Tumblered;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfLullaby;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.killers.SharedPain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.ColorMath;
import com.watabou.utils.GameMath;
import com.watabou.utils.Random;

import java.util.HashSet;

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

	/**
	 * AGNOSIA / ARROWHEAD: attach passive challenge buffs once per mob lifecycle.
	 */
	public static void applyChallenges( Mob mob ) {
		if ( mob.adjusted ) return;
		mob.adjusted = true;
		if ( Challenges.AGNOSIA.enabled() ) {
			Buff.affect( mob, Agnosia.class );
		}
		if ( Challenges.ARROWHEAD.enabled() ) {
			Buff.affect( mob, Arrowhead.MobArrowhead.class );
		}
	}

	/**
	 * STACKING / ROOM_LOCK: post-act triggers when a mob is focusing the hero.
	 */
	public static void onAfterMobAct( Mob mob ) {
		if ( mob.focusingHero() ) {
			Stacking stack = mob.buff( Stacking.class );
			if ( stack != null ) stack.proc();
			if ( Challenges.ROOM_LOCK.enabled()
					&& mob.alignment == Char.Alignment.ENEMY
					&& Dungeon.hero != null ) {
				Buff.affect( Dungeon.hero, RoomSeal.class ).lock( mob );
			}
		}
	}

	/**
	 * KING_OF_A_HILL: stop infighting and re-evaluate target when the hero enters FOV.
	 */
	public static boolean shouldDropKothTarget( Mob mob, Char enemy ) {
		if ( !Challenges.KING_OF_A_HILL.enabled() ) return false;
		if ( Dungeon.hero == null || mob.fieldOfView == null ) return false;
		return mob.alignment == Char.Alignment.ENEMY
				&& enemy != null
				&& enemy.alignment == mob.alignment
				&& mob.buff( Amok.class ) == null
				&& mob.fieldOfView[Dungeon.hero.pos]
				&& Dungeon.hero.invisible <= 0;
	}

	/**
	 * KING_OF_A_HILL: if an enemy mob sees neither the hero nor allies, allow it to target other enemies.
	 */
	public static void addKothTargets( Mob mob, HashSet<Char> enemies ) {
		if ( !Challenges.KING_OF_A_HILL.enabled() ) return;
		if ( mob.buff( KothBanned.class ) != null ) return;
		if ( !ChampionEnemy.canBeChampion( mob ) ) return;
		if ( Dungeon.level == null || mob.fieldOfView == null ) return;

		for (Mob other : Dungeon.level.mobs) {
			if ( other == mob || !other.isAlive() || other.invisible > 0 ) continue;
			if ( other.alignment != Char.Alignment.ENEMY ) continue;
			if ( other.pos < 0 || other.pos >= mob.fieldOfView.length || !mob.fieldOfView[other.pos] ) continue;
			if ( other.buff( KothBanned.class ) != null ) continue;
			if ( !ChampionEnemy.canBeChampion( other ) ) continue;
			enemies.add( other );
		}
	}

	/**
	 * KING_OF_A_HILL / HAIL_TO_THE_KING: reward a mob that kills another mob with its titles + a new title + full heal.
	 */
	public static void onMobAttackHit( Mob attacker, Char enemy, HashSet<ChampionEnemy> victimChampions ) {
		if ( enemy == null || enemy.isAlive() ) return;
		if ( !Challenges.KING_OF_A_HILL.enabled() ) return;
		if ( !(enemy instanceof Mob) ) return;
		if ( enemy.buff( KothBanned.class ) != null || attacker.buff( KothBanned.class ) != null ) return;
		if ( attacker.alignment != Char.Alignment.ENEMY || attacker.buff( Corruption.class ) != null ) return;
		if ( !ChampionEnemy.canBeChampion( attacker ) ) return;

		attacker.kills++;
		if ( victimChampions != null ) {
			for (ChampionEnemy buff : victimChampions) {
				if ( !ChampionEnemy.bannedFromKoth( buff.getClass() ) ) {
					ChampionEnemy b = Buff.append( attacker, buff.getClass() );
					if ( b instanceof ChampionEnemy.EliteChampion ) {
						((ChampionEnemy.EliteChampion) b).guardiansCooldown = ChampionEnemy.EliteChampion.GUARDS_SUMMON_COOLDOWN;
					}
				}
			}
		}

		if ( Dungeon.extraData.kingOfAHillChampionsDeck == null || Dungeon.extraData.hailToTheKingChampions == null ) {
			Dungeon.extraData.init();
		}
		Class<? extends ChampionEnemy> toAdd;
		do {
			if ( Challenges.HAIL_TO_THE_KING.enabled() && attacker.kills % ChampionEnemy.KILLS_TO_ELITE == 0 ) {
				toAdd = Dungeon.extraData.hailToTheKingChampions.get();
			} else {
				toAdd = Dungeon.extraData.kingOfAHillChampionsDeck.get();
			}
		} while ( ChampionEnemy.bannedFromKoth( toAdd ) );

		ChampionEnemy b = Buff.append( attacker, toAdd );
		if ( b instanceof ChampionEnemy.EliteChampion ) {
			((ChampionEnemy.EliteChampion) b).guardiansCooldown = ChampionEnemy.EliteChampion.GUARDS_SUMMON_COOLDOWN;
		}
		PotionOfHealing.cure( attacker );
		attacker.HP = attacker.HT;
		if ( Dungeon.level != null && Dungeon.level.heroFOV[attacker.pos] ) {
			CellEmitter.get( attacker.pos ).start( Speck.factory( Speck.LIGHT ), 0.2f, 3 );
		}
	}

	/**
	 * SHARED_PAIN: distribute half of incoming damage across all eligible chars on the floor.
	 */
	public static int onMobDamage( Mob mob, int dmg, Object src ) {
		if ( Challenges.SHARED_PAIN.enabled()
				&& src != SharedPain.INSTANCE
				&& dmg > 0
				&& !(mob instanceof NPC)
				&& !Char.hasProp( mob, Char.Property.OBJECT )
				&& !mob.isInvulnerable( src.getClass() )
				&& Dungeon.level != null ) {
			dmg = Challenges.distributeDamage( mob, new HashSet<>( Dungeon.level.mobs ), dmg );
		}
		return dmg;
	}

	/**
	 * MANIFESTING_MYRIADS: killing enemy mobs delays the next Legion wave.
	 */
	public static void onEnemyMobDestroyed( Mob mob ) {
		if ( Challenges.MANIFESTING_MYRIADS.enabled() && Dungeon.hero != null ) {
			Legion legion = Dungeon.hero.buff( Legion.class );
			if ( legion != null ) {
				legion.consumeDeath();
			}
		}
	}

	/**
	 * MIRROR_OF_RAGE / ECTOPLASM: chance to spawn a MirrorWraith at the dying mob's position.
	 */
	public static void onMobDestroy( Mob mob ) {
		if ( !Challenges.MIRROR_OF_RAGE.enabled() ) return;
		if ( Dungeon.level == null || Dungeon.hero == null || !Dungeon.hero.isAlive() ) return;
		if ( mob.canAscend() && Random.Int( Challenges.SPIRITUAL_CONNECTION.enabled() ? 2 : 3 ) == 0 ) {
			if ( MirrorWraith.spawnAt( mob.pos, mob.OVERKILL ) != null ) {
				Sample.INSTANCE.play( Assets.Sounds.CURSED );
			}
		}
	}

	/**
	 * ARROWHEAD + fake-death buff procs + TUMBLER / SAVING_GRACE + REBIRTH / ASCENSION.
	 * @return true if the mob survived death (caller should abort {@link Mob#die}).
	 */
	public static boolean onBeforeMobDie( Mob mob, Object cause ) {
		// Arrowhead stacks are added even if mob survives via Tumbler
		if ( Challenges.ARROWHEAD.enabled()
				&& mob.alignment == Char.Alignment.ENEMY
				&& Dungeon.hero != null
				&& Dungeon.hero.isAlive() ) {
			Buff.affect( Dungeon.hero, Arrowhead.class ).addStack();
		}

		for (Buff buff : mob.buffs().toArray( new Buff[0] )) {
			buff.onDeathProc( cause, true );
		}

		if ( cause != Chasm.class
				&& Challenges.TUMBLER.enabled()
				&& !Dungeon.bossLevel()
				&& mob.alignment == Char.Alignment.ENEMY
				&& !(mob instanceof NPC)
				&& !(mob instanceof MirrorWraith)
				&& mob.buff( Tumblered.class ) == null
				&& !Char.hasProp( mob, Char.Property.IMMOVABLE )
				&& !Char.hasProp( mob, Char.Property.BOSS )
				&& !Char.hasProp( mob, Char.Property.STATIC )
				&& !Char.hasProp( mob, Char.Property.OBJECT ) ) {
			PotionOfHealing.cure( mob );
			Buff.detachMany( mob, Paralysis.class, Corruption.class, Doom.class );
			Buff.affect( mob, Tumblered.class );
			mob.HP = 1;
			int oldPos = mob.pos;

			ScrollOfTeleportation.teleportChar( mob );
			CellEmitter.get( oldPos ).burst( SmokeParticle.FACTORY, 5 );
			if ( mob.fieldOfView == null || mob.fieldOfView.length != Dungeon.level.length() ) {
				mob.fieldOfView = new boolean[Dungeon.level.length()];
			}
			Dungeon.level.updateFieldOfView( mob, mob.fieldOfView );

			mob.state = mob.SLEEPING;
			Buff.affect( mob, Barrier.class ).setShield( Math.max( 1, mob.HT / 3 ) );

			if ( Challenges.SAVING_GRACE.enabled() ) {
				if ( Challenges.INSOMNIA.enabled() ) {
					mob.HP = mob.HT;
				} else {
					Buff.affect( mob, SavingSlumber.class );
				}

				for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
					if ( m == mob || !m.isAlive() || m.invisible > 0 ) continue;
					if ( m instanceof NPC || m.alignment == Char.Alignment.ALLY ) continue;
					if ( m.buff( SavingSlumber.class ) != null ) continue;
					if ( m.pos >= 0 && m.pos < mob.fieldOfView.length && mob.fieldOfView[m.pos] ) {
						m.beckon( oldPos );
					}
				}
			}
			return true;
		}
		if ( tryAscend( mob, cause ) ) {
			return true;
		}
		return false;
	}

	/**
	 * REBIRTH / ASCENSION (and {@link Ascension.ForcedAscension}): chance for a dying mob
	 * to resurrect with doubled HP and permanent buffs (up to 1x for REBIRTH, 6x for ASCENSION).
	 * @return true if the mob ascended and survived death.
	 */
	public static boolean tryAscend( Mob mob, Object cause ) {
		if ( cause == Chasm.class ) return false;
		int maxAsc = Challenges.maxAscension( mob );
		if ( maxAsc <= 0 ) return false;

		Ascension existing = mob.buff( Ascension.class );
		int currentLevel = existing == null ? 0 : existing.level;
		if ( currentLevel >= maxAsc ) return false;

		if ( !mob.canAscend() ) return false;

		if ( Random.Float() < Challenges.ascendingChance( mob ) ) {
			Ascension buff = existing != null ? existing : Buff.affect( mob, Ascension.class );
			if ( buff == null ) return false;

			buff.level++;
			mob.HT *= 2;
			mob.HP = mob.HT;

			PotionOfHealing.cure( mob );
			Buff.detachMany( mob, Paralysis.class, Corruption.class, Doom.class, Tumblered.class );
			if ( buff.level == 5 ) {
				Buff.affect( mob, Ascension.ForcedAscension.class, 2f );
			}

			float mult = 1f * buff.level / maxAsc;
			int raysColor = ColorMath.interpolate( 0xFFFF66, 0xFF0000, mult );
			if ( maxAsc == 1 ) raysColor = 0xFFFF66;

			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP, 2, 1f );
			PixelScene.shake( 2 * mult, 2f * (1 + mult) );

			if ( buff.level < 6 ) {
				if ( mob.sprite != null ) {
					new Flare( 8, 32 ).color( raysColor, true ).show( mob.sprite, 2f * (1 + mult) );
				}
				if ( Dungeon.level != null && mob.pos >= 0 && mob.pos < Dungeon.level.length() ) {
					CellEmitter.get( mob.pos ).start( Speck.factory( Speck.LIGHT ), 0.2f, 3 );
				}
			} else {
				if ( mob.sprite != null ) {
					new Flare( 8, 64 ).color( 0xFF0000, false ).show( mob.sprite, 4f );
				}
				if ( Dungeon.level != null && mob.pos >= 0 && mob.pos < Dungeon.level.length() ) {
					CellEmitter.get( mob.pos ).start( Speck.factory( Speck.RED_LIGHT ), 0.2f, 9 );
				}
				GLog.n( Messages.get( Mob.class, "immortality", mob.name() ) );
			}
			return true;
		}
		return false;
	}

	/**
	 * AGNOSIA / CRAB_RAVE / ASCENSION: format a mob's displayed name.
	 */
	public static String formatName( Mob mob, String baseName ) {
		String name = baseName;
		if ( Challenges.AGNOSIA.enabled() ) {
			name = Challenges.CRAB_RAVE.enabled()
					? Messages.get( Mob.class, "name_rave" )
					: Messages.get( Mob.class, "name_unknown" );
		}
		Ascension asc = mob.buff( Ascension.class );
		if ( asc != null && asc.level > 0 ) {
			int lvl = (int) GameMath.gate( 1, asc.level, 6 );
			return Messages.get( Mob.class, "ascended" + lvl, name );
		}
		return name;
	}

	/**
	 * Whether a mob is eligible for Mirror of Rage and Rebirth/Ascension.
	 */
	public static boolean canAscend( Mob mob ) {
		if ( mob instanceof Mimic || mob instanceof Feint.AfterImage ) return false;
		if ( Char.hasProp( mob, Char.Property.BOSS )
				|| Char.hasProp( mob, Char.Property.MINIBOSS )
				|| Char.hasProp( mob, Char.Property.BOSS_MINION )
				|| Char.hasProp( mob, Char.Property.SUMMONED )
				|| Char.hasProp( mob, Char.Property.OBJECT )
				|| Char.hasProp( mob, Char.Property.STATIC ) ) {
			return false;
		}
		if ( mob.buff( Ascension.BannedAscension.class ) != null ) return false;
		return mob.buff( ChampionEnemy.Restoring.class ) == null;
	}

	/**
	 * AGNOSIA / CRAB_RAVE / BIOCHIP: build inspection info without mutating the gameplay RNG stream.
	 */
	public static String buildInfo( Mob mob ) {
		String baseDesc;
		if ( Challenges.AGNOSIA.enabled() ) {
			baseDesc = Challenges.CRAB_RAVE.enabled()
					? Messages.get( Mob.class, "desc_rave" )
					: Messages.get( Mob.class, "desc_unknown" );
		} else {
			baseDesc = mob.description();
		}

		Ascension asc = mob.buff( Ascension.class );
		if ( asc != null && asc.level > 0 ) {
			int lvl = (int) GameMath.gate( 1, asc.level, 6 );
			baseDesc = Messages.get( Mob.class, "ascended" + lvl + "_desc", baseDesc );
		}

		StringBuilder desc = new StringBuilder( baseDesc );

		if ( Challenges.BIOCHIP.enabled() ) {
			boolean hideDistinct = Challenges.AGNOSIA.enabled();

			desc.append( "\n" );

			if ( !hideDistinct ) {
				desc.append( "\n" ).append( Messages.get( Mob.class, "stats",
						mob.HP, mob.HT, mob.attackSkill( Dungeon.hero ), mob.defenseSkill ) );
			}

			float dmgMult = DamageAmplificationBuff.totalMultiplier( mob, null );
			if ( dmgMult != 1f ) {
				desc.append( "\n" ).append( Messages.get( Mob.class, "stats_dmg", dmgMult ) );
			}

			int dmg = 0;
			int tries = 1000;
			Random.pushGenerator();
			try {
				for (int i = 0; i < tries; i++) {
					dmg += mob.damageRoll();
				}
			} finally {
				Random.popGenerator();
			}
			if ( !hideDistinct ) {
				desc.append( "\n" ).append( Messages.get( Mob.class, "stats_avg_atk", dmg / tries ) );
			}
			desc.append( "\n" ).append( Messages.get( Mob.class, "stats_atk",
					AttackAmplificationBuff.damageFormula( mob.buffs() ),
					hideDistinct ? "???" : AttackAmplificationBuff.damageFactor( dmg / tries, mob.buffs() ) ) );
		}

		for (Buff b : mob.buffs( ChampionEnemy.class )) {
			desc.append( "\n\n_" ).append( Messages.titleCase( b.name() ) ).append( "_\n" ).append( b.desc() );
		}

		return desc.toString();
	}

	/**
	 * INSOMNIA: Scroll of Lullaby fails to put anyone to sleep.
	 * @return true if INSOMNIA blocked the scroll.
	 */
	public static boolean blockLullaby( ScrollOfLullaby scroll ) {
		if ( !Challenges.INSOMNIA.enabled() ) return false;
		GLog.i( Messages.get( CursedWand.class, "nothing" ) );
		scroll.identify();
		return true;
	}
}
