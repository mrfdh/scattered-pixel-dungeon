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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Modifiers;

import java.util.HashSet;

public enum Difficulty {
	EASY_0(Integer.MIN_VALUE, "easy"),
	NORMAL_1(4, "normal"),
	HARD_2(8, "hard", Badges.Badge.DIFFICULTY_1),
	VERY_HARD_3(12, "very_hard", Badges.Badge.DIFFICULTY_2),
	INSANE_4(16, "insane", Badges.Badge.DIFFICULTY_3),
	SUICIDE_5(20, "suicide", Badges.Badge.DIFFICULTY_4),
	IMPOSSIBLE_6(24, "impossible", Badges.Badge.DIFFICULTY_5),
	HELL_7(28, "hell", Badges.Badge.DIFFICULTY_6),
	LUNATIC_8(32, "lunatic", Badges.Badge.DIFFICULTY_7),
	LUNATIC_P_9(40, "lunatic_p"),
	LUNATIC_PP_10(50, "lunatic_pp"),
	LUNATIC_PPP_11(60, "lunatic_ppp"),
	LUNATIC_PPPP_12(70, "lunatic_pppp"),
	ULTIMATE_13(80, "ultimate"),
	ISEKAI_14(90, "isekai"),

	BOUNTY_15(1000, "bounty"),
	LEONARD_16(1000, "leonard"),
	SIA_17(1000, "sia");

	private static final HashSet<DifficultyModifier> MODIFIERS;
	private static final float DELTA = 0.0001f;

	static {
		MODIFIERS = new HashSet<>();

		for (Challenges value : Challenges.values()) {
			modifier(value.difficulty, req(value));
		}


//		modifier(0.2f,req(Challenges.NO_FOOD,2),req(Challenges.NO_HEALING));
//
//		modifier(0.2f,req(Challenges.EXTERMINATION),req(Challenges.HORDE));
//		modifier(0.4f,req(Challenges.EXTERMINATION),req(Challenges.COUNTDOWN));
//		modifier(0.6f,req(Challenges.EXTERMINATION),req(Challenges.COUNTDOWN),req(Challenges.HORDE));
//
//		modifier(0.6f,req(Challenges.DARKNESS,2),req(Challenges.COUNTDOWN,2));
//		modifier(0.6f,req(Challenges.ROOK),req(Challenges.COUNTDOWN,2));


		float total = 0;

		for (DifficultyModifier modifier : MODIFIERS) {
			if (modifier.modifier < 0) continue;
			total += modifier.modifier;
		}

		SIA_17.margin = total;
		LEONARD_16.margin = total - 25;
		BOUNTY_15.margin = total - 50;
	}

	public float margin;
	public String name;
	public Badges.Badge badge;

	Difficulty(float margin, String name) {
		this(margin, name, null);
	}

	Difficulty(float margin, String name, Badges.Badge badge) {
		this.margin = margin;
		this.name = name;
		this.badge = badge;
	}

	/**
	 * Minimum score multiplier applied when negative-difficulty tier-5 modifiers
	 * outweigh enabled challenges, preventing zero or negative scores.
	 */
	public static final float MIN_SCORE_MULTIPLIER = 0.1f;

	public static float calculateDifficulty(Modifiers modifiers) {
		if (modifiers == null) return 0.0f;
		float diff = 0.0f;
		for (DifficultyModifier modifier : MODIFIERS) {
			diff = modifier.apply(modifiers, diff);
		}
		return diff;
	}

	/**
	 * Derives the challenge score multiplier from {@link #calculateDifficulty(Modifiers)}.
	 * Vanilla (0 difficulty) yields {@code 1.0x}, positive difficulty scales linearly
	 * ({@code 1 + difficulty}), and net-negative difficulty from tier-5 modifiers is
	 * clamped at {@link #MIN_SCORE_MULTIPLIER}.
	 */
	public static float scoreMultiplier(Modifiers modifiers) {
		return scoreMultiplier(calculateDifficulty(modifiers));
	}

	public static float scoreMultiplier(float difficulty) {
		float mult = Math.max(MIN_SCORE_MULTIPLIER, 1f + difficulty);
		return Math.round(mult * 100f) / 100f;
	}

	public static Difficulty align(Modifiers modifiers) {
		return align(calculateDifficulty(modifiers));
	}

	public static Difficulty align(float value) {
		Difficulty[] values = values();
		for (int i = values.length - 1; i >= 0; i--) {
			if (values[i].margin - DELTA <= value) return values[i];
		}
		return EASY_0;
	}

	private static Requirement req(Challenges chal) {
		return new Requirement(chal.id);
	}

	private static void modifier(float mod, Requirement... requirements) {
		MODIFIERS.add(new DifficultyModifier(mod, requirements));
	}

	public static class DifficultyModifier {
		public float modifier;
		public Requirement[] requirements;

		public DifficultyModifier(float modifier, Requirement[] requirements) {
			this.modifier = modifier;
			this.requirements = requirements;
		}

		public float apply(Modifiers mods, float value) {
			for (Requirement requirement : requirements) {
				if (!requirement.validate(mods)) return value;
			}
			return value + modifier;
		}
	}

	public static class Requirement {
		int id;

		public Requirement(int id) {
			this.id = id;
		}

		public boolean validate(Modifiers mods) {
			return mods.isChallenged(id);
		}
	}
}