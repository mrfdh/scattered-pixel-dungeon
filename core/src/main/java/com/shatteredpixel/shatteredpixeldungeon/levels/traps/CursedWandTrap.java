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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class CursedWandTrap extends TargetingTrap {

	{
		color = VIOLET;
		shape = STARS;
	}

	@Override
	protected void noTarget( boolean heroFov ) {
		if ( heroFov ) {
			CellEmitter.get( pos ).burst( ShadowParticle.UP, 10 );
			Sample.INSTANCE.play( Assets.Sounds.BURNING );
		}
	}

	@Override
	protected void shootProjectile( Char target, Callback callback ) {
		((MagicMissile) ShatteredPixelDungeon.scene().recycle( MagicMissile.class )).reset(
				MagicMissile.RAINBOW,
				DungeonTilemap.tileCenterToWorld( pos ),
				target.sprite.center(),
				callback );
	}

	@Override
	protected void hit( Char target, boolean heroFov ) {
		//Mod: cursed effects have their own damage sources, count them as trap damage
		TrapDamage.runAsTrapHit( () -> castEffects( target ) );
	}

	private void castEffects( Char target ) {
		int casts = 1 + Random.Int( 3 );
		for (int i = 0; i < casts; i++) {
			if ( !target.isAlive() ) return;
			Ballistica bolt = new Ballistica( pos, target.pos, Ballistica.MAGIC_BOLT );
			CursedWand.CursedEffect effect = CursedWand.randomValidEffect( null, target, bolt, false );
			if ( effect != null ) effect.effect( null, target, bolt, false );
		}
	}
}
