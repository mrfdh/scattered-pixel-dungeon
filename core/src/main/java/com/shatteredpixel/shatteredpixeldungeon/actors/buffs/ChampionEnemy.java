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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FungalSpinner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ISwarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.Deck;
import com.watabou.noosa.Image;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;

//TODO(tcpd-port T2.3/T3.C): implement DamageAmplificationBuff and AttackAmplificationBuff once T2.3 ports them
public abstract class ChampionEnemy extends Buff {

	public static final int KILLS_TO_ELITE = 3;

	/**
	 * The three TCPD regular champion types beyond upstream's original six.
	 * Used by {@link Challenges#CHAMPION_ENEMIES} to append their descriptions to upstream's string.
	 */
	@SuppressWarnings("unchecked")
	public static final Class<? extends ChampionEnemy>[] EXTRA_NORMAL_CHAMPIONS = new Class[]{
			Flowing.class,
			Stone.class,
			Assassin.class
	};

	{
		type = buffType.POSITIVE;
		revivePersists = true;
	}

	{
		immunities.add( AllyBuff.class );
	}

	protected int color;
	protected int rays = 5;

	public static String description( Class<? extends ChampionEnemy> cl ) {
		String desc = Messages.get( cl, "cdesc" );
		if ( desc.equals( Messages.NO_TEXT_FOUND ) ) desc = Messages.get( cl, "desc" );
		return String.format( "_%s (%s):_ %s",
				Messages.titleCase( Messages.get( cl, "name" ) ),
				Messages.get( cl, "color" ),
				desc
		);
	}

	public static String description( Class<? extends ChampionEnemy>[] classes ) {
		StringBuilder sb = new StringBuilder();
		boolean first = true;
		for (Class<? extends ChampionEnemy> cl : classes) {
			if ( first ) {
				first = false;
			} else {
				sb.append( "\n" );
			}
			sb.append( description( cl ) );
		}
		return sb.toString();
	}

	/**
	 * Every champion title that can be attached to a mob (normal deck, elite deck, plus the off-deck Summoning),
	 * used by the debug tools to look titles up by name.
	 */
	@SuppressWarnings("unchecked")
	public static ArrayList<Class<? extends ChampionEnemy>> allTitles() {
		ArrayList<Class<? extends ChampionEnemy>> all = new ArrayList<>();
		for (Class<? extends ChampionEnemy> cl : new NormalChampionsDeck().values) all.add( cl );
		for (Class<? extends ChampionEnemy> cl : new EliteChampionsDeck().values) all.add( cl );
		all.add( Summoning.class );
		return all;
	}

	public static boolean bannedFromKoth( Class<? extends Buff> cl ) {
		return cl == Giant.class ||
				cl == Stone.class ||
				cl == Summoning.class ||
				cl == Restoring.class ||
				cl == Citadel.class ||
				cl == Seeking.class;
	}

	/**
	 * Determines whether a character is eligible to hold a ChampionEnemy buff.
	 * Excludes the hero, NPCs, allies/summons (including Cleric/Duelist summons), neutral/disguised mobs,
	 * mimics, bosses/minibosses/boss minions, static/object scenery (statues, bees, demon spawners),
	 * quest mobs (the minibosses of the Ghost/Wandmaker quests carry the MINIBOSS property, plus tormented spirits) and the Blacksmith mine/crystal
	 * vault branch mobs (everything in a `.quest.` package, plus the mining level's wisps/guards/spinners).
	 */
	public static boolean canBeChampion( Char ch ) {
		if ( !(ch instanceof Mob) ) return false;
		Mob m = (Mob) ch;
		if ( m instanceof NPC ) return false;
		if ( m.alignment != Char.Alignment.ENEMY ) return false;
		if ( m instanceof Mimic ) return false;
		if ( Char.hasProp( m, Char.Property.BOSS )
				|| Char.hasProp( m, Char.Property.MINIBOSS )
				|| Char.hasProp( m, Char.Property.BOSS_MINION )
				|| Char.hasProp( m, Char.Property.OBJECT )
				|| Char.hasProp( m, Char.Property.STATIC ) ) {
			return false;
		}
		if ( m instanceof Statue
				|| m instanceof Bee
				|| m instanceof TormentedSpirit
				|| m instanceof CrystalWisp
				|| m instanceof GnollGuard
				|| m instanceof FungalSpinner ) {
			return false;
		}
		Package pkg = m.getClass().getPackage();
		if ( pkg != null && pkg.getName().contains( ".quest." ) ) {
			return false;
		}
		return true;
	}

	public static boolean isAlwaysVisible( Mob m ) {
		return m != null && (m.buff( Summoning.class ) != null || m.buff( EliteReveal.class ) != null);
	}

	@Override
	public boolean attachTo( Char target ) {
		if ( !canBeChampion( target ) ) {
			return false;
		}
		return super.attachTo( target );
	}

