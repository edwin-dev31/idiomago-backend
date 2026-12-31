package com.linguanova.idiomago.util.constants;

import java.util.List;

public final class SrsDefaults {

	private SrsDefaults() {
	}

	public static final double INITIAL_EASE_FACTOR = 2.5;
	public static final int INITIAL_INTERVAL_DAYS = 0;
	public static final int INITIAL_REPETITIONS = 0;
	public static final int INITIAL_LAPSES = 0;

	public static final int MAX_COLLECTION_NAME_LENGTH = 100;

	public static final List<String> DEFAULT_COLLECTION_COLORS = List.of(
			"#0ea5e9", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#ef4444"
	);
}
