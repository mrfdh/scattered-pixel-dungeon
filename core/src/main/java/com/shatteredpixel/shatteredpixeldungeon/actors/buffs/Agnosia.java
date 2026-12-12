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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrabSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.ColorMath;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class Agnosia extends Buff {

	private static final String COLOR = "color";

	public final Class<? extends CharSprite> spriteClass = Challenges.CRAB_RAVE.enabled() ? CrabSprite.class : RatSprite.class;
	public int color = randomColor();
	private Image image;

	{
		challengeBuff = true;
	}

	private static int randomColor() {
		return ColorMath.interpolate(Random.Float(), 0xFF0000, 0xFF7F00, 0xFFFF00, 0x00FF00, 0x00FFFF, 0x0000FF, 0x9400D3);
	}

	private void reset() {
		if (Challenges.CRAB_RAVE.enabled()) {
			image = Reflection.newInstance(spriteClass);
		} else {
			image = new Image(Reflection.newInstance(spriteClass));
		}
		if (color == 0) {
			color = randomColor();
		}
		image.color(color);
	}

	private void showImage() {
		if (target == null || target.sprite == null) return;
		if (image != null) hideImage();
		reset();
		GameScene.effect(image);
		target.sprite.bindCustomVisual(Agnosia.class, image);
	}

	private void hideImage() {
		if (target != null && target.sprite != null) {
			target.sprite.unbindCustomVisual(Agnosia.class);
		}
		if (image != null) {
			image.killAndErase();
			image = null;
		}
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			showImage();
		} else {
			hideImage();
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COLOR, color);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(COLOR)) {
			color = bundle.getInt(COLOR);
		}
		if (color == 0) {
			color = randomColor();
		}
	}
}
