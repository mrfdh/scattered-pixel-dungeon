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

import java.util.Objects;

public class Pair<T, U> {
	public final T first;
	public final U second;

	public Pair( T first, U second ) {
		this.first = first;
		this.second = second;
	}

	@Override
	public boolean equals( Object o ) {
		if ( !(o instanceof Pair) )
			return false;
		Pair<?, ?> p = (Pair<?, ?>) o;
		return Objects.equals( p.first, first ) && Objects.equals( p.second, second );
	}

	@Override
	public int hashCode() {
		return Objects.hash( first, second );
	}
}
