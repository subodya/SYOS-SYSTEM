package com.syos;

import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import org.junit.platform.launcher.listeners.TestExecutionSummary;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;

/**
 * Test Suite Runner for SYOS System
 * Runs all tests and outputs results to console + file (target/test-report.txt)
 */
public class TestSuiteRunner {

    public static void main(String[] args) {
        System.out.println("=".repeat(70));
        System.out.println("    SYOS SYSTEM TEST EXECUTION REPORT");
        System.out.println("=".repeat(70));

        // Create launcher
        Launcher launcher = LauncherFactory.create();

        // Listener for summary
        SummaryGeneratingListener listener = new SummaryGeneratingListener();

        // Build discovery request
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectPackage("com.syos"))
                .build();

        // Run tests
        launcher.registerTestExecutionListeners(listener);
        launcher.execute(request);

        // Collect results
        TestExecutionSummary summary = listener.getSummary();

        // Save report to console + file
        saveTestSummary(summary);
    }

    private static void saveTestSummary(TestExecutionSummary summary) {
        StringBuilder report = new StringBuilder();

        report.append("\nTEST EXECUTION SUMMARY:\n")
              .append("-".repeat(50)).append("\n");

        long totalTests = summary.getTestsFoundCount();
        long successful = summary.getTestsSucceededCount();
        long failed = summary.getTestsFailedCount();
        long skipped = summary.getTestsSkippedCount();

        report.append(String.format("Total Tests Found: %d%n", totalTests));
        report.append(String.format("✓ Tests Passed:   %d%n", successful));
        report.append(String.format("✗ Tests Failed:   %d%n", failed));
        report.append(String.format("⊘ Tests Skipped:  %d%n", skipped));

        if (totalTests > 0) {
            double successRate = (double) successful / totalTests * 100;
            report.append(String.format("📊 Success Rate:  %.1f%%%n", successRate));
        }

        report.append("-".repeat(50)).append("\n");

        if (failed > 0) {
            report.append("\nFAILED TESTS:\n");
            summary.getFailures().forEach(failure -> {
                report.append(String.format("❌ %s: %s%n",
                        failure.getTestIdentifier().getDisplayName(),
                        failure.getException().getMessage()));
            });
        }

        report.append("\nOVERALL RESULT:\n");
        if (failed == 0) {
            report.append("🎉 ALL TESTS PASSED! Your system is working correctly.\n");
        } else {
            report.append(String.format("⚠️  %d test(s) failed. Check the details above.%n", failed));
        }

        report.append("=".repeat(70)).append("\n");
        report.append("Test execution completed. Report generated.\n");
        report.append("=".repeat(70)).append("\n");

        // Print to console
        System.out.println(report);

        // Also save to file
        try {
            Path outputPath = Path.of("target", "test-report.txt");
            Files.createDirectories(outputPath.getParent());
            try (PrintWriter writer = new PrintWriter(new FileWriter(outputPath.toFile()))) {
                writer.write(report.toString());
            }
            System.out.println("📄 Test report saved at: " + outputPath.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("⚠️ Could not save test report: " + e.getMessage());
        }
    }
}
