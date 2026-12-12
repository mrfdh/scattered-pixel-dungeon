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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.function.Predicate;

import java.util.ArrayList;

public class AlchemyPredicate extends Item {
	private final Item display;
	private final Predicate<Item> predicate;

	public AlchemyPredicate( Item display, Predicate<Item> predicate ) {
		this.display = display;
		this.predicate = predicate;
	}

	@Override
	public int image() {
		return display.image();
	}

	@Override
	public String name() {
		return display.name();
	}

	@Override
	public String title() {
		return display.title();
	}

	@Override
	public String desc() {
		return display.desc();
	}

	@Override
	public String info() {
		return display.info();
	}

	@Override
	public String status() {
		return display.status();
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return display.glowing();
	}

	@Override
	public Emitter emitter() {
		return display.emitter();
	}

	public Item display() {
		return display;
	}

	public boolean test( Item item ) {
		return this.predicate.test( item );
	}

	public static ArrayList<Item> extract( ArrayList<Item> list ) {
		ArrayList<Item> result = new ArrayList<>();
		for (Item item : list) {
			if ( item instanceof AlchemyPredicate ) {
				result.add( ((AlchemyPredicate) item).display() );
			} else {
				result.add( item );
			}
		}
		return result;
	}
}
