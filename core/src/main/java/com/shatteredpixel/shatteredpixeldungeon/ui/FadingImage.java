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

import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

//an image which appears, stays for a moment and fades away
public class FadingImage extends Image {

	public static final float FADE_IN_TIME = 0.2f;
	public static final float STATIC_TIME = 0.8f;
	public static final float FADE_OUT_TIME = 0.4f;

	private float passed;

	public void show( Image image ) {
		copy( image );
		origin.set( width / 2f, height / 2f );
		passed = 0;
		alpha( 0 );
		scale.set( 0 );
		revive();
		visible = true;
	}

	@Override
	public void update() {
		super.update();

		passed += Game.elapsed;
		if (passed < FADE_IN_TIME) {
			alpha( passed / FADE_IN_TIME );
			scale.set( passed / FADE_IN_TIME );
		} else if (passed < FADE_IN_TIME + STATIC_TIME) {
			alpha( 1 );
			scale.set( 1 );
		} else if (passed < FADE_IN_TIME + STATIC_TIME + FADE_OUT_TIME) {
			alpha( 1 - (passed - FADE_IN_TIME - STATIC_TIME) / FADE_OUT_TIME );
		} else {
			kill();
			visible = false;
		}
	}
}
