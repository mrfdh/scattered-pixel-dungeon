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

package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.PokerToken;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.watabou.noosa.Image;

public enum Currency {
	GOLD {
		@Override
		public String forSaleText(Item item) {
			return Messages.get(Heap.class, "for_sale", sellPrice(item), item.title());
		}

		@Override
		public String buyText(int price) {
			return Messages.get(WndTradeItem.class, "buy", price);
		}

		@Override
		public void receive(int amount, Hero hero) {
			new Gold(amount).doPickUp(hero);
		}

		@Override
		public int get() {
			return Dungeon.gold;
		}

		@Override
		public void set(int amount) {
			Dungeon.gold = amount;
		}

		@Override
		public int sellPrice(Item item) {
			return Shopkeeper.sellPrice(item);
		}

		@Override
		public Image icon() {
			return new ItemSprite(ItemSpriteSheet.GOLD);
		}

		@Override
		public Item item() {
			return new Gold();
		}
	},
	TOKENS {
		@Override
		public void receive(int amount, Hero hero) {
			new PokerToken(amount).doPickUp(hero);
		}

		@Override
		public int get() {
			return Dungeon.tokens;
		}

		@Override
		public void set(int amount) {
			Dungeon.tokens = amount;
		}

		@Override
		public Image icon() {
			return new ItemSprite(ItemSpriteSheet.POKER_TOKEN);
		}

		@Override
		public Item item() {
			return new PokerToken();
		}
	},
	ENERGY {
		@Override
		public void receive(int amount, Hero hero) {
			Dungeon.energy += amount;
		}

		@Override
		public int get() {
			return Dungeon.energy;
		}

		@Override
		public void set(int amount) {
			Dungeon.energy = amount;
		}

		@Override
		public Image icon() {
			return new ItemSprite(ItemSpriteSheet.ENERGY);
		}

		@Override
		public Item item() {
			return new EnergyCrystal();
		}
	};

	public String forSaleText(Item item) {
		return Messages.get(Currency.class, "for_sale", sellPrice(item), item.title(), shortName());
	}

	public String buyText(int price) {
		return Messages.get(Currency.class, "buy", price, shortName());
	}

	public String currencyName() {
		return Messages.get(Currency.class, name().toLowerCase() + "_name");
	}

	public String shortName() {
		return Messages.get(Currency.class, name().toLowerCase() + "_symbol");
	}

	public abstract void receive(int amount, Hero hero);

	public abstract int get();

	public abstract void set(int amount);

	public void add(int amount) {
		set(get() + amount);
	}

	public void remove(int amount) {
		set(get() - amount);
	}

	public boolean have(int amount) {
		return get() >= amount;
	}

	public int sellPrice(Item item) {
		return item.value();
	}

	public abstract Image icon();

	public abstract Item item();
}
