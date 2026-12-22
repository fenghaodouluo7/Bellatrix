package com.bellatrixos.adb;

/** Runs in the Shizuku/Sui user service process with shell or root privilege. */
interface IAdbShellService {
    /** Reserved transaction used by Shizuku to stop the user service. */
    void destroy() = 16777114;

    /** Installs the APK Bellatrix downloaded. Returns 0 on success. */
    int installApk(String apkPath) = 1;

    /** Starts the component in a freeform window as the shell. Returns the `am` exit code. */
    int startFreeform(String component) = 2;

    /** Runs one shell command (MiDesk's own menu actions); returns its combined output. */
    String run(String cmd) = 3;
}