	@Override
	public int icon() {
		return BuffIndicator.CORRUPT;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( color );
	}

	@Override
	public void fx( boolean on ) {
		if ( on ) {
			target.sprite.aura( getClass(), color, rays, 1f, true );
		} else if ( target.buff( getClass() ) == null ) {
			target.sprite.clearAura( getClass() );
		}
	}

	public void onAttackProc( Char enemy ) {

	}

	public void onDamageProc( int damage, Object src ) {

	}

	public void onDeathProc( Object src, boolean fakeDeath ) {

	}

	public void modifyProperties( HashSet<Char.Property> properties ) {

	}

	public boolean canAttackWithExtraReach( Char enemy ) {
		return false;
	}

	public float meleeDamageFactor() {
		return 1f;
	}

	public float damageTakenFactor() {
		return 1f;
	}

	public float speedFactor() {
		return 1f;
	}

	public float evasionFactor() {
		return evasionAndAccuracyFactor();
	}

	public float accuracyFactor() {
		return evasionAndAccuracyFactor();
	}

	public float evasionAndAccuracyFactor() {
		return 1f;
	}

	public static void rollForChampion( Mob m ) {
		rollForChampion( m, Dungeon.level != null ? Dungeon.level.mobs : null );
	}

	public static void rollForChampion( Mob m, Collection<Mob> existing ) {
		if ( !Challenges.CHAMPION_ENEMIES.enabled() ) {
			return;
		}
		if ( !canBeChampion( m ) ) {
			return;
		}

		// Upstream's countdown: every rolled mob ticks it down, a champion spawns once it runs out.
		Dungeon.mobsToChampion--;

		// Keep upstream's protection against out-of-depth early-floor standout champions
		// unless DUNGEON_OF_CHAMPIONS is active
		if ( !Challenges.DUNGEON_OF_CHAMPIONS.enabled() ) {
			if ( m instanceof Crab && Dungeon.scalingDepth() <= 3 ) return;
			if ( m instanceof Thief && Dungeon.scalingDepth() <= 4 ) return;
			if ( m instanceof Guard && Dungeon.scalingDepth() <= 7 ) return;
			if ( m instanceof Bat && Dungeon.scalingDepth() <= 9 ) return;
		}

		boolean elites = Challenges.ELITE_CHAMPIONS.enabled();

		int existingChamps = 0;
		if ( elites ) {
			if ( existing == null ) {
				// Avoid forcing a champion if the caller did not supply an existing mob list
				existingChamps = 1;
			} else {
				for (Mob e : existing) {
					if ( e == null || !e.isAlive() ) continue;
					if ( !e.buffs( ChampionEnemy.class ).isEmpty() ) {
						existingChamps++;
					}
					// Elite champions count as 2
					if ( !e.buffs( EliteChampion.class ).isEmpty() ) {
						existingChamps++;
					}
				}
			}
		}

		// Regular: 1/8 of enemies, scaling to 1/6 as depth increases (upstream).
		// ELITE_CHAMPIONS: 1/5 of enemies, and a champion is guaranteed while none exist.
		float interval = elites ? 5f : 8f - Math.min( 20, Dungeon.scalingDepth() - 1 ) / 10f;
		boolean due = Dungeon.mobsToChampion <= 0;
		if ( due ) {
			Dungeon.mobsToChampion += interval;
		}

		int added = 0;
		boolean elite = false;

		if ( due || (elites && existingChamps == 0) ) {
			// Every 3rd champion is an elite champion
			if ( elites && Dungeon.extraData.nextChampionIsElite() ) {
				Buff.append( m, randomElite() );
				elite = true;
				added += 2;
				// Every elite champion is also a regular champion in DUNGEON_OF_CHAMPIONS
				if ( Challenges.DUNGEON_OF_CHAMPIONS.enabled() ) {
					Buff.append( m, randomChampion() );
					added++;
				}
			} else {
				Buff.append( m, randomChampion() );
				added++;
			}
			if ( m.state != m.PASSIVE ) {
				m.state = m.WANDERING;
			}
		}

		// Extra stacked titles in DUNGEON_OF_CHAMPIONS
		if ( Challenges.DUNGEON_OF_CHAMPIONS.enabled() ) {
			while ( added < 8 && Random.Int( 3 + added ) <= 0 ) {
				if ( Random.Int( 2 ) == 0 ) {
					Buff.append( m, randomElite() );
					elite = true;
					added += 2;
				} else {
					Buff.append( m, randomChampion() );
					added++;
				}
				if ( m.state != m.PASSIVE ) {
					m.state = m.WANDERING;
				}
			}
		}

		if ( elite ) {
			Buff.affect( m, EliteReveal.class, 2f );
		}
	}

