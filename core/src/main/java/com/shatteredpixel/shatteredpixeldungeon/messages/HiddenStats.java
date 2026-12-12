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

package com.shatteredpixel.shatteredpixeldungeon.messages;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;

// TCPD (T5.2h): ANALGESIA, for texts whose numbers come from the hero's strength or level
public class HiddenStats {

	//like Messages.get, but under ANALGESIA the first 'hidden' format arguments are shown as "??"
	public static String get( Object o, String key, int hidden, Object... args ){
		if (!Challenges.ANALGESIA.enabled()) return Messages.get(o, key, args);

		String text = Messages.get(o, key);
		for (int i = 1; i <= hidden; i++){
			text = text.replace("%" + i + "$d", "??").replace("%" + i + "$+d", "??");
		}
		return Messages.format(text, args);
	}

}
