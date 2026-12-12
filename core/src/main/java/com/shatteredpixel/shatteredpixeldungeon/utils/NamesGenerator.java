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

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;

public class NamesGenerator {

	private static MarkovNameGen namesGenerator;

	private static void initNamegen() {
		if (namesGenerator != null) return;
		namesGenerator = new MarkovNameGen(5, 12);
		for (String name : Messages.get(NamesGenerator.class, "names").split(",")) {
			namesGenerator.addName(name);
		}
	}

	public static String dynastyName(boolean epic) {
		initNamegen();
		String surname = Messages.titleCase(namesGenerator.getName());
		String title = Messages.format(Random.element(Messages.get(NamesGenerator.class, "dyn_names").split(",")), surname);
		if (!epic) return title;
		String god = Random.element(Messages.get(NamesGenerator.class, "title_first").split(","));
		String action = Random.element(Messages.get(NamesGenerator.class, "title_second").split("\\|"));
		return Messages.format(action, title, god);
	}
}
