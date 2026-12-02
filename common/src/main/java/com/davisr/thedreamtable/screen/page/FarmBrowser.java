package com.davisr.thedreamtable.screen.page;

import com.davisr.thedreamtable.farm.FarmOptions.Category;
import com.davisr.thedreamtable.farm.FarmOptions.FarmOption;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/** Which farms the home window's Farms page lists, and how they split into pages. */
final class FarmBrowser {
	/** The filter that shows every farm; filter {@code n} above it is the farm category {@code n - 1}. */
	static final int ALL = 0;

	private FarmBrowser() {
	}

	/** The farms of the filter whose name holds the query. Smelters are utilities, so they are never listed. */
	static List<FarmOption> shown(int filter, String query, Function<FarmOption, String> name) {
		String wanted = query.trim().toLowerCase(Locale.ROOT);
		return Arrays.stream(Category.values())
				.filter(category -> category != Category.SMELTERS && (filter == ALL || category.ordinal() == filter - 1))
				.flatMap(category -> category.farms().stream())
				.filter(farm -> name.apply(farm).toLowerCase(Locale.ROOT).contains(wanted))
				.toList();
	}

	static int pages(int count, int perPage) {
		return Math.max(1, (count + perPage - 1) / perPage);
	}
}
