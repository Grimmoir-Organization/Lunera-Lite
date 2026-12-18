import org.grimmoir.lunera.core.updater.*;
public class ReleaseCheck {
    public static void main(String[] args) {
        String installed = "1.0.0-build.10";
        assert VersionComparisonKt.isNewerVersion("v1.0.0-build.11", installed);
        assert VersionComparisonKt.isNewerVersion("v1.0.0-build.12", installed);
        assert VersionComparisonKt.isNewerVersion("v1.0.1", installed);
        assert !VersionComparisonKt.isNewerVersion("v1.0.0-build.9", installed);
        assert !VersionComparisonKt.isNewerVersion("v1.0.0-build.10", installed);
        assert !VersionComparisonKt.isNewerVersion("v0.9.0-build.12", installed);
        assert !VersionComparisonKt.isNewerVersion("v1.0.0-build.xyz", installed);
        assert InstallPolicy.INSTANCE.matchesVersion("v1.0.0-build.11", "1.0.0");
        assert !InstallPolicy.INSTANCE.matchesVersion("v1.0.0-build.11", "1.0.1");
        assert InstalledRelease.INSTANCE.matches(installed, "v1.0.0-build.10", false);
        assert !InstalledRelease.INSTANCE.matches(installed, "v1.0.0-build.10", true);
        assert !ReminderPolicy.INSTANCE.eligible("v1.0.0-build.11", true, false, null, 0L, 1L);
        System.out.println("Release checks passed");
    }
}
