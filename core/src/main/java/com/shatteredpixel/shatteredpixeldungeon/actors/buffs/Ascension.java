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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.watabou.utils.Bundle;

import java.util.Arrays;
import java.util.HashSet;

/**
 * TCPD mob-resurrection buff for the {@link com.shatteredpixel.shatteredpixeldungeon.Challenges#REBIRTH}
 * and {@link com.shatteredpixel.shatteredpixeldungeon.Challenges#ASCENSION} challenges (and the
 * {@link ChampionEnemy.Restoring} elite champion). Distinct from upstream's amulet-ascent
 * {@link AscensionChallenge} buff on the hero (D7).
 */
public class Ascension extends Buff {

	public int level = 0;
	private static final String LEVEL = "level";

	@Override
	public HashSet<Class> immunities() {
		HashSet<Class> immunities = super.immunities();

		if (level >= 2)
			immunities.addAll(Arrays.asList(Corruption.class, StoneOfAggression.Aggression.class));
		if (level >= 4) {
			immunities.addAll(Arrays.asList(Grim.class, GrimTrap.class, ScrollOfRetribution.class, ScrollOfPsionicBlast.class));
		}

		return immunities;
	}

	@Override
	public void modifyProperties(HashSet<Char.Property> properties) {
		if (level >= 3) {
			properties.add(Char.Property.INORGANIC);
		}

		if (level >= 4) {
			properties.add(Char.Property.BLOB_IMMUNE);
			properties.add(Char.Property.FIERY);
			properties.add(Char.Property.ICY);
			properties.add(Char.Property.ACIDIC);
			properties.add(Char.Property.ELECTRIC);
		}
	}

	@Override
	public boolean act() {
		if (level >= 1 && level < 3)
			Buff.affect(target, Stamina.class, 1000);
		if (level >= 2) {
			Buff.affect(target, Bless.class, 1000);
		}
		if (level >= 3) {
			Buff.affect(target, Levitation.class, 1000);
			Buff.affect(target, Adrenaline.class, 1000);
		}
		if (level >= 4) {
			Buff.affect(target, ToxicImbue.class).set(1000);
			Buff.affect(target, FireImbue.class).set(1000);
			Buff.affect(target, FrostImbue.class, 1000);
		}
		if (level >= 5) {
			Buff.affect(target, Godspeed.class, 1000);
		}
		if (level == 5) {
			Buff.affect(target, ForcedAscension.class, 2f);
		}
		if (level >= 6) {
			Buff.affect(target, Barrier.class).setShield(Math.max(1, target.HT / 32));
		}
		spend(TICK);
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEVEL, level);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		level = bundle.getInt(LEVEL);
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			target.sprite.aura(getClass(), 0xFF0000, 0.5f, true);
		} else {
			target.sprite.clearAura(getClass());
		}
	}

	public static class ForcedAscension extends FlavourBuff {
	}

	public static class BannedAscension extends Buff {
	}
}
