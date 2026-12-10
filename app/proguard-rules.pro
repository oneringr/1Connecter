# Gson reads generic field types and the original names in existing JSON files.
-keepattributes Signature
-keep,allowoptimization class top.onering.easyconnecter.model.Account { <fields>; }
-keep,allowoptimization class top.onering.easyconnecter.data.ConfigRepository$PersistedLoginPreferences { <fields>; }
-keep,allowoptimization class top.onering.easyconnecter.data.ConfigRepository$PersistedRecovery { <fields>; }

# Commons CSV references this static-analysis annotation without a runtime dependency.
-dontwarn edu.umd.cs.findbugs.annotations.SuppressFBWarnings
