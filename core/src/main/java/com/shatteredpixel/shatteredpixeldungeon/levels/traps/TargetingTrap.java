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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.utils.Callback;

public abstract class TargetingTrap extends Trap {

	protected boolean canTarget( Char ch ) {
		return true;
	}

	protected Char findTarget() {
		Char target = Actor.findChar( pos );

		if ( target != null && !canTarget( target ) ) {
			target = null;
		}

		//find the closest char that can be aimed at
		if ( target == null ) {
			float closestDist = Float.MAX_VALUE;
			for (Char ch : Actor.chars()) {
				float curDist = Dungeon.level.trueDistance( pos, ch.pos );
				if ( ch.invisible > 0 ) curDist += 1000;
				Ballistica bolt = new Ballistica( pos, ch.pos, Ballistica.PROJECTILE );
				if ( canTarget( ch ) && bolt.collisionPos == ch.pos && curDist < closestDist ) {
					target = ch;
					closestDist = curDist;
				}
			}
		}

		return target;
	}

	protected abstract void hit( Char target, boolean heroFov );

	protected void noTarget( boolean heroFov ) {
	}

	protected void shootProjectile( Char target, Callback callback ) {
		((MissileSprite) ShatteredPixelDungeon.scene().recycle( MissileSprite.class )).
				reset( pos, target.sprite, new Dart(), callback );
	}

	@Override
	public void activate() {
		Actor.add( new Actor() {

			{
				//it's technically a visual effect, gets priority no matter what
				actPriority = VFX_PRIO;
			}

			@Override
			protected boolean act() {

				final Actor toRemove = this;
				final Char finalTarget = findTarget();
				if ( finalTarget != null ) {
					if ( Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[finalTarget.pos] ) {
						shootProjectile( finalTarget, () -> {
							hit( finalTarget, true );
							Actor.remove( toRemove );
							next();
						} );
						return false;
					} else {
						hit( finalTarget, false );
					}
				} else {
					noTarget( Dungeon.level.heroFOV[pos] );
				}
				Actor.remove( this );
				return true;
			}
		} );
	}
}
