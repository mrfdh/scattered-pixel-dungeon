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

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.Difficulty;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChallenges;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndError;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The set of challenges and modifiers enabled for a run.
 *
 * Internally a boolean[] indexed by {@link Challenges#id}. It is stored in bundles and settings as the
 * base-36 string of the BigInteger whose bit N is set when the challenge with id N is enabled
 * (see {@link #toBigIntString()}), so adding new ids later never invalidates stored values.
 */
public class Modifiers implements Bundlable {
	private static final String CHALLENGES = "challenges";
	private static final String DYNASTY = "dynasty";
	public boolean[] challenges;
	//TODO(tcpd-port T2.5): dynasties; the id is persisted, but there is no Dynasty lookup (getDynasty()) yet
	public String dynastyId;

	public Modifiers() {
		challenges = new boolean[Challenges.count()];
		dynastyId = "";
		clearChallenges();
	}

	public Modifiers( boolean[] challenges ) {
		this();
		System.arraycopy( challenges, 0, this.challenges, 0, Math.min( challenges.length, this.challenges.length ) );
	}

	public Modifiers( Modifiers old ) {
		challenges = old.challenges.clone();
		dynastyId = old.dynastyId;
	}

	public static Modifiers Empty() {
		return new Modifiers();
	}

	public static ChallengesDifference challengesDifference( Modifiers a, Modifiers b ) {
		ChallengesDifference diff = new ChallengesDifference();
		for (Challenges chal : Challenges.values()) {
			boolean la = a.isChallenged( chal.id );
			boolean lb = b.isChallenged( chal.id );
			if ( la == lb ) continue;
			if ( !lb ) diff.removed.add( chal );
			if ( !la ) diff.added.add( chal );
		}
		return diff;
	}

	public Modifiers setDynasty( String dynastyId ) {
		this.dynastyId = dynastyId;
		return this;
	}

	public void clearChallenges() {
		BArray.setFalse( challenges );
	}

	public boolean isChallenged( int id ) {
		return id >= 0 && id < challenges.length && challenges[id];
	}

	public boolean isChallenged( Challenges challenge ) {
		return isChallenged( challenge.id );
	}

	/**
	 * @return true if anything (challenge or modifier) is enabled
	 */
	public boolean isChallenged() {
		for (boolean challenge : challenges) {
			if ( challenge ) return true;
		}
		return false;
	}

	public void set( Challenges challenge, boolean enabled ) {
		challenges[challenge.id] = enabled;
	}

	/**
	 * @return the number of enabled challenges that are not modifiers (tier 1-4)
	 */
	public int activeChallenges() {
		int count = 0;
		for (Challenges challenge : Challenges.values()) {
			if ( !challenge.isModifier() && isChallenged( challenge.id ) ) count++;
		}
		return count;
	}

	public boolean isCheesed() {
		for (int i = 0; i < challenges.length; i++) {
			if ( challenges[i] && Challenges.fromId( i ).isCheese() ) return true;
		}
		return false;
	}

	public boolean canEnable( Challenges challenge ) {
		for (int req : challenge.requirements) {
			if ( !isChallenged( req ) ) return false;
		}
		return true;
	}

	public Set<Challenges> requirements( Challenges challenge ) {
		Set<Challenges> set = new HashSet<>();
		for (int requirement : challenge.requirements) {
			set.add( Challenges.fromId( requirement ) );
		}
		return set;
	}

	public Set<Challenges> recursiveRequirements( Challenges challenge ) {
		Set<Challenges> set = requirements( challenge );
		for (Challenges entry : new HashSet<>( set )) {
			set.addAll( recursiveRequirements( entry ) );
		}
		return set;
	}

	public boolean canDisable( Challenges challenge ) {
		for (Challenges value : Challenges.values()) {
			if ( isChallenged( value.id ) && value.requires( challenge ) ) return false;
		}
		return true;
	}

	public Set<Challenges> dependants( Challenges challenge ) {
		Set<Challenges> set = new HashSet<>();
		for (Challenges value : Challenges.values()) {
			if ( value.requires( challenge ) ) set.add( value );
		}
		return set;
	}

	public Set<Challenges> recursiveDependantsFilterEnabled( Challenges challenge, Modifiers modifiers ) {
		Set<Challenges> set = dependants( challenge );
		Set<Challenges> retSet = new HashSet<>();
		for (Challenges entry : new HashSet<>( set )) {
			if ( modifiers.isChallenged( entry.id ) ) {
				retSet.add( entry );
				retSet.addAll( recursiveDependantsFilterEnabled( entry, modifiers ) );
			}
		}
		return retSet;
	}

	public Set<Challenges> recursiveDependants( Challenges challenge ) {
		Set<Challenges> set = dependants( challenge );
		for (Challenges entry : new HashSet<>( set )) {
			set.addAll( recursiveDependants( entry ) );
		}
		return set;
	}

	public void randomize( long seed ) {
		Challenges[] values = Challenges.values();
		Random.pushGenerator( seed );
		Random.shuffle( values );
		float targetDifficulty = Random.Float( Difficulty.NORMAL_1.margin, Difficulty.VERY_HARD_3.margin );
		float maxOvershoot = targetDifficulty / 2f;

		BArray.setFalse( challenges );

		boolean[] oldChals;

		for (Challenges value : values) {
			if ( value.isModifier() ) continue;
			if ( value.deprecated() ) continue;
			oldChals = Arrays.copyOf( challenges, challenges.length );
			challenges[value.id] = true;
			for (Challenges req : recursiveRequirements( value )) {
				challenges[req.id] = true;
			}
			float diff = Difficulty.calculateDifficulty( this );
			if ( diff > targetDifficulty + maxOvershoot ) {
				challenges = oldChals;
			} else if ( diff > targetDifficulty ) {
				break;
			}
		}

		Random.popGenerator();
	}

	/**
	 * Enables a random selection of challenges (tiers 1-4, modifiers are left as they are), for the
	 * "randomize challenges" option of the hero select screen. A challenge is only picked together with
	 * all of its requirements, which count towards the amount (requirements that are modifiers do not),
	 * and the amount is never exceeded.
	 *
	 * @param amount the number of challenges that should end up enabled
	 * @return the number of challenges that were actually enabled, which is lower than the amount if
	 * no combination of the remaining challenges fits
	 */
	public int randomizeChallenges( int amount ) {
		ArrayList<Challenges> candidates = new ArrayList<>();
		for (Challenges challenge : Challenges.values()) {
			if ( challenge.isModifier() ) continue;
			challenges[challenge.id] = false;
			if ( !challenge.deprecated() ) candidates.add( challenge );
		}
		Random.shuffle( candidates );

		int enabled = 0;
		for (Challenges candidate : candidates) {
			if ( enabled >= amount ) break;
			if ( isChallenged( candidate ) ) continue;

			ArrayList<Challenges> toEnable = new ArrayList<>();
			toEnable.add( candidate );
			int count = 1;
			for (Challenges req : recursiveRequirements( candidate )) {
				if ( isChallenged( req ) ) continue;
				toEnable.add( req );
				if ( !req.isModifier() ) count++;
			}

			if ( enabled + count > amount ) continue;
			for (Challenges chal : toEnable) {
				challenges[chal.id] = true;
			}
			enabled += count;
		}
		return enabled;
	}

	/**
	 * Picks the challenges that stay editable in the challenge window when the player has to increase the
	 * difficulty of an epic dynasty: up to {@code amount} challenges that can be enabled, and up to
	 * {@code old} enabled challenges that can be disabled. The selection is seeded by the dungeon seed.
	 *
	 * @return the predicate for {@link WndChallenges}, or null if nothing can be changed
	 */
	public WndChallenges.ChallengePredicate select( int amount, int old ) {
		ArrayList<Challenges> selectable = new ArrayList<>();
		ArrayList<Challenges> canDisable = new ArrayList<>();
		for (Challenges value : Challenges.values()) {
			if ( value.isModifier() ) continue;
			if ( value.deprecated() ) continue;
			if ( value.difficulty <= 0 ) continue;
			if ( isChallenged( value.id ) && canDisable( value ) ) canDisable.add( value );
			if ( !isChallenged( value.id ) && canEnable( value ) ) selectable.add( value );
		}

		Random.pushGenerator( Dungeon.seed );

		while (selectable.size() > amount) {
			selectable.remove( Random.element( selectable ) );
		}
		while (canDisable.size() > old) {
			canDisable.remove( Random.element( canDisable ) );
		}

		Random.popGenerator();

		HashSet<Challenges> editable = new HashSet<>( selectable );
		editable.addAll( canDisable );
		if ( editable.isEmpty() ) {
			return null;
		}
		return editable::contains;
	}

	/**
	 * @return the enabled set as the base-36 string of the BigInteger with bit N set for challenge id N.
	 * "0" if nothing is enabled.
	 */
	public String toBigIntString() {
		BigInteger value = BigInteger.ZERO;
		for (int i = 0; i < challenges.length; i++) {
			if ( challenges[i] ) value = value.setBit( i );
		}
		return value.toString( 36 );
	}

	/**
	 * Replaces the enabled set with the one in the given string, as made by {@link #toBigIntString()}.
	 * Bits that don't correspond to any challenge are ignored.
	 *
	 * @throws NumberFormatException if the string isn't valid
	 */
	public void fromBigIntString( String str ) {
		BigInteger value = new BigInteger( str, 36 );
		if ( value.signum() < 0 ) throw new NumberFormatException( "Negative modifiers: " + str );
		challenges = new boolean[Challenges.count()];
		for (int i = 0; i < challenges.length; i++) {
			challenges[i] = value.testBit( i );
		}
	}

	public Difficulty difficulty() {
		return Difficulty.align( Difficulty.calculateDifficulty( this ) );
	}

	public boolean validateRun( Scene scene ) {
		for (Challenges val : Challenges.values()) {
			if ( isChallenged( val.id ) && val.deprecated() ) {
				scene.add( new WndError( Messages.get( this, "disabled_challenges_message" ) ) {
					@Override
					public void onBackPressed() {
						super.onBackPressed();
						Game.switchScene( StartScene.class );
					}
				} );
				return false;
			}
		}
		return true;
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		try {
			fromBigIntString( bundle.getString( CHALLENGES ) );
		} catch (NumberFormatException e) {
			//missing or malformed, treat as nothing enabled
			challenges = new boolean[Challenges.count()];
		}
		dynastyId = bundle.contains( DYNASTY ) ? bundle.getString( DYNASTY ) : "";
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( CHALLENGES, toBigIntString() );
		bundle.put( DYNASTY, dynastyId );
	}

	public static class ChallengesDifference {
		public List<Challenges> removed;
		public List<Challenges> added;

		public ChallengesDifference() {
			this.removed = new ArrayList<>();
			this.added = new ArrayList<>();
		}

		public ChallengesDifference( List<Challenges> removed, List<Challenges> added ) {
			this.removed = removed;
			this.added = added;
		}
	}
}
