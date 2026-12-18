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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.ui.TurnTimer;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amnesia;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Arrowhead;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Countdown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GrowingRage;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Intoxication;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Legion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermaBlind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RacingTheDeath;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ScorchedEarth;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapDamage;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * Challenge behaviour of the hero, so that {@link Hero} only needs one-line hooks.
 */
public class TcpdHero {

	/**
	 * Attaches the permanent challenge buffs. Called by {@link Hero#live()}, i.e. at the start of a run
	 * and after effects which clear the hero's buffs.
	 */
	public static void live( Hero hero ) {
		if (Challenges.BLINDNESS.enabled())             Buff.affect( hero, PermaBlind.class );
		if (Challenges.LEGION.enabled())                Buff.affect( hero, Legion.class );
		if (Challenges.RACING_THE_DEATH.enabled())      Buff.affect( hero, RacingTheDeath.class );
		if (Challenges.AMNESIA.enabled())               Buff.affect( hero, Amnesia.class );
		if (Challenges.SPIRITUAL_CONNECTION.enabled())  Buff.affect( hero, GrowingRage.class );
		if (Challenges.SCORCHED_EARTH.enabled())        Buff.affect( hero, ScorchedEarth.class );
	}

	/**
	 * Used instead of {@link Hero#live()} on the way into and out of the Imp's vault, so that the
	 * trip doesn't reset challenge counters. Debuffs are still cleared, as in SPD. Ankh revival is
	 * unaffected and still resets these counters, as in the mod.
	 */
	public static void vaultLive( Hero hero ) {
		ArrayList<Buff> kept = new ArrayList<>();
		for (Buff b : hero.buffs()) {
			if (!b.revivePersists
					&& (b instanceof Legion || b instanceof GrowingRage || b instanceof Arrowhead)) {
				b.revivePersists = true;
				kept.add( b );
			}
		}
		hero.live();
		for (Buff b : kept) {
			b.revivePersists = false;
		}
	}

	/**
	 * BLOODBAG: instead of losing health, the hero starts bleeding for half of the damage.
	 *
	 * @return true if the damage was converted and must not be applied directly
	 */
	public static boolean bloodbag( Hero hero, int dmg, Object src ) {
		if (!Challenges.BLOODBAG.enabled() || src instanceof Bleeding || dmg <= 0 || !hero.isAlive()) {
			return false;
		}
		//Mod: limited trap damage is taken directly, as bleeding could later kill
		if (TrapDamage.limits( hero, src )) {
			return false;
		}
		//immunity and resistance are checked against the real source, as the bleeding loses it
		if (hero.isInvulnerable( src.getClass() ) || hero.isImmune( src.getClass() )) {
			return false;
		}
		//a hero who can't bleed takes the damage directly
		if (hero.isImmune( Bleeding.class )) {
			return false;
		}
		float bleed = Math.max( Math.round( dmg * hero.resist( src.getClass() ) ) / 2, 1 );
		Bleeding bleeding = Buff.affect( hero, Bleeding.class );
		//attaching can be refused without immunity, e.g. by PotionOfCleansing.Cleanse
		if (bleeding.target != hero) {
			return false;
		}
		//the first decay is applied up front, as Bleeding.set does
		bleeding.extend( Random.NormalFloat( bleed / 2f, bleed ) );
		hero.needsIncomingDOTUpdate = true;
		return true;
	}

	/**
	 * PLAGUE: losing health intoxicates the hero.
	 */
	public static void damaged( Hero hero, int healthLost, Object src ) {
		if (healthLost > 0 && Challenges.PLAGUE.enabled() && hero.isAlive()) {
			Buff.affect( hero, Intoxication.class ).processHit( healthLost, src );
		}
	}

