import dev.utya.client.util.EffectBudget;

class CheckEffects {
	public static void main(String[] args) {
		EffectBudget budget = new EffectBudget();
		for (int target : new int[]{30, 60, 120, 240}) {
			budget.reset();
			budget.sample(target * 95 / 100, target, false);
			assert budget.scale(64) == 64;
			budget.sample(target * 95 / 100, target, true);
			assert budget.scale(64) == 48;
			budget.reset();
			for (int i = 0; i < 10; i++) budget.sample(target, target);
			assert budget.scale(64) == 64;
			for (int i = 0; i < 4; i++) budget.sample(target / 2, target);
			assert budget.scale(64) == 16;
			assert budget.scale(1) == 1;
			for (int i = 0; i < 10; i++) budget.sample(target * 95 / 100, target);
			assert budget.scale(64) == 16;
			for (int i = 1; i <= 9; i++) {
				budget.sample(target, target);
				assert budget.scale(64) == 16 * (1 + i / 3);
			}
		}
	}
}
