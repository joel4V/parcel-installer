package com.parcel.installer;

import android.os.ParcelFileDescriptor;

interface IShizukuInstallerService {
    /** Called by Shizuku to cleanly tear down this service. */
    void destroy() = 16777114;

    /** Creates a PackageInstaller session via `pm install-create` and returns its session ID (or negative on error). */
    String createSession(long totalSizeBytes, String installerPackage) = 1;

    /** Streams one APK/split from the passed ParcelFileDescriptor into `pm install-write`. Returns "OK" or error text. */
    String writeSplit(int sessionId, String splitName, long sizeBytes, in ParcelFileDescriptor pfd) = 2;

    /** Commits the install session via `pm install-commit`. Returns "Success" or error text. */
    String commitSession(int sessionId) = 3;

    /** Abandons an in-progress install session. */
    void abandonSession(int sessionId) = 4;
}
