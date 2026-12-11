package com.tmp.loadrunner;

/**
 * Commands stay on the load-test allowlist. None of them accepts a database URL.
 */
public final class LoadRunnerMain {

    private LoadRunnerMain() {
    }

    /**
     * Runs one allowlisted command.
     *
     * @param args command name and its fixed arguments
     */
    public static void main(String[] args) {
        int code = 1;
        try {
            code = execute(args);
        } catch (RuntimeException | java.sql.SQLException ex) {
            System.err.println(
                    "LOAD_RUNNER_FAILED " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            code = 1;
        }
        System.exit(code);
    }

    private static int execute(String[] args) throws java.sql.SQLException {
        if (args.length == 2 && "estimate".equals(args[0])) {
            System.out.print(LoadCapacityEstimate.report(java.nio.file.Path.of(args[1])));
            return 0;
        }
        if (args.length == 3 && "prepare-concurrency".equals(args[0])) {
            guardTarget();
            ConcurrentScenarioPreparer.prepare(
                    LoadCredentials.readWithBootstrapAdmin(), args[1], args[2]);
            return 0;
        }
        if (args.length == 3 && "prepare-production".equals(args[0])) {
            guardTarget();
            ProductionScenarioPreparer.prepare(
                    LoadCredentials.readWithBootstrapAdmin(), args[1], args[2]);
            return 0;
        }
        if (args.length == 2 && "concurrent-send".equals(args[0])) {
            guardTarget();
            return ConcurrentSendSession.run(
                    LoadCredentials.readWithBootstrapAdmin(), java.nio.file.Path.of(args[1]));
        }
        if (args.length == 2 && "concurrent-production".equals(args[0])) {
            guardTarget();
            return ConcurrentProductionSession.run(
                    LoadCredentials.readWithBootstrapAdmin(), java.nio.file.Path.of(args[1]));
        }
        if (args.length == 3 && "inspect-concurrency".equals(args[0])) {
            guardTarget();
            ConcurrencyVerdict.inspect(
                    LoadCredentials.readDatabaseOnly(),
                    java.nio.file.Path.of(args[1]),
                    java.nio.file.Path.of(args[2]));
            return 0;
        }
        if (args.length == 3 && "inspect-production".equals(args[0])) {
            guardTarget();
            ProductionVerdict.inspect(
                    LoadCredentials.readDatabaseOnly(),
                    java.nio.file.Path.of(args[1]),
                    java.nio.file.Path.of(args[2]));
            return 0;
        }
        if (args.length == 2 && "prepare-baseline".equals(args[0])) {
            guardTarget();
            BaselinePreparer.prepare(
                    LoadCredentials.readWithBootstrapAdmin(), Integer.parseInt(args[1]));
            return 0;
        }
        if (args.length == 1 && "prepare-read-scaling-actors".equals(args[0])) {
            guardTarget();
            BaselinePreparer.prepareReadScalingActors(LoadCredentials.readWithBootstrapAdmin());
            return 0;
        }
        if (args.length == 1 && "prepare-mixed-scaling-actors".equals(args[0])) {
            guardTarget();
            BaselinePreparer.prepareMixedScalingActors(LoadCredentials.readWithBootstrapAdmin());
            return 0;
        }
        if (args.length == 2 && "prepare-mixed-scaling-actors".equals(args[0])) {
            guardTarget();
            BaselinePreparer.prepareMixedScalingActors(
                    LoadCredentials.readWithBootstrapAdmin(),
                    MixedScalingCatalog.trackOf(args[1]));
            return 0;
        }
        if (args.length == 3 && "inspect-mixed-scaling".equals(args[0])) {
            guardTarget();
            return MixedScalingInspector.inspect(
                    LoadCredentials.readDatabaseOnly(),
                    java.nio.file.Path.of(args[1]),
                    java.nio.file.Path.of(args[2]));
        }
        if ((args.length == 6 || args.length == 7) && "baseline-session".equals(args[0])) {
            guardTarget();
            java.nio.file.Path scope = args.length == 7 ? java.nio.file.Path.of(args[6]) : null;
            return BaselineSession.run(
                    LoadCredentials.readWithBootstrapAdmin(),
                    java.nio.file.Path.of(args[1]),
                    args[2],
                    java.nio.file.Path.of(args[3]),
                    Integer.parseInt(args[4]),
                    Integer.parseInt(args[5]),
                    scope);
        }
        if (args.length == 2 && "inspect-baseline".equals(args[0])) {
            guardTarget();
            return BaselineInspector.inspect(
                    LoadCredentials.readDatabaseOnly(), java.nio.file.Path.of(args[1]));
        }
        if (args.length >= 2 && "summarize-baseline".equals(args[0])) {
            System.out.print(BaselineStats.renderFiles(
                    java.util.Arrays.copyOfRange(args, 1, args.length)));
            return 0;
        }
        if (args.length == 6 && "five-user-advice".equals(args[0])) {
            System.out.println(BaselineStats.fiveUserAdvice(
                    Double.parseDouble(args[1]),
                    Double.parseDouble(args[2]),
                    Long.parseLong(args[3]),
                    Long.parseLong(args[4]),
                    Boolean.parseBoolean(args[5])));
            return 0;
        }
        if (args.length != 1 || (!"migrate".equals(args[0]) && !"smoke".equals(args[0]))) {
            System.err.println(
                    "Usage: tmp-load-runner migrate | smoke | estimate <profile.txt>"
                            + " | prepare-concurrency <A|B> <runId>"
                            + " | concurrent-send <plan>"
                            + " | inspect-concurrency <manifest> <facts>"
                            + " | prepare-production <A|B|C> <runId>"
                            + " | concurrent-production <plan>"
                            + " | inspect-production <manifest> <facts>"
                            + " | prepare-baseline <100|500|1000>"
                            + " | prepare-read-scaling-actors"
                            + " | prepare-mixed-scaling-actors [LOAD-009|LOAD-010|LOAD-011]"
                            + " | inspect-mixed-scaling <catalog> <facts>"
                            + " | baseline-session <plan> <READ|MIXED> <syncDir>"
                            + " <warmupMs> <measureMs>"
                            + " | inspect-baseline <catalog>"
                            + " | summarize-baseline <samples-A> [samples-B]");
            return 2;
        }
        guardTarget();
        if ("migrate".equals(args[0])) {
            FlywayLoadMigrator.migrate(LoadCredentials.readDatabaseOnly());
            return 0;
        }
        SmokeSession.run(LoadCredentials.readWithBootstrapAdmin());
        return 0;
    }

    private static void guardTarget() {
        LoadTargetGuard.assertEnvironmentCannotRedirect();
        LoadTargetGuard.assertDockerTarget();
        LoadTargetGuard.assertFreeDisk();
    }
}
