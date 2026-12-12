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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;

public abstract class BuffEnchantment extends Weapon.Enchantment {
	protected EnchantmentBuff buff = null;

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		buff = buff();
		buff.attachTo( ch );
	}

	@Override
	public void deactivate( Char ch ) {
		super.deactivate( ch );
		ch.remove( buff );
		buff = null;
	}

	protected abstract EnchantmentBuff buff();

	public class EnchantmentBuff extends Buff {
		@Override
		public boolean act() {

			spend( TICK );

			return true;
		}
	}
}