	/**
	 * RACING_THE_DEATH: every action leaves a segment of the trail on the cell it started from.
	 *
	 * @param cell the cell the action was started on
	 */
	public static void spend( Hero hero, float time, int cell ) {
		if (time > 0) {
			//MARATHON: the hero acted, so the countdown restarts
			TurnTimer.reset();
			RacingTheDeath racing = hero.buff( RacingTheDeath.class );
			if (racing != null) racing.tick( cell );
			//COUNTDOWN: waits while the hero is on a quest branch
			if (Dungeon.branch != 0) {
				Countdown countdown = hero.buff( Countdown.class );
				if (countdown != null) countdown.pause( time );
			}
		}
	}

	/**
	 * LEGION: the level is sealed for a while after each wave. Falling into a pit still works.
	 * EXTERMINATION: the regular exit is sealed. Falling is handled by InterlevelScene.
	 * Quest branches can always be entered and left. Some of them change the run before the
	 * transition happens, so anything which blocks one must be checked before that.
	 *
	 * @return true if the hero can't use this transition at the moment, after telling the player
	 */
	public static boolean transitionSealed( Hero hero, LevelTransition transition ) {
		//leaving the dungeon is never blocked, neither are the ways in and out of quest branches
		if (transition.type == LevelTransition.Type.SURFACE
				|| transition.type == LevelTransition.Type.BRANCH_ENTRANCE
				|| transition.type == LevelTransition.Type.BRANCH_EXIT) return false;

		//EXTERMINATION: no going further down until the floor's targets are dead
		if (transition.type == LevelTransition.Type.REGULAR_EXIT) {
			final int targets = Challenges.checkExterminators( true );
			if (targets > 0) {
				Game.runOnRenderThread( new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndMessage( targets > 1
								? Messages.get( Challenges.class, "extermination_lock", targets )
								: Messages.get( Challenges.class, "extermination_lock_last" ) ) );
					}
				} );
				return true;
			}
		}

		Legion legion = hero.buff( Legion.class );
		if (legion != null && legion.sealTime() > 0) {
			final int turns = (int)Math.ceil( legion.sealTime() );
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					GameScene.show( new WndMessage( Messages.get( Challenges.class, "horde_lock", turns ) ) );
				}
			} );
			return true;
		}
		return false;
	}

	/**
	 * SLIDING: the hero keeps going in the same direction while in water.
	 *
	 * @param step the cell next to the hero which is being walked to
	 * @return the cell the hero ends up on
	 */
	public static int slide( Hero hero, int step ) {
		if (!Challenges.SLIDING.enabled() || hero.flying
				|| !Dungeon.level.adjacent( hero.pos, step )
				|| !Dungeon.level.water[step]) {
			return step;
		}
		int move = step - hero.pos;
		boolean slid = false;
		while (Dungeon.level.water[step]) {
			int next = step + move;
			if (!Dungeon.level.insideMap( next ) || !Dungeon.level.adjacent( step, next )
					|| Actor.findChar( next ) != null) break;
			if (Dungeon.level.pit[next] || (!Dungeon.level.passable[next] && !Dungeon.level.avoid[next])) break;
			if (Random.Float() < 0.2f) {
				//splashes the water away
				Level.set( step, Terrain.EMPTY );
				GameScene.updateMap( step );
			}
			step = next;
			slid = true;
		}
		if (slid) hero.interrupt();
		return step;
	}

	/**
	 * BARRIER_BREAKER: walking into a door destroys it, which takes an extra turn.
	 */
	public static void stepped( Hero hero, int step ) {
		if (Challenges.BARRIER_BREAKER.enabled()
				&& (Dungeon.level.map[step] == Terrain.DOOR || Dungeon.level.map[step] == Terrain.OPEN_DOOR)) {
			Level.set( step, Terrain.EMBERS );
			GameScene.updateMap( step );
			Dungeon.observe();
			Sample.INSTANCE.play( Assets.Sounds.BLAST );
			CellEmitter.center( step ).burst( SmokeParticle.FACTORY, 5 );
			hero.spend( Actor.TICK );
		}
	}

}
