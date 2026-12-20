package com.chipoodle.devilrpg.guard;

public final class GuardProgressionPolicyTest {
    public static void main(String[] args) {
        // Historical NBT keys must remain byte-for-byte identical.
        check("guard tag", GuardTags.GUARD.equals("DevilRpgGuardia"));
        check("type tag", GuardTags.TYPE.equals("DevilRpgGuardiaTipo"));
        check("post tag", GuardTags.POST.equals("DevilRpgGuardiaPuesto"));
        check("returning tag", GuardTags.RETURNING.equals("DevilRpgGuardiaRegresando"));
        check("founding tag", GuardTags.FOUNDING.equals("DevilRpgGuardiaFundadora"));
        check("founding village tag", GuardTags.FOUNDING_VILLAGE.equals("DevilRpgGuardiaFundadoraAldea"));
        check("kills tag", GuardTags.KILLS.equals("DevilRpgGuardiaMatanzas"));
        check("training tag", GuardTags.TRAINING.equals("DevilRpgGuardiaEntreno"));

        check("zero progress is level 1", GuardProgressionPolicy.level(0.0D) == 1);
        check("one kill does not reach level 2", GuardProgressionPolicy.level(1.0D) == 1);
        check("three kills reach level 2", GuardProgressionPolicy.level(3.0D) == 2);
        check("cap progress is level 9", GuardProgressionPolicy.level(24.0D) == 9);
        check("level is not capped above cap", GuardProgressionPolicy.level(27.0D) == 10);
        check("one training window equals one kill equivalent",
                GuardProgressionPolicy.progress(0, 6000) == 1.0D);
        check("training is persisted as ticks",
                GuardProgressionPolicy.progress(2, 6000) == 3.0D);
        check("fractional training progresses but does not round",
                Math.abs(GuardProgressionPolicy.progress(0, 5999) - 5999.0D / 6000.0D) < 1.0E-9D);

        // Level-up notifications must reflect the combined kills + persisted training state.
        check("kill with one persisted training equivalent does not falsely announce a level-up",
                !GuardProgressionPolicy.levelIncreased(2, 6000, 3, 6000));
        check("kill can announce a level-up reached through persisted training",
                GuardProgressionPolicy.levelIncreased(0, 12000, 1, 12000));
        check("training tick that reaches the exact level boundary announces a level-up",
                GuardProgressionPolicy.levelIncreased(0, 17999, 0, 18000));
        check("training below the next level boundary does not announce a level-up",
                !GuardProgressionPolicy.levelIncreased(0, 17998, 0, 17999));
        check("ordinary third kill still announces a level-up without training",
                GuardProgressionPolicy.levelIncreased(2, 0, 3, 0));
        check("combined kill and training progress can cross one level together",
                GuardProgressionPolicy.levelIncreased(1, 4800, 2, 6000));
        check("one kill below the boundary does not announce a level-up",
                !GuardProgressionPolicy.levelIncreased(1, 0, 2, 0));

        check("base health", GuardProgressionPolicy.health(0.0D, 72.0D) == 40.0D);
        check("mid health", GuardProgressionPolicy.health(0.5D, 72.0D) == 56.0D);
        check("cap health", GuardProgressionPolicy.health(1.0D, 72.0D) == 72.0D);
        check("health clamps above cap", GuardProgressionPolicy.health(2.0D, 72.0D) == 72.0D);
        check("base armor", GuardProgressionPolicy.armor(0.0D) == 6.0D);
        check("mid armor", GuardProgressionPolicy.armor(0.5D) == 7.0D);
        check("cap armor", GuardProgressionPolicy.armor(1.0D) == 8.0D);
        check("base damage", GuardProgressionPolicy.damage(0.0D, 5.04D) == 4.0D);
        check("mid damage", Math.abs(GuardProgressionPolicy.damage(0.5D, 5.04D) - 4.52D) < 1.0E-9D);
        check("cap damage", Math.abs(GuardProgressionPolicy.damage(1.0D, 5.04D) - 5.04D) < 1.0E-9D);
        check("invalid max health falls back to base", GuardProgressionPolicy.health(1.0D, Double.NaN) == 40.0D);
        check("negative progress clamps to base", GuardProgressionPolicy.health(-1.0D, 72.0D) == 40.0D);
        System.out.println("GUARD_PROGRESSION_POLICY_TEST: OK (all assertions green)");
    }

    private static void check(String description, boolean ok) {
        if (!ok) {
            throw new AssertionError(description);
        }
    }
}
