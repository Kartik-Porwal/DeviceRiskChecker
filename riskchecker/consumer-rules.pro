# Keep all public API classes and members of the riskchecker library
# when a host app enables R8 shrinking/obfuscation.
-keep public class com.devicerisk.riskchecker.RiskChecker {
    public <init>(android.content.Context);
    public *;
}

-keep public interface com.devicerisk.riskchecker.ScanCallback {
    public *;
}

-keep public class com.devicerisk.riskchecker.PermissionResult {
    public *;
}

-keep public class com.devicerisk.riskchecker.AppInfo {
    public *;
}

-keep public class com.devicerisk.riskchecker.Finding {
    public *;
}

-keep public class com.devicerisk.riskchecker.RiskReport {
    public *;
}

-keep public class com.devicerisk.riskchecker.RiskCheckerInitProvider {
    public <init>();
    public *;
}

-keepattributes Signature, RuntimeVisibleAnnotations, AnnotationDefault
