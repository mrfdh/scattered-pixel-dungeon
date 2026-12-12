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

package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class Deck<T> implements Bundlable {

	private static final String PROBS = "probs";
	private static final String DEFAULT_PROBS = "defaultProbs";
	public T[] values;
	public float[] defaultProbs;
	public float[] probs = null;

	public T get() {
		if ( probs == null ) {
			reset();
		}
		int i = Random.chances( probs );
		if ( i == -1 ) {
			reset();
			i = Random.chances( probs );
		}
		probs[i]--;
		return values[i];
	}

	public void add( T value ) {
		for (int i = 0; i < values.length; i++) {
			if ( values[i] == value ) {
				probs[i]++;
				return;
			}
		}
	}

	public void reset() {
		probs = defaultProbs.clone();
	}

	protected Filler filler() {
		return new Filler();
	}

	public static Deck<Boolean> randomPicker( int hits, int total ) {
		return new RandomFillerDeck( hits, total );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		probs = bundle.getFloatArray( PROBS );
		if ( bundle.contains( DEFAULT_PROBS ) )
			defaultProbs = bundle.getFloatArray( DEFAULT_PROBS );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( PROBS, probs );
		bundle.put( DEFAULT_PROBS, defaultProbs );
	}

	public static class RandomFillerDeck extends Deck<Boolean> {
		public RandomFillerDeck() {
			filler()
					.add( true )
					.add( false )
					.apply( new Boolean[0] );
		}

		public RandomFillerDeck( int hits, int total ) {
			filler()
					.add( true, hits )
					.add( false, total - hits )
					.apply( new Boolean[0] );
		}
	}

	public class Filler {
		private final Map<T, Float> valuesMap = new LinkedHashMap<>();
		private float defaultWeight = 1f;

		public Filler defaultWeight( float value ) {
			if ( value < 0 ) throw new IllegalArgumentException( "Weight must non-negative" );
			defaultWeight = value;
			return this;
		}

		public Filler add( T value ) {
			valuesMap.put( value, defaultWeight );
			return this;
		}

		public Filler add( T value, float weight ) {
			if ( weight < 0 ) throw new IllegalArgumentException( "Weight must non-negative" );
			valuesMap.put( value, weight );
			return this;
		}

		public Filler addAll( T[] values ) {
			for (T value : values) {
				add( value );
			}
			return this;
		}

		public Filler addAll( T[] array, float weight ) {
			for (T t : array) {
				add( t, weight );
			}
			return this;
		}

		public void apply( T[] array ) {
			values = Arrays.copyOf( array, valuesMap.size() );
			defaultProbs = new float[valuesMap.size()];
			int i = 0;
			for (Map.Entry<T, Float> entry : valuesMap.entrySet()) {
				values[i] = entry.getKey();
				defaultProbs[i] = entry.getValue();
				i++;
			}
			reset();
		}
	}
}
