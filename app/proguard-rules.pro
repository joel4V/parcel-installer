# Keep PackageInstaller BroadcastReceiver
-keep class dev.parcel.installer.data.InstallResultReceiver { *; }

# Keep Shizuku UserService & AIDL interface (instantiated via reflection in Shizuku server process)
-keep class dev.parcel.installer.data.ShizukuUserService { *; }
-keep class dev.parcel.installer.IShizukuInstallerService { *; }
-keep class dev.parcel.installer.IShizukuInstallerService$Stub { *; }
-keep class rikka.shizuku.** { *; }

# Keep org.json classes used in local history & VirusTotal parsing
-dontwarn org.json.**
