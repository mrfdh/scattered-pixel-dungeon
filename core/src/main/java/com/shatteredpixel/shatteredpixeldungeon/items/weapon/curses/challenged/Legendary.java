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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Legendary extends BuffEnchantment {
	private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );

	public static int strBonus( Hero hero ) {
		if ( hero.buff( Weak.class ) == null ) return 0;

		int penalty = -2;
		int equipped = 0;
		if ( hero.belongings.weapon() != null && hero.belongings.secondWep() != null ) equipped++;
		if ( hero.belongings.armor() != null ) equipped++;
		if ( hero.belongings.artifact() != null ) equipped++;
		if ( hero.belongings.misc() != null ) equipped++;
		if ( hero.belongings.ring() != null ) equipped++;
		penalty -= (equipped * (equipped + 1)) / 2;
		return penalty;
	}

	@Override
	public boolean curse() {
		return true;
	}

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		return damage;
	}

	@Override
	public int tierBonus() {
		return 1;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}

	@Override
	protected EnchantmentBuff buff() {
		return new Weak();
	}

	public class Weak extends EnchantmentBuff {
	}
}
