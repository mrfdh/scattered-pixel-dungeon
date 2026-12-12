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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Modifiers;
import com.shatteredpixel.shatteredpixeldungeon.utils.Difficulty;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.ColorMath;

/**
 * A bar showing how hard the selected modifiers are: it fills up to {@link Difficulty#IMPOSSIBLE_6}, changing
 * colour on the way, and everything above that is shown as a dark red overshoot.
 */
public class ChallengesBar extends Component {

	private static final int COLOR_FRAME	= 0xFF222222;
	private static final int COLOR_BG		= 0xFF3E4039;
	private static final int COLOR_OVER		= 0xFF400000;

	private ColorBlock frame;
	private ColorBlock bg;
	private ColorBlock over;
	private ColorBlock fill;

	private float value;
	private float overshoot;

	@Override
	protected void createChildren() {
		frame = new ColorBlock( 1, 1, COLOR_FRAME );
		add( frame );

		bg = new ColorBlock( 1, 1, COLOR_BG );
		add( bg );

		over = new ColorBlock( 1, 1, COLOR_OVER );
		add( over );

		fill = new ColorBlock( 1, 1, 0xFFFFFFFF );
		add( fill );
	}

	@Override
	protected void layout() {
		frame.x = x;
		frame.y = y;
		frame.size( width, height );

		float innerW = Math.max( 0, width - 2 );
		float innerH = Math.max( 0, height - 2 );

		bg.x = over.x = fill.x = x + 1;
		bg.y = over.y = fill.y = y + 1;

		bg.size( innerW, innerH );
		over.size( innerW * Math.min( 1f, value + overshoot ), innerH );
		fill.size( innerW * Math.min( 1f, value ), innerH );
	}

	public void update( Modifiers modifiers ) {
		float margin = Difficulty.IMPOSSIBLE_6.margin;
		float difficulty = Difficulty.calculateDifficulty( modifiers );

		float shielding = Math.max( difficulty - margin, 0 );
		float hp = difficulty - shielding;

		float max = Math.max( margin, shielding + hp );

		value = hp / max;
		overshoot = shielding / max;

		fill.color( 0xFF000000 + ColorMath.interpolate( hp / margin,
				0x80ff00, 0x00ffff, 0xffff00, 0x800000, 0x800080, 0x0000FF, 0x000040 ) );
		layout();
	}
}