	public static Class<? extends ChampionEnemy> randomChampion() {
		if ( Dungeon.extraData.normalChampionsDeck == null ) {
			Dungeon.extraData.init();
		}
		return Dungeon.extraData.normalChampionsDeck.get();
	}

	public static Class<? extends ChampionEnemy> randomElite() {
		if ( Dungeon.extraData.eliteChampionsDeck == null ) {
			Dungeon.extraData.init();
		}
		return Dungeon.extraData.eliteChampionsDeck.get();
	}

	// Temporary 2-turn reveal for newly spawned Elite Champions
	//TODO(tcpd-port T2.3/T3.E): supersede with Revealing buff once T2.3 ports it
	public static class EliteReveal extends FlavourBuff {

		//only refresh vision when the mob is already part of the live level (not during level gen or save restore,
		//where Dungeon.level may still be the previous level)
		private void refreshVision() {
			if ( target instanceof Mob && Dungeon.level != null && Dungeon.hero != null
					&& Dungeon.level.mobs.contains( target ) ) {
				Dungeon.observe();
				GameScene.updateFog( target.pos, 2 );
			}
		}

		@Override
		public boolean attachTo( Char target ) {
			if ( super.attachTo( target ) ) {
				refreshVision();
				return true;
			}
			return false;
		}

		@Override
		public void detach() {
			super.detach();
			refreshVision();
		}
	}

	public static class NormalChampionsDeck extends Deck<Class<? extends ChampionEnemy>> {
		{
			Filler f = filler().defaultWeight( 3f )
					.add( Blazing.class )
					.add( Projecting.class )
					.add( AntiMagic.class )
					.add( Giant.class )
					.add( Blessed.class )
					.add( Growing.class )
					.add( Flowing.class )
					.add( Stone.class )
					.add( Assassin.class );

			if ( Dungeon.modifiers != null && Challenges.DARKNESS.enabled() ) {
				f.add( Assassin.class, 6f );
			}
			f.apply( new Class[0] );
		}
	}

	public static class EliteChampionsDeck extends Deck<Class<? extends ChampionEnemy>> {
		{
			filler().defaultWeight( 2f )
					.add( Sacrificial.class )
					.add( Timebending.class )
					.add( Restoring.class )
					.add( Infectious.class )
					.add( Toxic.class )
					.add( Seeking.class )
					.add( Swarming.class )
					// Citadels are less common
					.add( Citadel.class, 1f )
					.apply( new Class[0] );
		}
	}

	//region Regular
	public static class Blazing extends ChampionEnemy {

		{
			color = 0xFF8800;
			rays = 4;
		}

		{
			immunities.add( Burning.class );
		}

		@Override
		public void onAttackProc( Char enemy ) {
			if ( !Dungeon.level.water[enemy.pos] ) {
				Buff.affect( enemy, Burning.class ).reignite( enemy );
			}
		}

		@Override
		public void detach() {
			// don't trigger when killed by being knocked into a pit
			if ( target != null && Dungeon.level != null && (target.flying || !Dungeon.level.pit[target.pos]) ) {
				for (int i : PathFinder.NEIGHBOURS9) {
					int cell = target.pos + i;
					if ( cell >= 0 && cell < Dungeon.level.length()
							&& !Dungeon.level.solid[cell] && !Dungeon.level.water[cell] ) {
						GameScene.add( Blob.seed( cell, 2, Fire.class ) );
					}
				}
			}
			super.detach();
		}

		@Override
		public float meleeDamageFactor() {
			return 1.25f;
		}
	}

	public static class Projecting extends ChampionEnemy {

		{
			color = 0x8800FF;
			rays = 4;
		}

		@Override
		public float meleeDamageFactor() {
			return 1.25f;
		}

		@Override
		public boolean canAttackWithExtraReach( Char enemy ) {
			if ( Dungeon.level.distance( target.pos, enemy.pos ) > 4 ) {
				return false;
			} else {
				boolean[] passable = BArray.not( Dungeon.level.solid, null );
				for (Char ch : Actor.chars()) {
					// our own tile is always passable
					passable[ch.pos] = ch == target;
				}

				PathFinder.buildDistanceMap( enemy.pos, passable, 4 );

				return PathFinder.distance[target.pos] <= 4;
			}
		}
	}

	public static class AntiMagic extends ChampionEnemy {

		{
			color = 0x00FF00;
			rays = 5;
		}

		{
			immunities.addAll( com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS );
		}

		@Override
		public float damageTakenFactor() {
			return 0.5f;
		}
	}

	public static class Giant extends ChampionEnemy {

		{
			color = 0x0088FF;
			rays = 5;
		}

		@Override
		public float damageTakenFactor() {
			return 0.25f;
		}

		@Override
		public void modifyProperties( HashSet<Char.Property> properties ) {
			properties.add( Char.Property.LARGE );
		}

