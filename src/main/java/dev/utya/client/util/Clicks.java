package dev.utya.client.util;

import java.util.ArrayDeque;
import java.util.Deque;

public final class Clicks {
	private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();

	public static void click(boolean left) {
		(left ? LEFT : RIGHT).add(System.currentTimeMillis());
	}

	public static int cps(boolean left) {
		Deque<Long> clicks = left ? LEFT : RIGHT;
		long now = System.currentTimeMillis();
		while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.pollFirst();
		return clicks.size();
	}
}
