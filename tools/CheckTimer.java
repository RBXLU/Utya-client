import dev.utya.client.util.SessionClock;

class CheckTimer {
	public static void main(String[] args) {
		SessionClock clock = new SessionClock();
		for (int i = 1; i < 1200; i++) assert !clock.advance(1, false);
		assert clock.seconds() == 1;
		assert clock.advance(1, false);
		assert clock.seconds() == 0;
		assert !clock.advance(1, false);
		clock.reset();
		for (int i = 1; i <= 2400; i++) assert clock.advance(1, true) == (i % 1200 == 0);
		assert clock.seconds() == 60;
		for (int i = 0; i < 1220; i++) assert !clock.advance(0, true);
		assert SessionClock.format(clock.seconds()).equals("01:01");
		assert !clock.advance(90, false);
		assert clock.seconds() == 5400;
	}
}
