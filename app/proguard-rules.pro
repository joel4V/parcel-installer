# Keep PackageInstaller BroadcastReceiver
-keep class dev.parcel.installer.data.InstallResultReceiver { *; }

# Keep org.json classes used in local history & VirusTotal parsing
-dontwarn org.json.**