		@Override
		public boolean canAttackWithExtraReach( Char enemy ) {
			if ( Dungeon.level.distance( target.pos, enemy.pos ) > 2 ) {
				return false;
			} else {
				boolean[] passable = BArray.not( Dungeon.level.solid, null );
				for (Char ch : Actor.chars()) {
					// our own tile is always passable
					passable[ch.pos] = ch == target;
				}

				PathFinder.buildDistanceMap( enemy.pos, passable, 2 );

				return PathFinder.distance[target.pos] <= 2;
			}
		}
	}

	public static class Blessed extends ChampionEnemy {

		{
			color = 0xFFFF00;
			rays = 6;
		}

		@Override
		public float evasionAndAccuracyFactor() {
			return 4f;
		}
	}

	public static class Growing extends ChampionEnemy {

		{
			color = 0xFF2222; // a little white helps it stick out from background
			rays = 6;
		}

		private float multiplier = 1.19f;

		@Override
		public boolean act() {
			multiplier += 0.01f;
			// 4/5/6/7/8 turns at 1.2/1.5/1.83/2.17/2.5, etc.
			spend( Math.round( 3f * multiplier ) );
			return true;
		}

		@Override
		public float meleeDamageFactor() {
			return multiplier;
		}

		@Override
		public float damageTakenFactor() {
			return 1f / multiplier;
		}

		@Override
		public float evasionAndAccuracyFactor() {
			return multiplier;
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", (int) (100 * (multiplier - 1)), (int) (100 * (1 - 1f / multiplier)) );
		}

