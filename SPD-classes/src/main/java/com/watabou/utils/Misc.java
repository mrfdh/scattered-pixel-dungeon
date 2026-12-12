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

import com.watabou.utils.function.Consumer;
import com.watabou.utils.function.Function;
import com.watabou.utils.function.Predicate;
import com.watabou.utils.function.Supplier;

public final class Misc {
	public static <T> T or( T a, T b ) {
		return a == null ? b : a;
	}

	public static <T> T or( T a, Supplier<T> b ) {
		if ( a == null ) return b.get();
		return a;
	}

	public static <T, U> U run( T object, Predicate<T> condition, Function<T, U> ifTrue, Function<T, U> ifFalse ) {
		if ( condition.test( object ) ) {
			return ifTrue.apply( object );
		}
		return ifFalse.apply( object );
	}
}

