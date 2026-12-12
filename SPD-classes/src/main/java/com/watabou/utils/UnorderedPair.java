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

package com.watabou.utils;

import java.util.Arrays;
import java.util.Iterator;

// https://stackoverflow.com/a/55797156
public class UnorderedPair<T> implements Iterable<T> {
	public final T first, second;

	public UnorderedPair( T first, T second ) {
		this.first = first;
		this.second = second;
	}

	@Override
	public boolean equals( Object o ) {
		if ( !(o instanceof UnorderedPair) )
			return false;
		UnorderedPair<T> up = (UnorderedPair<T>) o;
		return (up.first == this.first && up.second == this.second) ||
				(up.first == this.second && up.second == this.first);
	}

	@Override
	public int hashCode() {
		int hashFirst = first.hashCode();
		int hashSecond = second.hashCode();
		int maxHash = Math.max( hashFirst, hashSecond );
		int minHash = Math.min( hashFirst, hashSecond );
		return minHash * 31 + maxHash;
	}

	@Override
	public Iterator<T> iterator() {
		return Arrays.asList( first, second ).iterator();
	}
}