		private static final String MULTIPLIER = "multiplier";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( MULTIPLIER, multiplier );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			multiplier = bundle.getFloat( MULTIPLIER );
		}
	}

	public static class Flowing extends ChampionEnemy {

		{
			color = 0xB7F5FF;
			rays = 5;
		}

		@Override
		public float speedFactor() {
			if ( target != null && Dungeon.level != null && Dungeon.level.water[target.pos] ) {
				return 10f;
			}
			return 1f;
		}
	}

	public static class Stone extends ChampionEnemy {

		{
			color = 0x727272;
			rays = 5;
		}

		@Override
		public float damageTakenFactor() {
			int chapter = Math.max( 0, (Dungeon.scalingDepth() - 1) / 5 );
			float minFactor = Math.max( 0.1f, 0.5f - 0.2f * chapter );
			float hpRatio = target != null && target.HT > 0 ? (target.HP * 1f / target.HT) : 1f;
			return Math.max( minFactor, hpRatio );
		}
	}

	public static class Assassin extends ChampionEnemy {

		{
			color = 0x000000;
			rays = 5;
		}

		private static final float COOLDOWN = 10f;

		private float cooldown = COOLDOWN;

		@Override
		public boolean act() {
			if ( --cooldown <= 0 ) {
				Buff.affect( target, Invisibility.class, Invisibility.DURATION );
			}
			spend( TICK );
			return true;
		}

		@Override
		public float meleeDamageFactor() {
			return target != null && target.buff( Invisibility.class ) != null ? 2f : 1f;
		}

		@Override
		public float damageTakenFactor() {
			return 1.25f;
		}

		@Override
		public void onDamageProc( int damage, Object src ) {
			cooldown = COOLDOWN;
			Terror terror = Buff.affect( target, Terror.class, cooldown );
			if ( terror != null ) {
				if ( src instanceof Char ) {
					terror.object = ((Char) src).id();
				} else if ( Dungeon.hero != null ) {
					terror.object = Dungeon.hero.id();
				}
			}
			Buff.detach( target, Invisibility.class );
		}

		@Override
		public void onAttackProc( Char enemy ) {
			if ( target.buff( Invisibility.class ) == null ) {
				Terror terror = Buff.affect( target, Terror.class, cooldown );
				if ( terror != null && enemy != null ) {
					terror.object = enemy.id();
				}
			}
			Buff.detach( target, Invisibility.class );
			cooldown = COOLDOWN;
		}

		@Override
		public float accuracyFactor() {
			return target != null && target.buff( Invisibility.class ) != null ? 10f : 1f;
		}

		@Override
		public float evasionFactor() {
			return target != null && target.buff( Invisibility.class ) != null ? 0.5f : 1f;
		}

		private static final String CD = "cooldown";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( CD, cooldown );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			cooldown = bundle.getFloat( CD );
		}
	}
	//endregion

	//region Elite
	public static class EliteChampion extends ChampionEnemy {

		private static final String GUARDIANS_COOLDOWN = "guardians_cooldown";
		public static final int GUARDS_SUMMON_COOLDOWN = 30;
		public int guardiansCooldown = 0;

		@Override
		public boolean attachTo( Char target ) {
			if ( super.attachTo( target ) ) {
				target.viewDistance = Math.max( target.viewDistance, 8 );
				return true;
			}
			return false;
		}

		protected void ensureFieldOfView() {
			if ( target.fieldOfView == null || target.fieldOfView.length != Dungeon.level.length() ) {
				target.fieldOfView = new boolean[Dungeon.level.length()];
				Dungeon.level.updateFieldOfView( target, target.fieldOfView );
			}
		}

		protected HashSet<Mob> mobsInFov() {
			HashSet<Mob> mobs = new HashSet<>();
			if ( Dungeon.level == null || target == null ) return mobs;
			ensureFieldOfView();
			for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
				if ( m == null || !m.isAlive() ) continue;
				if ( m.pos < 0 || m.pos >= target.fieldOfView.length || !target.fieldOfView[m.pos] ) continue;
				if ( m.invisible > 0 && m != target ) continue;
				if ( !canBeChampion( m ) ) continue;
				mobs.add( m );
			}
			return mobs;
		}

		public int guardsSummonCooldown() {
			return GUARDS_SUMMON_COOLDOWN;
		}

		protected int guardsNumber() {
			if ( Challenges.DUNGEON_OF_CHAMPIONS.enabled() ) return 2;
			return 1;
		}

		protected void onGuardSummoned() {

		}

		//TODO(tcpd-port T3.D): optionally delegate to SummoningTrap.summonMobs once T3.D reworks SummoningTrap
		protected static int summonGuards( int center, int amount, int maxDistance ) {
			if ( amount <= 0 || Dungeon.level == null ) return 0;

			ArrayList<Integer> candidates = new ArrayList<>();
			PathFinder.buildDistanceMap( center, BArray.or( Dungeon.level.passable, Dungeon.level.avoid, null ), maxDistance );
			for (int p = 0; p < PathFinder.distance.length; p++) {
				if ( PathFinder.distance[p] <= maxDistance
						&& Actor.findChar( p ) == null
						&& (Dungeon.level.passable[p] || Dungeon.level.avoid[p])
						&& !Dungeon.level.pit[p] ) {
					candidates.add( p );
				}
			}

			ArrayList<Mob> spawned = new ArrayList<>();
			while ( amount > 0 && !candidates.isEmpty() ) {
				int point = candidates.remove( Random.index( candidates ) );
				Mob mob = null;
				for (int tries = 0; tries < 10; tries++) {
					Mob candidate = Dungeon.level.createMob();
					if ( candidate == null ) break;
					Dungeon.level.rollForChampion( candidate );
					if ( !Char.hasProp( candidate, Char.Property.LARGE ) || Dungeon.level.openSpace[point] ) {
						mob = candidate;
						break;
					}
				}
				if ( mob != null ) {
					for (EliteChampion buff : mob.buffs( EliteChampion.class )) {
						if ( Challenges.DUNGEON_OF_CHAMPIONS.enabled() ) {
							buff.guardiansCooldown = GUARDS_SUMMON_COOLDOWN;
						} else {
							if ( Dungeon.extraData.eliteChampionsDeck != null ) {
								Dungeon.extraData.eliteChampionsDeck.add( buff.getClass() );
							}
							buff.detach();
						}
					}
					if ( mob.state != mob.PASSIVE ) {
						mob.state = mob.WANDERING;
					}
					mob.pos = point;
					GameScene.add( mob, 2f );
					spawned.add( mob );
					amount--;
				}
			}

			Trap t;
			for (Mob mob : spawned) {
				if ( (t = Dungeon.level.traps.get( mob.pos )) != null && t.active ) {
					if ( t.disarmedByActivation ) t.disarm();
					t.reveal();
					Bestiary.setSeen( t.getClass() );
					Bestiary.countEncounter( t.getClass() );
					t.activate();
				}
				ScrollOfTeleportation.appear( mob, mob.pos );
				Dungeon.level.occupyCell( mob );
			}
			return spawned.size();
		}

		@Override
		public boolean act() {
			if ( target instanceof Mob ) {
				Mob mob = (Mob) target;
				if ( mob.state == mob.HUNTING ) {
					if ( guardiansCooldown <= 0 ) {
						int count = guardsNumber();
						if ( count > 0 ) {
							summonGuards( target.pos, count, 3 );
							onGuardSummoned();
						}
					}
					guardiansCooldown = Math.max( guardsSummonCooldown(), guardiansCooldown );
				} else if ( Challenges.DUNGEON_OF_CHAMPIONS.enabled() && mob.state == mob.WANDERING ) {
					guardiansCooldown--;
				}
			}
			spend( TICK );
			return true;
		}

		@Override
		public void fx( boolean on ) {
			if ( on ) {
				target.sprite.aura( getClass(), color, rays, 1.5f, false );
			} else if ( target.buff( getClass() ) == null ) {
				target.sprite.clearAura( getClass() );
			}
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( GUARDIANS_COOLDOWN, guardiansCooldown );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			guardiansCooldown = bundle.getInt( GUARDIANS_COOLDOWN );
		}
	}

	public static class Sacrificial extends EliteChampion {

		{
			color = 0xFCC200;
			rays = 5;
		}

		@Override
		public float damageTakenFactor() {
			return 4f;
		}

		private boolean restored = false;

		@Override
		public boolean attachTo( Char target ) {
			if ( super.attachTo( target ) ) {
				if ( !restored ) {
					if ( Random.Int( 3 ) == 0 ) {
						Buff.append( target, ChampionEnemy.randomChampion() );
					} else {
						Class<? extends ChampionEnemy> bonus = null;
						for (int tries = 0; tries < 8; tries++) {
							Class<? extends ChampionEnemy> rolled = ChampionEnemy.randomElite();
							if ( rolled != Sacrificial.class ) {
								bonus = rolled;
								break;
							}
							if ( Dungeon.extraData.eliteChampionsDeck != null ) {
								Dungeon.extraData.eliteChampionsDeck.add( rolled );
							}
						}
						if ( bonus == null ) {
							bonus = ChampionEnemy.randomChampion();
						}
						Buff.append( target, bonus );
					}
				} else {
					restored = false;
				}
				return true;
			}
			return false;
		}

		@Override
		public void onDeathProc( Object src, boolean fakeDeath ) {
			if ( fakeDeath ) return;

			HashSet<Class<? extends ChampionEnemy>> buffs = new HashSet<>();
			for (ChampionEnemy buff : target.buffs( ChampionEnemy.class )) {
				if ( buff != this ) {
					buffs.add( buff.getClass() );
				}
			}

			for (Mob mob : mobsInFov()) {
				if ( mob == target || !mob.isAlive() ) continue;
				PotionOfHealing.cure( mob );
				Buff.detach( mob, Paralysis.class );

				Corruption cor = mob.buff( Corruption.class );
				if ( cor != null ) cor.detach();

				mob.HP = mob.HT;
				if ( mob.sprite != null ) {
					new Flare( 8, 32 ).color( 0xFFFF66, true ).show( mob.sprite, 2f );
				}
				CellEmitter.get( mob.pos ).start( Speck.factory( Speck.LIGHT ), 0.2f, 3 );

				for (Class<? extends ChampionEnemy> buff : buffs) {
					ChampionEnemy enemy = Buff.append( mob, buff );
					if ( enemy instanceof EliteChampion ) {
						// Newly transferred elites can't summon guardians
						((EliteChampion) enemy).guardiansCooldown = Integer.MAX_VALUE;
					}
				}
			}
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			restored = true;
			super.restoreFromBundle( bundle );
		}
	}

	public static class Summoning extends EliteChampion {

		private static final String SUMMONED = "summoned";
		private static final String ALARMED = "alarmed";
		private int timer = 20;
		private boolean alarmed = false;

		{
			color = 0x4B0082;
			rays = 5;
		}

		@Override
		public float damageTakenFactor() {
			return 0.5f;
		}

		@Override
		public boolean attachTo( Char target ) {
			if ( super.attachTo( target ) ) {
				if ( target instanceof Mob && ((Mob) target).state != ((Mob) target).PASSIVE ) {
					((Mob) target).state = ((Mob) target).SLEEPING;
				}
				return true;
			}
			return false;
		}

		@Override
		protected int guardsNumber() {
			return super.guardsNumber() + timer / 20;
		}

		@Override
		protected void onGuardSummoned() {
			timer /= 2;
		}

		@Override
		public boolean act() {
			timer++;
			if ( Challenges.INSOMNIA.enabled() ) timer++;
			ensureFieldOfView();
			if ( !alarmed ) {
				for (Mob mob : mobsInFov()) {
					if ( mob != target && mob.state == mob.HUNTING ) {
						alert();
						break;
					}
				}

				if ( target instanceof Mob ) {
					Mob mob = (Mob) target;
					if ( mob.state == mob.WANDERING ) {
						mob.state = mob.SLEEPING;
					} else if ( mob.state == mob.HUNTING ) {
						alert();
					}
				}
			}
			if ( Dungeon.hero != null && target.fieldOfView[Dungeon.hero.pos] ) {
				Buff.affect( target, Terror.class, 10 ).object = Dungeon.hero.id();
			}

			return super.act();
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", guardsNumber() );
		}

		private void alert() {
			for (Mob mob : mobsInFov()) {
				if ( mob != target ) {
					mob.beckon( target.pos );
				}
			}
			alarmed = true;
		}

		@Override
		public void modifyProperties( HashSet<Char.Property> properties ) {
			properties.add( Char.Property.IMMOVABLE );
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( SUMMONED, timer );
			bundle.put( ALARMED, alarmed );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			timer = bundle.getInt( SUMMONED );
			alarmed = bundle.getBoolean( ALARMED );
		}
	}

	public static class Timebending extends EliteChampion {

		{
			color = 0x00879F;
			rays = 5;
		}

		@Override
		public boolean act() {
			if ( Dungeon.level != null ) {
				ensureFieldOfView();
				for (Char character : Actor.chars()) {
					if ( character == null || !character.isAlive() ) continue;
					if ( Char.hasProp( character, Char.Property.OBJECT ) ) continue;
					if ( character.pos >= 0 && character.pos < target.fieldOfView.length
							&& target.fieldOfView[character.pos] ) {
						if ( character.alignment == Char.Alignment.ALLY ) {
							Buff.prolong( character, Sluggish.class, 1.1f );
						} else if ( character.alignment == Char.Alignment.ENEMY ) {
							Buff.prolong( character, Acceleration.class, 1.1f );
						}
					}
				}
			}
			return super.act();
		}

		@Override
		public void onAttackProc( Char enemy ) {
			Buff.prolong( enemy, Slow.class, 2f );
		}

		//TODO(tcpd-port T2.3/T3.C): extend TimescaleBuff once T2.3 ports it
		public static class Acceleration extends FlavourBuff {
			public float speedFactor() {
				return 1.25f;
			}

			@Override
			public void fx( boolean on ) {
				if ( on ) {
					target.sprite.aura( getClass(), 0x009E86, 5, 0.5f, true );
				} else {
					target.sprite.clearAura( getClass() );
				}
			}
		}

		//TODO(tcpd-port T2.3/T3.C): extend TimescaleBuff once T2.3 ports it
		public static class Sluggish extends FlavourBuff {
			{
				type = buffType.NEGATIVE;
			}

			@Override
			public int icon() {
				return BuffIndicator.TIME;
			}

			@Override
			public void tintIcon( Image icon ) {
				icon.hardlight( 0, 1, 2 );
			}

			public float speedFactor() {
				return 0.75f;
			}
		}
	}

	public static class Restoring extends EliteChampion {

		{
			color = 0xFFFFFF;
			rays = 5;
		}

		@Override
		public float damageTakenFactor() {
			return 1.25f;
		}

		@Override
		public boolean act() {
			//TODO(tcpd-port T4.2): prolong TcpdAscension.ForcedAscension on mobsInFov() (and add immunity to it) once T2.3/T4.2 ports Ascension
			return super.act();
		}
	}

	public static class Infectious extends EliteChampion {

		{
			color = 0x663100;
			rays = 5;
		}

		@Override
		public float damageTakenFactor() {
			return 0.8f;
		}

		@Override
		public float meleeDamageFactor() {
			return 1.2f;
		}

		@Override
		public boolean act() {
			for (Mob mob : mobsInFov()) {
				if ( mob != target ) {
					Buff.affect( mob, Infectious.class );
				}
			}
			return super.act();
		}

		@Override
		protected int guardsNumber() {
			return 0;
		}

		@Override
		public void fx( boolean on ) {
			if ( on ) {
				target.sprite.aura( getClass(), color, rays, 1f, false );
			} else if ( target.buff( getClass() ) == null ) {
				target.sprite.clearAura( getClass() );
			}
		}
	}

	public static class Toxic extends EliteChampion {

		{
			color = 0x808000;
			rays = 5;
		}

		@Override
		public void onAttackProc( Char enemy ) {
			//TODO(tcpd-port T3.B): Buff.affect(enemy, Intoxication.class).extend(Intoxication.POION_INTOXICATION / 2f) once T2.3/T3.B ports Intoxication
		}

		private void seed( int pos, int amount ) {
			if ( Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length() ) return;
			GameScene.add( Blob.seed( pos, amount, ToxicGas.class ) );
			GameScene.add( Blob.seed( pos, amount, BlobImmunityGas.class ) );
		}

		@Override
		public void onDeathProc( Object src, boolean fakeDeath ) {
			if ( !fakeDeath ) {
				seed( target.pos, 20 );
			}
		}

		@Override
		public void onDamageProc( int damage, Object src ) {
			seed( target.pos, 8 );
		}

		@Override
		public boolean act() {
			for (Mob mob : mobsInFov()) {
				seed( mob.pos, 4 );
			}
			return super.act();
		}

		public static class BlobImmunityGas extends Blob {
			{
				// Act before other blobs to give defence before other blobs proc
				actPriority = BLOB_PRIO + 1;
			}

			@Override
			protected void evolve() {
				super.evolve();

				Char ch;
				int cell;

				for (int i = area.left; i < area.right; i++) {
					for (int j = area.top; j < area.bottom; j++) {
						cell = i + j * Dungeon.level.width();
						if ( cur[cell] > 0 && (ch = Actor.findChar( cell )) != null && ch.alignment != Char.Alignment.ALLY ) {
							Buff.prolong( ch, BlobImmunity.class, 10 );
						}
					}
				}
			}
		}
	}

	public static class Seeking extends EliteChampion {

		{
			color = 0x2900FF;
			rays = 5;
		}

		@Override
		public boolean act() {
			if ( !(target instanceof Mob) || Dungeon.level == null || Dungeon.hero == null || !Dungeon.hero.isAlive() ) {
				return super.act();
			}
			Mob targ = (Mob) target;
			ensureFieldOfView();
			if ( !target.fieldOfView[Dungeon.hero.pos] ) {
				if ( targ.isTargeting( Dungeon.hero ) || targ.isTargeting( null ) ) {
					targ.beckon( Dungeon.hero.pos );
					for (int ofs : PathFinder.NEIGHBOURS8) {
						int cell = targ.pos + ofs;
						if ( cell >= 0 && cell < Dungeon.level.length() ) {
							Mob mob = Dungeon.level.findMob( cell );
							if ( mob != null && mob.alignment == Char.Alignment.ENEMY && !(mob instanceof NPC) ) {
								mob.beckon( Dungeon.hero.pos );
							}
						}
					}
				}
				return super.act();
			} else {
				super.act();
				Class<? extends ChampionEnemy> buff = randomChampion();
				for (Mob mob : mobsInFov()) {
					Buff.append( mob, buff );
					Buff.affect( mob, Stamina.class, 8 );
				}
				detach();
				return true;
			}
		}
	}

	public static class Swarming extends EliteChampion implements ISwarm {

		private static final String GENERATION = "generation";
		int generation = 0;

		{
			color = 0xBFBA72;
			rays = 5;
		}

		@Override
		public boolean attachTo( Char target ) {
			if ( super.attachTo( target ) ) {
				if ( generation > 0 && target instanceof Mob ) {
					((Mob) target).EXP = 0;
				}
				return true;
			}
			return false;
		}

		@Override
		public void onDamageProc( int damage, Object src ) {
			if ( !(target instanceof Mob) || Dungeon.level == null ) return;
			// Skip mobs that require custom post-construction initialization (weapon/items/pot)
			if ( target instanceof Statue || target instanceof Mimic || target instanceof Bee ) return;

			if ( target.HP >= damage + 2 ) {
				ArrayList<Integer> candidates = new ArrayList<>();
				int w = Dungeon.level.width();
				int[] neighbours = { target.pos + 1, target.pos - 1, target.pos + w, target.pos - w };
				for (int n : neighbours) {
					if ( n >= 0 && n < Dungeon.level.length()
							&& !Dungeon.level.solid[n]
							&& Actor.findChar( n ) == null
							&& (Dungeon.level.passable[n] || Dungeon.level.avoid[n])
							&& (!(target instanceof Piranha) || Dungeon.level.water[n])
							&& (!target.properties().contains( Char.Property.LARGE ) || Dungeon.level.openSpace[n]) ) {
						candidates.add( n );
					}
				}

				if ( !candidates.isEmpty() ) {
					Mob fresh = Reflection.newInstance( ((Mob) target).getClass() );
					if ( fresh == null ) return;

					Mob clone = ISwarm.split( (Mob) target, fresh, this, Swarming.class );
					clone.pos = Random.element( candidates );
					clone.state = clone.HUNTING;

					GameScene.add( clone, SPLIT_DELAY ); // add before assigning HP due to ascension
					clone.HP = clone.HT = (target.HP - damage) / 2;
					Actor.add( new Pushing( clone, target.pos, clone.pos ) );
					Dungeon.level.occupyCell( clone );

					target.HP -= clone.HP;
					target.HT = Math.max( target.HP, target.HT - clone.HP );
				}
			}
		}

		@Override
		public int generation() {
			return generation;
		}

		@Override
		public void setGeneration( int generation ) {
			this.generation = generation;
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( GENERATION, generation );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			generation = bundle.getInt( GENERATION );
		}
	}

	public static class Citadel extends EliteChampion {

		{
			color = 0xFFF2AA;
			rays = 5;
		}

		@Override
		protected int guardsNumber() {
			return super.guardsNumber() + 7;
		}

		@Override
		public int guardsSummonCooldown() {
			return super.guardsSummonCooldown() * 5;
		}

		@Override
		public void modifyProperties( HashSet<Char.Property> properties ) {
			properties.add( Char.Property.IMMOVABLE );
		}

		@Override
		public float damageTakenFactor() {
			return 0.25f;
		}

		@Override
		public float meleeDamageFactor() {
			return 0f;
		}

		@Override
		public boolean act() {
			super.act();
			Buff.affect( target, Roots.class, Roots.DURATION );
			for (Mob mob : mobsInFov()) {
				if ( mob.buff( Citadel.class ) == null ) {
					Buff.prolong( mob, Invulnerability.class, 1.1f );
				}
			}
			return true;
		}
	}
	//endregion
}
